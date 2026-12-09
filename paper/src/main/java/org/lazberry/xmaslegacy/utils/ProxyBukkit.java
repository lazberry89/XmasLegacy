package org.lazberry.xmaslegacy.utils;

import lombok.extern.slf4j.Slf4j;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.JedisService;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import redis.clients.jedis.JedisPubSub;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Bukkit-like calls that reach the whole network instead of this server, through Redis.
 * <ul>
 *   <li>Player counts: every server writes its own count every 5 seconds and reads the others', so
 *       {@link #getOnlineCount()} never waits on Redis but can be up to ~5 seconds old for other servers.</li>
 *   <li>Broadcasts: published once; every server that matches the given types shows it to its players.</li>
 * </ul>
 * Every method has a twin taking {@link ServerType}s that limits it to those servers; with none given it means all.
 */
@Slf4j
@Components.Include(type = ServerType.GLOBAL)
public final class ProxyBukkit extends JedisPubSub implements Initiator {
	private static final String CHANNEL = "xmas:broadcast";
	private static final String COUNT_KEY = "network:players:";
	private static final long REFRESH_TICKS = 100;
	private static final long COUNT_TTL_SECONDS = 15; // a crashed server stops counting after this

	private static ProxyBukkit instance;

	private final XmasLegacy plugin;
	private final ServerType self;
	private final Map<ServerType, Integer> counts = new EnumMap<>(ServerType.class);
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
		} catch (Exception ignored) {
			// Redis may already be closed on shutdown; the key expires on its own.
		}
		instance = null;
	}

	private void refreshCounts() {
		try {
			JedisService.setWithExpire(COUNT_KEY + self.name(), String.valueOf(Bukkit.getOnlinePlayers().size()), COUNT_TTL_SECONDS);
			Map<ServerType, Integer> read = new EnumMap<>(ServerType.class);
			for (ServerType type : ServerType.values()) {
				String value = JedisService.getFromJedis(COUNT_KEY + type.name());
				if (value != null) read.put(type, Integer.parseInt(value));
			}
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
