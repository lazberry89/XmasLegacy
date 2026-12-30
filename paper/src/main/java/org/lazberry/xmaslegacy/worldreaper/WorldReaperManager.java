package org.lazberry.xmaslegacy.worldreaper;

import org.lazberry.xmaslegacy.balance.Balance;
import lombok.extern.slf4j.Slf4j;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.region.Region;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.KeyUtils;
import org.lazberry.xmaslegacy.utils.ServerUtils;
import org.lazberry.xmaslegacy.transfer.ServerTransfer;
import org.lazberry.xmaslegacy.transfer.TransferResult;
import org.lazberry.xmaslegacy.wild.WildWorlds;
import org.lazberry.xmaslegacy.wild.WildernessReturn;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Waypoints marked by beacons, and which of them each player has unlocked. Each server has its own
 * world_reaper.yml, so wild only lists wild's waypoints. On wild a move has a cooldown.
 */
@Slf4j
@Components.Include(type = {ServerType.MAIN, ServerType.WILD})
public class WorldReaperManager implements Initiator {
	public static final String PERMISSION = "worldreaper";
	private static final double UNLOCK_RADIUS = 6;
	/** In the player's own data, so HuskSync carries it along with the inventory. */
	/** Per server: HuskSync carries the data between servers, and ids of one server must not unlock another's. */
	private final NamespacedKey UNLOCKED = KeyUtils.get(ServerUtils.is(ServerType.WILD) ? "world_reaper_unlocked_wild" : "world_reaper_unlocked");
	/** shortcut: in memory, so a restart clears cooldowns; fine for a cooldown of minutes. */
	private final Map<UUID, Long> lastUse = new ConcurrentHashMap<>();
	private static final PersistentDataType<?, List<String>> IDS = PersistentDataType.LIST.strings();

	public record Waypoint(@NotNull String id, @NotNull String name, @NotNull Location beacon) {
		/** On top of the beacon. */
		public @NotNull Location destination() {
			return beacon.clone().add(0.5, 1, 0.5);
		}
	}

	private final File file;
	/** In the order they were registered, which is the menu's order. */
	private final Map<String, Waypoint> waypoints = new LinkedHashMap<>();

	@Inject
	public WorldReaperManager(XmasLegacy plugin) {
		this.file = new File(plugin.getDataFolder(), "world_reaper.yml");
	}

	@Override
	public void init() {
		var config = YamlConfiguration.loadConfiguration(file);
		for (String id : config.getKeys(false)) {
			Location loc = config.getLocation(id + ".location");
			if (loc == null || loc.getWorld() == null) {
				log.error("[WorldReaper] Waypoint {} has no loaded world. Skipping.", id);
				continue;
			}
			waypoints.put(id, new Waypoint(id, config.getString(id + ".name", id), loc));
		}
		log.info("[WorldReaper] Loaded {} waypoints.", waypoints.size());
		restoreBeacons();
		moveWildSpawn();
	}

	/** Beacons cannot be broken, so one missing from the wilderness means its land was made again (server reset). */
	private void restoreBeacons() {
		for (Waypoint w : waypoints.values()) {
			if (!isWilderness(w)) continue;
			Block block = w.beacon().getBlock();
			if (block.getType() == Material.BEACON) continue;
			block.setType(Material.BEACON);
			for (int up = 1; up <= 2; up++) { // players arrive on top of it
				Block above = block.getRelative(0, up, 0);
				if (!above.isPassable()) above.setType(Material.AIR);
			}
			log.info("[WorldReaper] Put the beacon of {} back.", w.id());
		}
	}

	private Optional<Waypoint> wildSpawn() {
		return waypoints.values().stream().filter(WorldReaperManager::isWilderness).findFirst();
	}

	/** The wilderness spawn is its first waypoint. */
	private void moveWildSpawn() {
		wildSpawn().ifPresent(w -> w.beacon().getWorld().setSpawnLocation(w.destination()));
	}

	private static boolean isWilderness(Waypoint w) {
		return ServerUtils.is(ServerType.WILD) && w.beacon().getWorld().getName().equals(WildWorlds.WILDERNESS);
	}

	/** The beacon of a waypoint. It cannot be broken until the waypoint is removed. */
	boolean isWaypoint(@NotNull Block block) {
		return block.getType() == Material.BEACON
				&& waypoints.values().stream().anyMatch(w -> w.beacon().getBlock().equals(block));
	}

	private void save() {
		var config = new YamlConfiguration();
		for (Waypoint w : waypoints.values()) {
			config.set(w.id() + ".name", w.name());
			config.set(w.id() + ".location", w.beacon());
		}
		try {
			config.save(file);
		} catch (IOException e) {
			log.error("[WorldReaper] Failed to save waypoints.", e);
		}
	}

	public @NotNull Collection<Waypoint> waypoints() {
		return waypoints.values();
	}

	public @Nullable Waypoint get(@NotNull String id) {
		return waypoints.get(id);
	}

	/** Replaces a waypoint with the same id. */
	public void add(@NotNull Waypoint waypoint) {
		waypoints.put(waypoint.id(), waypoint);
		save();
		moveWildSpawn();
	}

	public boolean remove(@NotNull String id) {
		if (waypoints.remove(id) == null) return false;
		save();
		moveWildSpawn();
		return true;
	}

	public @NotNull List<String> unlocked(@NotNull Player p) {
		return p.getPersistentDataContainer().getOrDefault(UNLOCKED, IDS, List.of());
	}

	/** Unlocks every waypoint the player is near and has not unlocked yet. */
	void checkNearby(@NotNull Player p) {
		Location at = p.getLocation();
		List<String> unlocked = null;
		for (Waypoint w : waypoints.values()) {
			if (w.beacon().getWorld() != at.getWorld() || w.beacon().distanceSquared(at) > UNLOCK_RADIUS * UNLOCK_RADIUS) continue;
			if (unlocked == null) unlocked = new ArrayList<>(unlocked(p));
			if (unlocked.contains(w.id())) continue;
			unlocked.add(w.id());
			p.getPersistentDataContainer().set(UNLOCKED, IDS, unlocked);
			p.showTitle(Title.title(ColorUtils.chat("&b" + w.name()), ColorUtils.chat("&7월드리퍼에 새 장소가 기록되었습니다")));
			p.playSound(p, Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.6f, 1.2f);
		}
	}

	/** Where this waypoint takes the player instead of its beacon: the wilderness spawn leads back to where they last were in it. Null for the beacon. */
	@Nullable Location lastSpot(@NotNull Player p, @NotNull Waypoint w) {
		if (!w.equals(wildSpawn().orElse(null)) || p.getWorld().equals(w.beacon().getWorld())) return null;
		return WildernessReturn.spot(p);
	}

	/** Starts the cooldown of a move, on wild. False if the player may not move, which they are told. */
	private boolean startCooldown(Player p) {
		if (!ServerUtils.is(ServerType.WILD)) return true;
		long left = lastUse.getOrDefault(p.getUniqueId(), 0L) + Balance.REAPER_SECONDS.getAsInt() * 1000L - System.currentTimeMillis();
		if (left > 0) {
			InfoUtils.error(p, "월드리퍼를 다시 쓰려면 " + (left / 60_000) + "분 " + (left / 1000 % 60) + "초 남았습니다.");
			return false;
		}
		lastUse.put(p.getUniqueId(), System.currentTimeMillis());
		return true;
	}

	private void moveFailed(Player p) {
		lastUse.remove(p.getUniqueId());
		InfoUtils.error(p, "이동에 실패했습니다. 바로 다시 쓸 수 있습니다.");
	}

	void teleport(@NotNull Player p, @NotNull Waypoint w) {
		if (!startCooldown(p)) return;
		Location last = lastSpot(p, w);
		Location to = last != null ? last : w.destination();
		if (last == null) to.setRotation(p.getYaw(), p.getPitch());
		else WildernessReturn.holdPortal(p);
		p.teleportAsync(to).thenAccept(done -> arrived(p, done));
	}

	/** To the top of the player's own region. */
	void teleport(@NotNull Player p, @NotNull Region region) {
		if (!startCooldown(p)) return;
		region.getWorld().getChunkAtAsync(region.getChunkX(), region.getChunkZ()).thenCompose(chunk -> {
			Location to = region.safeTop(chunk);
			to.setRotation(p.getYaw(), p.getPitch());
			return p.teleportAsync(to);
		}).thenAccept(done -> arrived(p, done));
	}

	private void arrived(Player p, boolean done) {
		if (done) p.playSound(p, Sound.ENTITY_ENDERMAN_TELEPORT, 0.6f, 1.0f);
		else moveFailed(p);
	}

	/** Wild from main, main from wild. Wild itself puts players back where they logged out of it (HuskSync leaves locations alone). */
	void toOtherServer(@NotNull Player p) {
		if (!startCooldown(p)) return;
		boolean wild = ServerUtils.is(ServerType.WILD);
		InfoUtils.info(p, wild ? "메인서버(크리아 마을)로 이동합니다.." : "야생서버로 이동합니다..");
		ServerTransfer.transfer(p.getUniqueId(), (wild ? ServerType.MAIN : ServerType.WILD).getName()).thenAcceptAsync(result -> {
			if (result != TransferResult.SUCCESS && p.isOnline()) moveFailed(p); // gone from here: the answer was lost, not the move
		}, Bukkit.getScheduler().getMainThreadExecutor(XmasLegacy.getInstance()));
	}

	/** Gives the item if the player has none, e.g. on joining or after death. One from an older version gets today's text. */
	void give(@NotNull Player p) {
		var contents = p.getInventory().getContents();
		for (int i = 0; i < contents.length; i++) {
			if (!WorldReaper.is(contents[i])) continue;
			var current = WorldReaper.create();
			if (!current.isSimilar(contents[i])) p.getInventory().setItem(i, current);
			return;
		}
		p.getInventory().addItem(WorldReaper.create()); // full inventory: tried again on next join or respawn
	}
}
