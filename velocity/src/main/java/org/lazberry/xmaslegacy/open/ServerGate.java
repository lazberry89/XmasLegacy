package org.lazberry.xmaslegacy.open;

import com.velocitypowered.api.event.EventTask;
import com.velocitypowered.api.event.ResultedEvent;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.LoginEvent;
import com.velocitypowered.api.event.player.ServerPostConnectEvent;
import com.velocitypowered.api.event.player.ServerPreConnectEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.JedisService;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.Velocity;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;
import redis.clients.jedis.JedisPubSub;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * The proxy side of the server opening ({@link ServerState}).
 * <ul>
 *   <li>Closed: only players main or wild would let in (their ops and whitelist) reach them; everyone else waits in
 *   the lobby, already in ajQueue's queue for main, which stays paused.</li>
 *   <li>Opening: the queue is unpaused and ajQueue sends the waiting players to main in order. For
 *   {@link #QUEUE_PERIOD_MILLIS} after it, and whenever main is full, new players also go through the queue.</li>
 *   <li>Server reset: everyone is disconnected and nobody gets in until every server finished its wipe.</li>
 * </ul>
 * When Redis cannot be read the gate stays open, as the ban check does: otherwise nobody could join.
 */
@Listeners
public class ServerGate extends JedisPubSub implements Initiator {
	public static final String MAIN = ServerType.MAIN.getName();
	public static final String LOBBY = ServerType.LOBBY.getName();
	/** After opening, everyone goes through the queue for this long, so the first rush is let in in order. */
	static final long QUEUE_PERIOD_MILLIS = TimeUnit.MINUTES.toMillis(10);
	/** ajQueue registers its commands on proxy start too; wait for it before pausing. */
	private static final long QUEUE_COMMAND_DELAY_SECONDS = 5;
	private static final long LET_IN_SECONDS = 3;

	/** Sent to the lobby by the router to wait for main: queued once they arrive there. */
	private static final Set<UUID> toQueue = ConcurrentHashMap.newKeySet();

	@Override
	public void init() {
		JedisService.subscribe(this, ServerState.CHANNEL);
		Velocity.getInstance().getScheduler().buildTask(Velocity.getVelocityInstance(), () -> {
			if (openedAt() == null) pauseQueue(true);
		}).delay(QUEUE_COMMAND_DELAY_SECONDS, TimeUnit.SECONDS).schedule();
		Velocity.getInstance().getScheduler().buildTask(Velocity.getVelocityInstance(), ServerGate::letInWaitingAdmins)
				.repeat(LET_IN_SECONDS, TimeUnit.SECONDS).schedule();
	}

	/**
	 * While closed the queue does not move, so someone added to the whitelist after joining would wait forever:
	 * players in the lobby who may enter main now are sent there.
	 */
	private static void letInWaitingAdmins() {
		if (openedAt() != null) return;
		var main = Velocity.getInstance().getServer(MAIN).orElse(null);
		if (main == null) return;
		for (Player p : Velocity.getInstance().getAllPlayers()) {
			var current = p.getCurrentServer().orElse(null);
			if (current == null || !current.getServerInfo().getName().equalsIgnoreCase(LOBBY)) continue;
			if (!hasAccess(p.getUniqueId(), MAIN)) continue;
			p.createConnectionRequest(main).fireAndForget();
		}
	}

	@Override
	public void close() {
		JedisService.unsubscribe(this);
	}

	// ---- state ----

	/** Null while closed or when Redis cannot be read. */
	static Long openedAt() {
		try {
			String value = JedisService.getFromJedis(ServerState.OPEN);
			return value == null ? null : Long.parseLong(value);
		} catch (Exception e) {
			Velocity.logger().warn("[ServerGate] Could not read the open state: {}", e.getMessage());
			return 0L; // treated as open long ago: let people in
		}
	}

	/** Main's list counts everywhere: OPs and the whitelist are kept on main. */
	private static boolean hasAccess(UUID uuid, String server) {
		try {
			return JedisService.sismember(ServerState.access(MAIN), uuid.toString())
					|| JedisService.sismember(ServerState.access(server), uuid.toString());
		} catch (Exception e) {
			return true;
		}
	}

	private static boolean resetting() {
		try {
			return JedisService.scard(ServerState.RESET_PENDING) > 0;
		} catch (Exception e) {
			return false;
		}
	}

	private static boolean isPlayable(String server) {
		return ServerType.getUserValidServers().stream().anyMatch(t -> t.getName().equalsIgnoreCase(server));
	}

	/**
	 * Whether the router may send this player straight to {@code server}. Blocking: call it off the event thread.
	 * False means the player waits in the lobby queue instead.
	 */
	public static boolean mayEnterDirectly(@NotNull Player player, @NotNull RegisteredServer server) {
		String name = server.getServerInfo().getName();
		if (!isPlayable(name) || hasAccess(player.getUniqueId(), name)) return true;
		Long opened = openedAt();
		if (opened == null) return false;
		if (!name.equalsIgnoreCase(MAIN)) return true;
		if (System.currentTimeMillis() - opened < QUEUE_PERIOD_MILLIS) return false;
		return !isFull(server);
	}

	private static boolean isFull(RegisteredServer server) {
		try {
			var players = server.ping().get(2, TimeUnit.SECONDS).getPlayers();
			return players.isPresent() && players.get().getOnline() >= players.get().getMax();
		} catch (Exception e) {
			return false; // the router already skips servers that do not answer
		}
	}

	/** The router sent this player to the lobby to wait: they join the queue once there. */
	public static void queueOnArrival(@NotNull UUID uuid) {
		toQueue.add(uuid);
	}

	// ---- events ----

	@Subscribe
	public EventTask refuseDuringReset(LoginEvent e) {
		return EventTask.async(() -> {
			if (resetting()) e.setResult(ResultedEvent.ComponentResult.denied(
					Component.text("서버 초기화가 진행 중입니다. 잠시 후 다시 접속해 주세요.", NamedTextColor.RED)));
		});
	}

	/** /server main and the like while closed. ajQueue's sends pass once open. */
	@Subscribe
	public EventTask refuseWhileClosed(ServerPreConnectEvent e) {
		return EventTask.async(() -> {
			RegisteredServer target = e.getResult().getServer().orElse(null);
			if (target == null) return;
			String name = target.getServerInfo().getName();
			if (!isPlayable(name) || openedAt() != null || hasAccess(e.getPlayer().getUniqueId(), name)) return;
			e.setResult(ServerPreConnectEvent.ServerResult.denied());
			e.getPlayer().sendMessage(Component.text("아직 서버 오픈 전입니다. 오픈되면 대기열 순서대로 입장합니다.", NamedTextColor.YELLOW));
		});
	}

	@Subscribe
	public void queueInLobby(ServerPostConnectEvent e) {
		Player player = e.getPlayer();
		if (e.getPreviousServer() != null || !toQueue.remove(player.getUniqueId())) return;
		// A moment after arriving, so the lobby has the player before ajQueue reports their place.
		Velocity.getInstance().getScheduler().buildTask(Velocity.getVelocityInstance(), () -> {
			if (!player.isActive()) return;
			console("ajqueue send " + player.getUsername() + " " + MAIN);
			player.sendMessage(Component.text(openedAt() == null
					? "서버 오픈 전입니다. 대기열에 등록되었고, 오픈되면 순서대로 입장합니다."
					: "대기열에 등록되었습니다. 순서가 되면 자동으로 입장합니다.", NamedTextColor.GREEN));
		}).delay(1, TimeUnit.SECONDS).schedule();
	}

	// ---- messages from paper ----

	@Override
	public void onMessage(String channel, String message) {
		switch (message) {
			case ServerState.MSG_OPEN -> {
				pauseQueue(false);
				Velocity.logger().info("[ServerGate] Open: the main queue moves.");
			}
			case ServerState.MSG_CLOSE -> pauseQueue(true);
			case ServerState.MSG_RESET -> {
				pauseQueue(true);
				for (Player p : Velocity.getInstance().getAllPlayers())
					p.disconnect(Component.text("서버 초기화가 진행 중입니다. 잠시 후 다시 접속해 주세요.", NamedTextColor.RED));
				Velocity.logger().warn("[ServerGate] Server reset: everyone was disconnected.");
			}
			default -> {}
		}
	}

	private static void pauseQueue(boolean paused) {
		console("ajqueue pause " + MAIN + (paused ? " on" : " off"));
	}

	private static void console(String command) {
		var proxy = Velocity.getInstance();
		proxy.getCommandManager().executeAsync(proxy.getConsoleCommandSource(), command).whenComplete((found, ex) -> {
			if (ex != null || !Boolean.TRUE.equals(found))
				Velocity.logger().warn("[ServerGate] Could not run \"{}\" (is ajQueue installed?)", command);
		});
	}
}
