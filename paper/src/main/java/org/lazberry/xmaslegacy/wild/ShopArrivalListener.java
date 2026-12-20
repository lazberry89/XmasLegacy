package org.lazberry.xmaslegacy.wild;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.util.Vector;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;

/**
 * Who left in a world that is gone since (the land regenerated, or kept closed) is put into the default world
 * at the same coordinates. On the wild server that is the void around the shop, so they go to the shop instead.
 */
@Listeners
@Components.Include(type = ServerType.WILD)
public class ShopArrivalListener implements Listener {
	private static final Vector DOWN = new Vector(0, -1, 0);

	@EventHandler
	public void catchFall(PlayerJoinEvent e) {
		Location at = e.getPlayer().getLocation();
		World shop = Bukkit.getWorlds().getFirst();
		if (!at.getWorld().equals(shop)) return;
		double depth = at.getY() - shop.getMinHeight();
		if (depth <= 0 || shop.rayTraceBlocks(at, DOWN, depth) == null) e.getPlayer().teleport(shop.getSpawnLocation());
	}
}
