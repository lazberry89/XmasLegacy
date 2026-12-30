package org.lazberry.xmaslegacy.role.general;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.join.PlayerDataReadyEvent;
import org.lazberry.xmaslegacy.user.UserManager;

@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class RoleToolListener implements Listener {
	private final XmasLegacy plugin;
	private final UserManager um;
	private final RoleTool tools;

	@Inject
	public RoleToolListener(XmasLegacy plugin, UserManager um, RoleTool tools) {
		this.plugin = plugin;
		this.um = um;
		this.tools = tools;
	}

	/** Five seconds later: the inventory is ready now, but the user and their job may still be loading. */
	@EventHandler
	public void onReady(PlayerDataReadyEvent e) {
		Player p = e.getPlayer();
		Bukkit.getScheduler().runTaskLater(plugin, () -> {
			var user = um.getUser(p.getUniqueId());
			if (user != null && p.isOnline() && !p.isDead()) tools.giveIfMissing(p, user.getRole());
		}, 100);
	}
}
