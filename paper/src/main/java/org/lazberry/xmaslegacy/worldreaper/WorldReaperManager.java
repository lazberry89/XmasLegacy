package org.lazberry.xmaslegacy.worldreaper;

import lombok.extern.slf4j.Slf4j;
import net.kyori.adventure.title.Title;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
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
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.KeyUtils;
import org.lazberry.xmaslegacy.utils.ServerUtils;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Waypoints marked by beacons, and which of them each player has unlocked. Each server has its own
 * world_reaper.yml, so wild only lists wild's waypoints. On wild a move costs {@link #WILD_COST} and has a cooldown.
 */
@Slf4j
@Components.Include(type = {ServerType.MAIN, ServerType.WILD})
public class WorldReaperManager implements Initiator {
	public static final String PERMISSION = "worldreaper";
	private static final double UNLOCK_RADIUS = 6;
	/** In the player's own data, so HuskSync carries it along with the inventory. */
	/** Per server: HuskSync carries the data between servers, and ids of one server must not unlock another's. */
	private final NamespacedKey UNLOCKED = KeyUtils.get(ServerUtils.is(ServerType.WILD) ? "world_reaper_unlocked_wild" : "world_reaper_unlocked");
	static final int WILD_COST = 1000;
	static final long WILD_COOLDOWN_MILLIS = TimeUnit.MINUTES.toMillis(5);
	/** shortcut: in memory, so a restart clears cooldowns; fine for a 5 minute cooldown. */
	private final Map<UUID, Long> lastUse = new ConcurrentHashMap<>();
	private final UserManager um;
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
	public WorldReaperManager(XmasLegacy plugin, UserManager um) {
		this.file = new File(plugin.getDataFolder(), "world_reaper.yml");
		this.um = um;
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
	}

	public boolean remove(@NotNull String id) {
		if (waypoints.remove(id) == null) return false;
		save();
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

	void teleport(@NotNull Player p, @NotNull Waypoint w) {
		boolean paid = ServerUtils.is(ServerType.WILD);
		if (paid) {
			long left = lastUse.getOrDefault(p.getUniqueId(), 0L) + WILD_COOLDOWN_MILLIS - System.currentTimeMillis();
			if (left > 0) {
				InfoUtils.error(p, "월드리퍼를 다시 쓰려면 " + (left / 60_000) + "분 " + (left / 1000 % 60) + "초 남았습니다.");
				return;
			}
			if (!um.withdraw(p.getUniqueId(), WILD_COST)) {
				InfoUtils.error(p, "야생에서 월드리퍼를 쓰려면 " + WILD_COST + "원이 필요합니다.");
				return;
			}
			lastUse.put(p.getUniqueId(), System.currentTimeMillis());
		}
		Location to = w.destination();
		to.setRotation(p.getYaw(), p.getPitch());
		p.teleportAsync(to).thenAccept(done -> {
			if (done) {
				p.playSound(p, Sound.ENTITY_ENDERMAN_TELEPORT, 0.6f, 1.0f);
				if (paid) p.sendActionBar(ColorUtils.chat("&b월드리퍼 &7- &f" + WILD_COST + "원을 사용했습니다."));
			} else if (paid) {
				um.deposit(p.getUniqueId(), WILD_COST);
				lastUse.remove(p.getUniqueId());
				InfoUtils.error(p, "이동에 실패해서 " + WILD_COST + "원을 돌려드렸습니다.");
			}
		});
	}

	/** Gives the item if the player has none, e.g. on joining or after death. */
	void give(@NotNull Player p) {
		for (var item : p.getInventory().getContents()) if (WorldReaper.is(item)) return;
		p.getInventory().addItem(WorldReaper.create()); // full inventory: tried again on next join or respawn
	}
}
