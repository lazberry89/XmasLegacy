package org.lazberry.xmaslegacy.open;

import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.event.server.ServerCommandEvent;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.JedisService;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.api.ServerApiManager;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ServerUtils;
import redis.clients.jedis.JedisPubSub;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Closed or open, for main and wild. Closed: the whitelist is on, so only ops and whitelisted players get in, and the
 * proxy turns everyone else away before they even try ({@link ServerState#access}). Open: the whitelist is off and the
 * proxy lets ajQueue send the waiting players to main in order.
 * Main asks the web every 5 seconds whether the server opened ({@link ServerApiManager#isServerOpened}); once it has,
 * the state stays open until an admin closes it, so a failed web request never closes the server again.
 */
@Slf4j
@Components.Include(type = {ServerType.MAIN, ServerType.WILD})
public class ServerStateManager extends JedisPubSub implements Initiator, Listener {
	private static final long POLL_TICKS = 100; // 5 seconds
	private static final long ACCESS_TICKS = 600; // 30 seconds
	/** Kicked players save their data on quit; the server stops only after that. */
	private static final long SHUTDOWN_AFTER_KICK_TICKS = 100;

	private final XmasLegacy plugin;
	private final ServerApiManager api;
	private final boolean isMain = ServerUtils.is(ServerType.MAIN);
	private BukkitTask poll;
	private BukkitTask accessTask;

	@Inject
	public ServerStateManager(XmasLegacy plugin, ServerApiManager api) {
		this.plugin = plugin;
		this.api = api;
	}

	@Override
	public void init() {
		JedisService.subscribe(this, ServerState.CHANNEL);
		applyWhitelist(isOpen());
		accessTask = Bukkit.getScheduler().runTaskTimer(plugin, this::publishAccess, 20L, ACCESS_TICKS);
		// Runs for good: after a close (command or Redis) the next web reveal opens it again.
		if (isMain) poll = Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::checkWeb, POLL_TICKS, POLL_TICKS);
	}

	@Override
	public void close() {
		JedisService.unsubscribe(this);
		if (poll != null) poll.cancel();
		if (accessTask != null) accessTask.cancel();
	}

	public static boolean isOpen() {
		try {
			return JedisService.getFromJedis(ServerState.OPEN) != null;
		} catch (Exception e) {
			log.warn("[ServerOpen] Could not read the open state: {}", e.getMessage());
			return false;
		}
	}

	private void checkWeb() {
		if (isOpen()) return;
		api.isServerOpened().thenAccept(opened -> {
			if (opened) open("웹 주소 공개");
		});
	}

	/** @return false if it was open already */
	public boolean open(@NotNull String reason) {
		// The open time is the value: the proxy routes everyone through the queue for a while after it.
		if (!JedisService.setIfAbsent(ServerState.OPEN, String.valueOf(System.currentTimeMillis()))) return false;
		log.info("[ServerOpen] The server is open ({}).", reason);
		JedisService.publish(ServerState.CHANNEL, ServerState.MSG_OPEN);
		return true;
	}

	/** Back to closed: whitelist on, the queue paused. Main asks the web again. */
	public void close(@NotNull String reason) {
		JedisService.removeKey(ServerState.OPEN);
		log.info("[ServerOpen] The server is closed again ({}).", reason);
		JedisService.publish(ServerState.CHANNEL, ServerState.MSG_CLOSE);
	}

	@Override
	public void onMessage(String channel, String message) {
		// Off the server thread; an exception here would end the subscription.
		Bukkit.getScheduler().runTask(plugin, () -> {
			switch (message) {
				case ServerState.MSG_OPEN -> {
					applyWhitelist(true);
					Bukkit.broadcast(ColorUtils.chat("&a&l서버가 오픈되었습니다! &f크리아에 오신 것을 환영합니다."));
				}
				case ServerState.MSG_CLOSE -> applyWhitelist(false);
				case ServerState.MSG_RESET -> kickAndStop("서버 초기화가");
				case ServerState.MSG_LAND_RESET -> {
					if (!isMain) kickAndStop("야생 땅 초기화가");
				}
				default -> {}
			}
		});
	}

	private void applyWhitelist(boolean open) {
		Bukkit.setWhitelist(!open);
		log.info("[ServerOpen] Whitelist {} ({}).", open ? "off" : "on", open ? "open" : "closed");
	}

	/** whitelist add, op and the like: the proxy learns at once instead of at the next 30-second update. */
	@EventHandler
	public void onConsoleCommand(ServerCommandEvent e) {
		if (changesAccess(e.getCommand())) Bukkit.getScheduler().runTask(plugin, this::publishAccess);
	}

	@EventHandler
	public void onPlayerCommand(PlayerCommandPreprocessEvent e) {
		if (changesAccess(e.getMessage().substring(1))) Bukkit.getScheduler().runTask(plugin, this::publishAccess);
	}

	static boolean changesAccess(String command) {
		String label = command.trim().split(" ", 2)[0].toLowerCase();
		if (label.startsWith("minecraft:")) label = label.substring("minecraft:".length());
		return label.equals("whitelist") || label.equals("op") || label.equals("deop");
	}

	/** Main's OPs and whitelist count on wild too, so they are kept in one place: main's console. */
	@SuppressWarnings("deprecation") // the whitelist verdict is only known here
	@EventHandler
	public void onLogin(PlayerLoginEvent e) {
		if (isMain || e.getResult() != PlayerLoginEvent.Result.KICK_WHITELIST) return;
		try {
			if (JedisService.sismember(ServerState.access(ServerType.MAIN), e.getPlayer().getUniqueId().toString())) e.allow();
		} catch (Exception ex) {
			log.warn("[ServerOpen] Could not read main's access list: {}", ex.getMessage());
		}
	}

	/** The proxy reads this to turn away, while closed, players this server's whitelist would refuse anyway. */
	private void publishAccess() {
		Set<String> allowed = new HashSet<>();
		Stream.concat(Bukkit.getOperators().stream(), Bukkit.getWhitelistedPlayers().stream())
				.map(OfflinePlayer::getUniqueId)
				.forEach(uuid -> allowed.add(uuid.toString()));
		String key = ServerState.access(ServerUtils.getServerType(plugin));
		Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
			try {
				JedisService.replaceSet(key, allowed);
			} catch (Exception e) {
				log.warn("[ServerOpen] Could not publish who may join: {}", e.getMessage());
			}
		});
	}

	/** Step one of the server reset: everyone out, then stop; the wipe runs on the next start (ServerResetter). */
	private void kickAndStop(String what) {
		Bukkit.setWhitelist(true);
		for (Player p : Bukkit.getOnlinePlayers())
			p.kick(ColorUtils.chat("&c" + what + " 진행 중입니다.\n&7잠시 후 다시 접속해 주세요."));
		log.warn("[ServerReset] Everyone was kicked. Stopping in 5 seconds; the reset runs when this server starts again.");
		Bukkit.getScheduler().runTaskLater(plugin, Bukkit::shutdown, SHUTDOWN_AFTER_KICK_TICKS);
	}
}
