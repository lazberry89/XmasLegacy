package org.lazberry.xmaslegacy.eula;

import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.user.UserManager;

/**
 * Holds players who have not agreed yet. The window alone is not enough: another screen can replace it and
 * a modified client can ignore it. Any click or command brings it back.
 */
@Listeners
@Components.Include(type = ServerType.MAIN)
public class EulaListener implements Listener {
	private final XmasLegacy plugin;
	private final UserManager um;

	@Inject
	public EulaListener(@NotNull XmasLegacy plugin, @NotNull UserManager um) {
		this.plugin = plugin;
		this.um = um;
	}

	@EventHandler(priority = EventPriority.LOWEST)
	public void onMove(PlayerMoveEvent e) {
		var from = e.getFrom();
		var to = e.getTo();
		// Falling stays possible, or the player would hang in the air.
		if (from.getBlockX() == to.getBlockX() && from.getBlockZ() == to.getBlockZ()) return;
		if (isPending(e.getPlayer())) e.setCancelled(true);
	}

	@EventHandler(priority = EventPriority.LOWEST)
	public void onInteract(PlayerInteractEvent e) {
		hold(e.getPlayer(), e);
	}

	@EventHandler(priority = EventPriority.LOWEST)
	public void onInteractEntity(PlayerInteractEntityEvent e) {
		hold(e.getPlayer(), e);
	}

	@EventHandler(priority = EventPriority.LOWEST)
	public void onAttack(PrePlayerAttackEntityEvent e) {
		hold(e.getPlayer(), e);
	}

	@EventHandler(priority = EventPriority.LOWEST)
	public void onCommand(PlayerCommandPreprocessEvent e) {
		hold(e.getPlayer(), e);
	}

	private boolean isPending(Player p) {
		var user = um.getUser(p.getUniqueId());
		return user != null && !user.isEula();
	}

	private void hold(Player p, Cancellable e) {
		if (!isPending(p)) return;
		e.setCancelled(true);
		// Next tick, so a menu another listener opens for the same click does not cover the window.
		Bukkit.getScheduler().runTask(plugin, () -> {
			var user = um.getUser(p.getUniqueId());
			if (p.isOnline() && user != null && !user.isEula()) EulaDialog.open(p, user);
		});
	}
}
