package org.lazberry.xmaslegacy.backup;

import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.JedisService;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.backup.Snapshot.Part;
import org.lazberry.xmaslegacy.bags.Bag;
import org.lazberry.xmaslegacy.bags.BagManager;
import org.lazberry.xmaslegacy.bags.database.BagSaveManager;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.join.PlayerDataReadyBridge;
import org.lazberry.xmaslegacy.user.User;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.user.database.UserSaveManager;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.Perms;
import org.lazberry.xmaslegacy.utils.ServerUtils;
import redis.clients.jedis.JedisPubSub;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Saves every online player's items and user info every {@value #EVERY_MINUTES} minutes and when they leave, and puts
 * a saved state back. A restore is only marked in the DB; the server the player is on (now, or on their next join)
 * applies it, so no other copy of the player (memory, Redis, HuskSync) is saved over it.
 */
@Slf4j
@Components.Exclude(type = ServerType.LOBBY)
public class SnapshotManager extends JedisPubSub implements Initiator {
	public static final String FEATURE = "restore";
	private static final String CHANNEL = "snapshot-restore";
	private static final int EVERY_MINUTES = 10;
	static final int KEEP_DAYS = 14;

	private final XmasLegacy plugin;
	private final SqlSnapshotRepository repo;
	private final UserManager users;
	private final UserSaveManager userSaves;
	private final BagManager bags;
	private final BagSaveManager bagSaves;
	private final PlayerDataReadyBridge dataReady;
	/** Players whose waiting restore is being looked up or applied. Main thread only. */
	private final Set<UUID> busy = new HashSet<>();
	private BukkitTask task;

	@Inject
	public SnapshotManager(XmasLegacy plugin, SqlSnapshotRepository repo, UserManager users, UserSaveManager userSaves,
	                       BagManager bags, BagSaveManager bagSaves, PlayerDataReadyBridge dataReady) {
		this.plugin = plugin;
		this.repo = repo;
		this.users = users;
		this.userSaves = userSaves;
		this.bags = bags;
		this.bagSaves = bagSaves;
		this.dataReady = dataReady;
	}

	@Override
	public void init() {
		JedisService.subscribe(this, CHANNEL);
		long period = EVERY_MINUTES * 60 * 20L;
		task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
			Bukkit.getOnlinePlayers().forEach(p -> record(p, "자동"));
			async(() -> {
				int gone = repo.deleteBefore(System.currentTimeMillis() - TimeUnit.DAYS.toMillis(KEEP_DAYS));
				if (gone > 0) log.info("[Snapshot] Deleted {} snapshots older than {} days.", gone, KEEP_DAYS);
			});
		}, period, period);
	}

	@Override
	public void close() {
		if (task != null) task.cancel();
		JedisService.unsubscribe(this);
	}

	// ---- saving ----

	/** Everything of the player's is loaded here. A dead player's items are on the ground, and a respawn drops what is given now. */
	private boolean isReady(Player p) {
		UUID uuid = p.getUniqueId();
		return p.isOnline() && !p.isDead() && dataReady.isReady(uuid) && users.getUser(uuid) != null && bags.isLoaded(uuid);
	}

	/** Main thread. Nothing happens for a player who is not fully loaded yet: a half state would only mislead. */
	void record(@NotNull Player p, @NotNull String cause) {
		if (isReady(p)) async(save(p, cause));
	}

	/** Main thread; the returned part is not. */
	private Work save(Player p, String cause) {
		User user = Objects.requireNonNull(users.getUser(p.getUniqueId()));
		var data = SnapshotData.capture(p, user, Objects.requireNonNull(bags.getBag(p.getUniqueId())));
		long items = Arrays.stream(p.getInventory().getContents()).filter(Objects::nonNull).count();
		var snapshot = new Snapshot(0, p.getUniqueId(), p.getName(), ServerUtils.getServerType(plugin).getName(), cause, System.currentTimeMillis(),
				String.format("%,d$ · 레벨 %d · 아이템 %d칸", user.getDollars(), user.getLevel(), items), null);
		return () -> repo.save(snapshot, data.get());
	}

	// ---- restoring ----

	/** Off the main thread. Applied at once if the player is on main or wild, else on their next join. */
	void request(@NotNull Snapshot s, @NotNull Part part, @NotNull String admin) throws Exception {
		repo.setPending(s, part + ":" + admin);
		log.warn("[Snapshot] {} asked to restore {} of {} ({}) to {}.", admin, part, s.name(), s.uuid(), s.when());
		sync(() -> collect(s.uuid()));
		JedisService.publish(CHANNEL, "RESTORE:" + s.uuid());
	}

	/** Main thread. Waits until the player is loaded and alive, then applies what waits for them, if anything. */
	void collect(@NotNull UUID uuid) {
		Player p = Bukkit.getPlayer(uuid);
		if (p == null || !busy.add(uuid)) return;
		Bukkit.getScheduler().runTaskTimer(plugin, timer -> {
			if (!p.isOnline()) busy.remove(uuid);
			else if (!isReady(p)) return;
			else CompletableFuture.runAsync(() -> claim(p)).whenComplete((v, e) -> {
				if (e != null) log.error("[Snapshot] Failed to restore {}", p.getName(), e);
				sync(() -> busy.remove(uuid));
			});
			timer.cancel();
		}, 1, 20);
	}

	private void claim(Player p) {
		Snapshot s = null;
		try {
			s = repo.claimPending(p.getUniqueId());
			if (s == null) return;
			SnapshotData data = repo.load(s.id());
			if (data == null) return;
			var items = data.items();
			User saved = User.fromJson(data.user());
			String[] asked = Objects.requireNonNull(s.pending()).split(":", 2);
			Part part = Part.valueOf(asked[0]);

			// The state being replaced is safe in the DB before anything is touched, so a wrong restore can be undone.
			Work before = onMain(() -> {
				if (!isReady(p)) return null;
				p.closeInventory(); // the item on the cursor goes back first
				return save(p, "복구 전");
			});
			if (before != null) before.run();
			if (before == null || !onMain(() -> isReady(p) && apply(p, part, data, items, saved))) {
				repo.setPending(s, s.pending()); // left meanwhile: next time
				return;
			}
			log.warn("[Snapshot] Restored {} of {} to {} for {}.", part, p.getName(), s.when(), asked[1]);
			tellAdmins("&a" + p.getName() + "님을 " + s.when() + " 상태로 복구했습니다. &7(" + part.label + ", " + asked[1] + ")");
			String when = s.when();
			sync(() -> {
				p.sendMessage(ColorUtils.chat("&a관리자가 회원님을 &f" + when + "&a 상태로 복구했습니다. &7(" + part.label + ")"));
				p.playSound(p, Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
			});
		} catch (Exception e) {
			log.error("[Snapshot] Failed to restore {} to snapshot {}", p.getName(), s == null ? "?" : s.id(), e);
			tellAdmins("&c" + p.getName() + "님의 복구에 실패했습니다. 서버 로그를 확인해주세요.");
		}
	}

	/** Main thread. */
	private boolean apply(Player p, Part part, SnapshotData data, SnapshotData.Items items, User saved) {
		p.closeInventory();
		if (part != Part.USER) {
			Bag bag = Objects.requireNonNull(bags.getBag(p.getUniqueId()));
			SnapshotData.applyItems(p, bag, data, items);
			bagSaves.saveBag(bag);
		}
		if (part != Part.ITEMS) {
			Objects.requireNonNull(users.getUser(p.getUniqueId())).restore(saved);
			userSaves.saveAsyncAll();
		}
		return true;
	}

	/** Admins on main and wild. */
	private void tellAdmins(String text) {
		try {
			JedisService.publish(CHANNEL, "TELL:" + text);
		} catch (RuntimeException e) {
			log.warn("[Snapshot] Could not tell the admins: {}", text, e);
		}
	}

	@Override
	public void onMessage(String channel, String message) {
		if (!CHANNEL.equals(channel)) return;
		String[] parts = message.split(":", 2);
		if (parts.length < 2) return;
		if (parts[0].equals("TELL")) {
			sync(() -> Bukkit.getOnlinePlayers().stream().filter(p -> Perms.admin(p, FEATURE)).forEach(p -> p.sendMessage(ColorUtils.chat(parts[1]))));
			return;
		}
		try {
			UUID uuid = UUID.fromString(parts[1]);
			sync(() -> collect(uuid));
		} catch (IllegalArgumentException ignored) {
			// an exception here would end the subscription
		}
	}

	// ---- threads ----

	interface Work {
		void run() throws Exception;
	}

	void async(@NotNull Work work) {
		CompletableFuture.runAsync(() -> {
			try {
				work.run();
			} catch (Exception e) {
				log.error("[Snapshot] A background step failed", e);
			}
		});
	}

	void sync(@NotNull Runnable run) {
		if (plugin.isEnabled()) Bukkit.getScheduler().runTask(plugin, run);
	}

	private <T> @Nullable T onMain(java.util.concurrent.Callable<T> call) throws Exception {
		return Bukkit.getScheduler().callSyncMethod(plugin, call).get(10, TimeUnit.SECONDS);
	}
}
