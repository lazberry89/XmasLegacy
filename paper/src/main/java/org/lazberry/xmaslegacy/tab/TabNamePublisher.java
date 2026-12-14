package org.lazberry.xmaslegacy.tab;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;
import org.lazberry.xmaslegacy.Constants;
import org.lazberry.xmaslegacy.JedisService;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.prefix.ServerPrefix;
import org.lazberry.xmaslegacy.user.User;
import org.lazberry.xmaslegacy.user.UserManager;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tells the proxy each player's tab list name: the equipped prefix, then the alias (else the Minecraft name).
 * Polled once a second rather than hooked into every place a prefix or alias changes; only changes are sent.
 * The proxy (TabListManager) draws the network-wide tab list from these.
 */
@Components.Include(type = ServerType.GLOBAL)
public class TabNamePublisher implements Initiator, Listener {
	private final UserManager um;
	private final Map<UUID, String> sent = new ConcurrentHashMap<>();
	private BukkitTask task;

	@Inject
	public TabNamePublisher(UserManager um) {
		this.um = um;
	}

	@Override
	public void init() {
		Bukkit.getPluginManager().registerEvents(this, XmasLegacy.getInstance());
		task = Bukkit.getScheduler().runTaskTimer(XmasLegacy.getInstance(), this::publishChanges, 20L, 20L);
	}

	@Override
	public void close() {
		if (task != null) task.cancel();
		HandlerList.unregisterAll(this);
	}

	@EventHandler
	public void onQuit(PlayerQuitEvent e) {
		sent.remove(e.getPlayer().getUniqueId()); // the next server publishes again on arrival
	}

	private void publishChanges() {
		for (Player p : Bukkit.getOnlinePlayers()) {
			User user = um.getUser(p.getUniqueId());
			if (user == null) continue; // not loaded: the proxy keeps the last name it got
			String json = GsonComponentSerializer.gson().serialize(tabName(user));
			if (json.equals(sent.put(p.getUniqueId(), json))) continue;
			String message = p.getUniqueId() + " " + json;
			Bukkit.getScheduler().runTaskAsynchronously(XmasLegacy.getInstance(), () -> {
				try {
					JedisService.publish(Constants.TAB_NAME_CHANNEL, message);
				} catch (Exception e) {
					sent.remove(p.getUniqueId()); // retry next second
				}
			});
		}
	}

	static Component tabName(User user) {
		ServerPrefix prefix = user.getEquipPrefix();
		Component name = Component.text(user.getDisplayName());
		// siblings, not prefix.append(name): a child inherits the prefix's color
		return prefix == null ? name : Component.textOfChildren(prefix.prefix().appendSpace(), name);
	}
}
