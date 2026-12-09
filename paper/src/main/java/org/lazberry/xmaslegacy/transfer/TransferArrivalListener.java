package org.lazberry.xmaslegacy.transfer;

import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;

/** Puts a player who arrived through {@link ServerTransfer#transfer(java.util.UUID, String, TransferLocation)} on the spot they were sent to. */
@Slf4j
@Listeners
@Components.Include(type = ServerType.GLOBAL)
public class TransferArrivalListener implements Listener {
	private final XmasLegacy plugin;

	@Inject
	public TransferArrivalListener(XmasLegacy plugin) {
		this.plugin = plugin;
	}

	@EventHandler
	public void onPlayerJoin(PlayerJoinEvent event) {
		Player player = event.getPlayer();
		Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
			TransferLocation to;
			try {
				to = ServerTransfer.takeArrivalLocation(player.getUniqueId());
			} catch (Exception e) {
				log.error("Failed to read the arrival location of {}", player.getName(), e);
				return;
			}
			if (to == null) return;
			Bukkit.getScheduler().runTaskLater(plugin, () -> {
				World world = Bukkit.getWorld(to.world());
				if (world == null) {
					log.warn("Arrival world {} of {} does not exist on this server", to.world(), player.getName());
					return;
				}
				if (player.isOnline()) player.teleportAsync(new Location(world, to.x(), to.y(), to.z(), to.yaw(), to.pitch()));
			}, 5L);
		});
	}
}
