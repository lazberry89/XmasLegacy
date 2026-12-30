package org.lazberry.xmaslegacy.utils;

import com.destroystokyo.paper.profile.ProfileProperty;
import com.google.gson.Gson;
import lombok.extern.slf4j.Slf4j;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.JedisService;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import redis.clients.jedis.JedisPubSub;

import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Bukkit-like calls that reach the whole network instead of this server, through Redis.
 * <ul>
 *   <li>Player counts: every server writes its own count every 5 seconds and reads the others', so
 *       {@link #getOnlineCount()} never waits on Redis but can be up to ~5 seconds old for other servers.</li>
 *   <li>Player lists: written along with the counts, read only when somebody asks ({@link #getPlayers}).</li>
 *   <li>Broadcasts: published once; every server that matches the given types shows it to its players.</li>
 * </ul>
 * Every method has a twin taking {@link ServerType}s that limits it to those servers; with none given it means all.
 */
@Slf4j
@Components.Include(type = ServerType.GLOBAL)
public final class ProxyBukkit extends JedisPubSub implements Initiator {
	private static final String CHANNEL = "xmas:broadcast";
	private static final String COUNT_KEY = "network:players:";
	private static final String LIST_KEY = "network:player_list:";
	private static final Gson GSON = new Gson();
	private static final long REFRESH_TICKS = 100;
	private static final long COUNT_TTL_SECONDS = 15; // a crashed server stops counting after this

	private static ProxyBukkit instance;

	private final XmasLegacy plugin;
	private final ServerType self;
	private final Map<ServerType, Integer> counts = new EnumMap<>(ServerType.class);
	private volatile Map<UUID, OnlinePlayer> players = Map.of();
	private BukkitTask task;

	@Inject
	public ProxyBukkit(XmasLegacy plugin) {
		this.plugin = plugin;
		this.self = ServerUtils.getServerType(plugin);
	}

	@Override
	public void init() {
		instance = this;
		JedisService.subscribe(this, CHANNEL);
		task = Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::refreshCounts, 0, REFRESH_TICKS);
	}

	@Override
	public void close() {
		if (task != null) task.cancel();
		JedisService.unsubscribe(this);
		try {
			JedisService.removeKey(COUNT_KEY + self.name());
			JedisService.removeKey(LIST_KEY + self.name());
		} catch (Exception ignored) {
			// Redis may already be closed on shutdown; the key expires on its own.
		}
		instance = null;
	}

	private void refreshCounts() {
		try {
			JedisService.setWithExpire(COUNT_KEY + self.name(), String.valueOf(Bukkit.getOnlinePlayers().size()), COUNT_TTL_SECONDS);
			JedisService.setWithExpire(LIST_KEY + self.name(), GSON.toJson(here(self)), COUNT_TTL_SECONDS);
			Map<ServerType, Integer> read = new EnumMap<>(ServerType.class);
			for (ServerType type : ServerType.values()) {
				String value = JedisService.getFromJedis(COUNT_KEY + type.name());
				if (value != null) read.put(type, Integer.parseInt(value));
			}
			players = getPlayers().stream().collect(Collectors.toMap(OnlinePlayer::uuid, p -> p));
			synchronized (counts) {
				counts.clear();
				counts.putAll(read);
			}
		} catch (Exception e) {
			log.warn("Could not refresh network player counts: {}", e.getMessage());
		}
	}

	/** Players on the whole network. */
	public static int getOnlineCount() {
		return getOnlineCount(ServerType.values());
	}

	/** Players on the servers of these types; this server's own count is always live. */
	public static int getOnlineCount(@NotNull ServerType... types) {
		ProxyBukkit p = instance;
		if (p == null) return Bukkit.getOnlinePlayers().size();
		int total = 0;
		synchronized (p.counts) {
			Set<ServerType> targets = types.length == 0 ? EnumSet.allOf(ServerType.class) : EnumSet.copyOf(Arrays.asList(types));
			for (ServerType type : targets) {
				total += type == p.self ? Bukkit.getOnlinePlayers().size() : p.counts.getOrDefault(type, 0);
			}
		}
		return total;
	}

	/** @param texture the skin as Mojang encodes it, or null; a head of a player on another server needs it */
	public record OnlinePlayer(@NotNull UUID uuid, @NotNull String name, @NotNull String server, @Nullable String texture) {}

	private static List<OnlinePlayer> here(ServerType self) {
		return Bukkit.getOnlinePlayers().stream().map(p -> new OnlinePlayer(p.getUniqueId(), p.getName(), self.getName(),
				p.getPlayerProfile().getProperties().stream().filter(x -> x.getName().equals("textures")).map(ProfileProperty::getValue).findFirst().orElse(null))).toList();
	}

	/** Everyone on the network by name, the lobby included; up to ~5 seconds old for other servers. Reads Redis: call it off the main thread. */
	public static @NotNull List<OnlinePlayer> getPlayers() {
		ServerType self = ServerUtils.getServerType(XmasLegacy.getInstance());
		Map<UUID, OnlinePlayer> found = new HashMap<>(); // someone switching servers may be on two lists
		for (ServerType type : ServerType.values()) {
			if (type == self) continue;
			try {
				String json = JedisService.getFromJedis(LIST_KEY + type.name());
				if (json != null) for (OnlinePlayer p : GSON.fromJson(json, OnlinePlayer[].class)) found.put(p.uuid(), p);
			} catch (Exception e) {
				log.warn("Could not read the players of {}: {}", type.getName(), e.getMessage());
			}
		}
		here(self).forEach(p -> found.put(p.uuid(), p));
		return found.values().stream().sorted(Comparator.comparing(OnlinePlayer::name, String.CASE_INSENSITIVE_ORDER)).toList();
	}

	/** Somebody on any server, or null; up to ~5 seconds old. Never waits on Redis. */
	public static @Nullable OnlinePlayer find(@NotNull UUID uuid) {
		ProxyBukkit p = instance;
		return p == null ? null : p.players.get(uuid);
	}

	/** The name of a player, on this server or not; null if they are offline and never were here. */
	public static @Nullable String nameOf(@NotNull UUID uuid) {
		OnlinePlayer seen = find(uuid);
		return seen != null ? seen.name() : Bukkit.getOfflinePlayer(uuid).getName();
	}

	/** Shows a chat message to everyone on the network. */
	public static void broadcast(@NotNull Component message) {
		broadcast(message, ServerType.values());
	}

	/** Shows a chat message to everyone on the servers of these types. */
	public static void broadcast(@NotNull Component message, @NotNull ServerType... types) {
		ServerType[] targets = types.length == 0 ? ServerType.values() : types;
		String packet = Arrays.stream(targets).map(Enum::name).collect(Collectors.joining(","))
				+ "|" + GsonComponentSerializer.gson().serialize(message);
		ProxyBukkit p = instance;
		Bukkit.getScheduler().runTaskAsynchronously(p != null ? p.plugin : XmasLegacy.getInstance(), () -> {
			try {
				JedisService.publish(CHANNEL, packet);
			} catch (Exception e) {
				// Without Redis at least this server hears it.
				log.warn("Network broadcast failed, showing it here only: {}", e.getMessage());
				if (p == null || Arrays.asList(targets).contains(p.self)) Bukkit.broadcast(message);
			}
		});
	}

	@Override
	public void onMessage(String channel, String message) {
		if (!CHANNEL.equals(channel)) return;
		int split = message.indexOf('|');
		if (split < 0) return;
		boolean forUs = Arrays.stream(message.substring(0, split).split(",")).anyMatch(self.name()::equals);
		if (!forUs) return;
		try {
			Bukkit.broadcast(GsonComponentSerializer.gson().deserialize(message.substring(split + 1)));
		} catch (Exception e) {
			log.warn("Ignored a broken network broadcast", e);
		}
	}
}
