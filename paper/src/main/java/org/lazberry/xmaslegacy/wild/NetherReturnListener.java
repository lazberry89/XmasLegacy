package org.lazberry.xmaslegacy.wild;

import io.papermc.paper.event.entity.EntityPortalReadyEvent;
import org.bukkit.Bukkit;
import org.bukkit.PortalType;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;

/** Portals out of the nether lead to the default world, which here is the void shop: they must lead to the land. */
@Listeners
@Components.Include(type = ServerType.WILD)
public class NetherReturnListener implements Listener {
	@EventHandler
	public void leave(EntityPortalReadyEvent e) {
		if (e.getPortalType() != PortalType.NETHER || e.getEntity().getWorld().getEnvironment() != World.Environment.NETHER) return;
		World land = Bukkit.getWorld(WildWorlds.WILDERNESS);
		if (land != null) e.setTargetWorld(land);
	}
}
