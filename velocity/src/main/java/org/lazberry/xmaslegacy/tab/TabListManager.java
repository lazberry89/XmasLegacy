package org.lazberry.xmaslegacy.tab;

import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.player.ServerPostConnectEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.player.TabList;
import com.velocitypowered.api.proxy.player.TabListEntry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import org.lazberry.xmaslegacy.Constants;
import org.lazberry.xmaslegacy.JedisService;
import org.lazberry.xmaslegacy.Velocity;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import redis.clients.jedis.JedisPubSub;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * One tab list for the whole network: every player sees everyone on the proxy, named "prefix alias"
 * as the backends publish it (TabNamePublisher), or by Minecraft name until one arrives.
 * A backend lists only its own players and Velocity clears the list on a server switch, so after each
 * connect the list is filled in again; the delay lets the new backend send its own entries first.
 */
@Components
public class TabListManager extends JedisPubSub implements Initiator {
	private static final Duration REFILL_DELAY = Duration.ofSeconds(1);

	private final Map<UUID, Component> names = new ConcurrentHashMap<>();

	@Inject
	public TabListManager() {}

	@Override
	public void init() {
		Velocity.getInstance().getEventManager().register(Velocity.getVelocityInstance(), this);
		JedisService.subscribe(this, Constants.TAB_NAME_CHANNEL);
	}

	@Override
	public void close() {
		JedisService.unsubscribe(this);
		Velocity.getInstance().getEventManager().unregisterListener(Velocity.getVelocityInstance(), this);
	}

	@Override
	public void onMessage(String channel, String message) {
		int space = message.indexOf(' ');
		if (space < 0) return;
		UUID uuid;
		Component name;
		try {
			uuid = UUID.fromString(message.substring(0, space));
			name = GsonComponentSerializer.gson().deserialize(message.substring(space + 1));
		} catch (Exception e) {
			// An exception escaping onMessage ends the subscription.
			Velocity.logger().warn("Ignored invalid tab name: {}", message);
			return;
		}
		if (Velocity.getInstance().getPlayer(uuid).isEmpty()) return; // left already
		names.put(uuid, name);
		for (Player viewer : Velocity.getInstance().getAllPlayers()) {
			viewer.getTabList().getEntry(uuid).ifPresent(entry -> entry.setDisplayName(name));
		}
	}

	@Subscribe
	public void onConnect(ServerPostConnectEvent e) {
		Player joined = e.getPlayer();
		Velocity.getInstance().getScheduler().buildTask(Velocity.getVelocityInstance(), () -> {
			if (!joined.isActive()) return;
			for (Player other : Velocity.getInstance().getAllPlayers()) {
				show(joined, other);
				if (other != joined) show(other, joined);
			}
		}).delay(REFILL_DELAY).schedule();
	}

	@Subscribe
	public void onDisconnect(DisconnectEvent e) {
		UUID uuid = e.getPlayer().getUniqueId();
		names.remove(uuid);
		for (Player viewer : Velocity.getInstance().getAllPlayers()) viewer.getTabList().removeEntry(uuid);
	}

	/** Adds {@code target} to {@code viewer}'s list, or renames the entry the backend already sent. */
	private void show(Player viewer, Player target) {
		if (!target.isActive()) return;
		Component name = names.getOrDefault(target.getUniqueId(), Component.text(target.getUsername()));
		TabList list = viewer.getTabList();
		var existing = list.getEntry(target.getUniqueId());
		if (existing.isPresent()) {
			existing.get().setDisplayName(name);
			return;
		}
		list.addEntry(TabListEntry.builder()
				.tabList(list)
				.profile(target.getGameProfile())
				.displayName(name)
				.latency((int) target.getPing())
				.gameMode(0)
				.listed(true)
				.build());
	}
}
