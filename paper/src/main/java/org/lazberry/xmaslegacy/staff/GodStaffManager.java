package org.lazberry.xmaslegacy.staff;

import com.google.common.io.ByteStreams;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.bags.Bag;
import org.lazberry.xmaslegacy.bags.BagManager;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.sin.SinManager;
import org.lazberry.xmaslegacy.user.NetworkBans;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.Perms;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Carries out the god staff's actions. */
@Slf4j
@Components.Exclude(type = ServerType.LOBBY)
public class GodStaffManager implements Initiator {
	public static final String PERMISSION = "staff";

	private static final String PROXY = "BungeeCord";
	private static final double LEASH_LENGTH = 3;
	/** Farther than this (a teleport, a wall in between) the player is brought over instead of pulled. */
	private static final double LEASH_SNAP = 10;
	private static final int BAN_CONFIRM_TICKS = 60;

	private record Leash(Player target, BukkitTask task) {}
	private record Mirror(InventoryMirror window, BukkitTask task) {}
	private record BanRequest(UUID target, int tick) {}

	private final XmasLegacy plugin;
	private final BagManager bagManager;
	private final SinManager sinManager;
	private final UserManager userManager;

	/** By staff member. */
	private final Map<UUID, Leash> leashes = new HashMap<>();
	/** By the player whose inventory it is; staff looking at the same player share one window. */
	private final Map<UUID, Mirror> mirrors = new HashMap<>();
	private final Map<UUID, BanRequest> banRequests = new HashMap<>();

	@Inject
	public GodStaffManager(XmasLegacy plugin, BagManager bagManager, SinManager sinManager, UserManager userManager) {
		this.plugin = plugin;
		this.bagManager = bagManager;
		this.sinManager = sinManager;
		this.userManager = userManager;
	}

	@Override
	public void init() {
		Bukkit.getMessenger().registerOutgoingPluginChannel(plugin, PROXY);
	}

	@Override
	public void close() {
		List.copyOf(leashes.keySet()).forEach(this::unleash);
		// A window left open would keep copies of the items with nothing syncing them.
		List.copyOf(mirrors.values()).forEach(m -> shut(m.window()));
	}

	public void run(@NotNull Player staff, @NotNull Player target, @NotNull StaffAction action) {
		log.info("[GodStaff] {} used {} on {}", staff.getName(), action, target.getName());
		switch (action) {
			case INVENTORY -> openInventory(staff, target);
			case BAG -> openBag(staff, target);
			case ENDER_CHEST -> staff.openInventory(target.getEnderChest());
			case SIN -> openSin(staff, target);
			case LEASH -> leash(staff, target);
			case KICK -> kick(staff, target);
			case BAN -> ban(staff, target);
		}
	}

	// ── windows ──

	private void openInventory(Player staff, Player target) {
		InventoryMirror window = mirrors.computeIfAbsent(target.getUniqueId(), id -> {
			var created = new InventoryMirror(plugin, target);
			return new Mirror(created, Bukkit.getScheduler().runTaskTimer(plugin, created::sync, 1L, 1L));
		}).window();
		staff.openInventory(window.getInventory());
		// Refused by another plugin: no close event would ever end the sync task.
		if (window.getInventory().getViewers().isEmpty()) forget(window);
	}

	/** Call when a viewer closes the window, while they still count as a viewer. */
	void onClose(@NotNull InventoryMirror window) {
		window.sync();
		if (window.getInventory().getViewers().size() <= 1) forget(window);
	}

	private void forget(InventoryMirror window) {
		mirrors.values().removeIf(m -> {
			if (m.window() != window) return false;
			m.task().cancel();
			return true;
		});
	}

	private void shut(InventoryMirror window) {
		window.sync();
		closeFor(window.getInventory(), null);
		forget(window);
	}

	private void openBag(Player staff, Player target) {
		Bag bag = bagManager.getBag(target.getUniqueId());
		if (bag == null) InfoUtils.error(staff, "가방을 불러오는 중입니다. 잠시 후 다시 시도해주세요.");
		else staff.openInventory(bag.getInventory());
	}

	private void openSin(Player staff, Player target) {
		var user = userManager.getUser(target.getUniqueId());
		if (user == null) InfoUtils.error(staff, "아직 유저 정보가 로드되지 않은 플레이어입니다.");
		else staff.openInventory(new SinInterface(plugin, sinManager, target, user).getInventory());
	}

	private static void closeFor(Inventory inv, @Nullable Player except) {
		for (HumanEntity viewer : List.copyOf(inv.getViewers())) if (viewer != except) viewer.closeInventory();
	}

	/** Must run before the player's data is saved: what staff take out of a window afterwards would be doubled. */
	void onQuit(@NotNull Player p) {
		UUID uuid = p.getUniqueId();
		Mirror mirror = mirrors.get(uuid);
		if (mirror != null) shut(mirror.window());
		Bag bag = bagManager.getBag(uuid);
		if (bag != null) closeFor(bag.getInventory(), p);
		closeFor(p.getEnderChest(), p);

		banRequests.remove(uuid);
		unleash(uuid);
		for (var e : List.copyOf(leashes.entrySet())) if (e.getValue().target().equals(p)) unleash(e.getKey());
	}

	// ── leash ──

	boolean isLeashed(@NotNull Player target) {
		return leashes.values().stream().anyMatch(l -> l.target().equals(target));
	}

	/** @return whether the staff member was holding someone */
	boolean release(@NotNull Player staff) {
		Leash leash = leashes.get(staff.getUniqueId());
		if (leash == null) return false;
		unleash(staff.getUniqueId());
		InfoUtils.info(staff, leash.target().getName() + "님의 목줄을 풀었습니다.");
		return true;
	}

	private void unleash(UUID staff) {
		Leash leash = leashes.remove(staff);
		if (leash != null) leash.task().cancel();
	}

	private void leash(Player staff, Player target) {
		if (isLeashed(target)) {
			InfoUtils.error(staff, "이미 목줄에 묶인 플레이어입니다.");
			return;
		}
		leashes.put(staff.getUniqueId(), new Leash(target, Bukkit.getScheduler().runTaskTimer(plugin, () -> pull(staff, target), 1L, 1L)));
		InfoUtils.info(staff, target.getName() + "님을 목줄로 묶었습니다. 다시 우클릭하면 풀립니다.");
	}

	private void pull(Player staff, Player target) {
		if (staff.isDead() || target.isDead()) {
			unleash(staff.getUniqueId());
			return;
		}
		target.leaveVehicle();
		target.setFallDistance(0);
		Location goal = staff.getEyeLocation();
		goal.add(goal.getDirection().multiply(LEASH_LENGTH)).subtract(0, target.getHeight() / 2, 0);
		Location at = target.getLocation();
		if (at.getWorld() != goal.getWorld() || at.distanceSquared(goal) > LEASH_SNAP * LEASH_SNAP) {
			target.teleport(staff.getLocation());
			return;
		}
		// Pulled by velocity, not teleported: smooth for the player, and walls still stop them.
		// A quarter of the way per tick; more makes players with a high ping swing back and forth.
		Vector pull = goal.toVector().subtract(at.toVector()).multiply(0.25);
		target.setVelocity(pull.setY(pull.getY() + 0.08)); // 0.08 is one tick of gravity
	}

	// ── kick and ban ──

	private void kick(Player staff, Player target) {
		if (isProtected(staff, target)) return;
		disconnect(staff, target, "§c관리자에 의해 추방되었습니다.");
		InfoUtils.info(staff, target.getName() + "님을 추방했습니다.");
	}

	private void ban(Player staff, Player target) {
		if (isProtected(staff, target)) return;
		UUID uuid = target.getUniqueId();
		String name = target.getName();
		int now = Bukkit.getCurrentTick();
		BanRequest asked = banRequests.remove(staff.getUniqueId());
		if (asked == null || !asked.target().equals(uuid) || now - asked.tick() > BAN_CONFIRM_TICKS) {
			banRequests.put(staff.getUniqueId(), new BanRequest(uuid, now));
			InfoUtils.info(staff, "&c3초 안에 한 번 더 우클릭하면 " + name + "님을 밴합니다.");
			return;
		}
		Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
			try {
				NetworkBans.ban(uuid, name);
			} catch (RuntimeException e) {
				log.error("[GodStaff] Failed to ban {}", name, e);
				Bukkit.getScheduler().runTask(plugin, () -> InfoUtils.error(staff, name + "님을 밴하지 못했습니다. 로그를 확인해주세요."));
				return;
			}
			Bukkit.getScheduler().runTask(plugin, () -> {
				disconnect(staff, target, "§c서버에서 차단되었습니다.");
				InfoUtils.info(staff, name + "님을 밴했습니다. 해제: /신의지팡이 밴해제 " + name);
			});
		});
	}

	private static boolean isProtected(Player staff, Player target) {
		if (!Perms.admin(target, PERMISSION)) return false;
		InfoUtils.error(staff, "다른 관리자에게는 사용할 수 없습니다.");
		return true;
	}

	/** Through the proxy: a plain kick from this server only drops the player into the lobby. */
	@SuppressWarnings("UnstableApiUsage")
	private void disconnect(Player staff, Player target, String reason) {
		Player carrier = staff.isOnline() ? staff : target;
		if (!carrier.isOnline()) return;
		var out = ByteStreams.newDataOutput();
		out.writeUTF("KickPlayer");
		out.writeUTF(target.getName());
		out.writeUTF(reason);
		carrier.sendPluginMessage(plugin, PROXY, out.toByteArray());
	}
}
