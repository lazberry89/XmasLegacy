package org.lazberry.xmaslegacy.join;

import com.velocitypowered.api.event.EventTask;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.player.PlayerChooseInitialServerEvent;
import com.velocitypowered.api.event.player.ServerConnectedEvent;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import org.lazberry.xmaslegacy.JedisService;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.Velocity;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.open.ServerGate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Sends a joining player to the server they last played on, else to main.
 * Only when neither answers a ping does the proxy's own choice (the lobby, from velocity.toml) stand.
 * Players {@link ServerGate} holds back (server closed, the opening rush, main full) go to the lobby queue instead.
 */
@Listeners
public class InitialServerRouter {
	private static final String MAIN = ServerType.MAIN.getName();

	private static String key(UUID uuid) {
		return "user:" + uuid + ":last_server";
	}

	@Subscribe
	public void remember(ServerConnectedEvent e) {
		String name = e.getServer().getServerInfo().getName();
		// The lobby is only a fallback, so it is never the place to come back to.
		boolean playable = ServerType.getUserValidServers().stream().anyMatch(t -> t.getName().equalsIgnoreCase(name));
		if (!playable) return;
		try {
			JedisService.setToJedis(key(e.getPlayer().getUniqueId()), name);
		} catch (Exception ex) {
			Velocity.logger().warn("Could not save the last server of {}: {}", e.getPlayer().getUsername(), ex.getMessage());
		}
	}

	@Subscribe
	public EventTask route(PlayerChooseInitialServerEvent e) {
		return EventTask.async(() -> {
			List<String> candidates = new ArrayList<>(2);
			try {
				String last = JedisService.getFromJedis(key(e.getPlayer().getUniqueId()));
				if (last != null) candidates.add(last);
			} catch (Exception ex) {
				Velocity.logger().warn("Could not read the last server of {}: {}", e.getPlayer().getUsername(), ex.getMessage());
			}
			if (candidates.stream().noneMatch(MAIN::equalsIgnoreCase)) candidates.add(MAIN);

			boolean waiting = false;
			for (String name : candidates) {
				Optional<RegisteredServer> server = Velocity.getInstance().getServer(name);
				if (server.isEmpty() || !isUp(server.get())) continue;
				if (!ServerGate.mayEnterDirectly(e.getPlayer(), server.get())) {
					waiting = true; // closed, the opening rush, or main full: wait in the lobby queue
					continue;
				}
				e.setInitialServer(server.get());
				return;
			}
			if (!waiting) return;
			Velocity.getInstance().getServer(ServerGate.LOBBY).ifPresent(lobby -> {
				e.setInitialServer(lobby);
				ServerGate.queueOnArrival(e.getPlayer().getUniqueId());
			});
		});
	}

	private static boolean isUp(RegisteredServer server) {
		try {
			server.ping().get(2, TimeUnit.SECONDS);
			return true;
		} catch (Exception e) {
			return false;
		}
	}
}
