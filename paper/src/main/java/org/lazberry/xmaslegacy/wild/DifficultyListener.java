package org.lazberry.xmaslegacy.wild;

import io.papermc.paper.event.world.WorldDifficultyChangeEvent;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;

/**
 * Makes /difficulty count for the whole wild server and last. By itself it only reaches the world it is run in
 * (from the console the shop), and Multiverse puts its own stored difficulty back on every start.
 */
@Listeners
@Components.Include(type = ServerType.WILD)
public class DifficultyListener implements Listener {
	private static final String BUILD_WORLD = "plain"; // always peaceful

	private final XmasLegacy plugin;

	@Inject
	public DifficultyListener(XmasLegacy plugin) {
		this.plugin = plugin;
	}

	@EventHandler
	public void everywhere(WorldDifficultyChangeEvent e) {
		if (e.getCommandSource() == null || e.getWorld().getName().equals(BUILD_WORLD)) return; // by a plugin: Multiverse on start, or the lines below
		Difficulty to = e.getDifficulty();
		Bukkit.getScheduler().runTask(plugin, () -> {
			for (World world : Bukkit.getWorlds()) {
				if (world.getName().equals(BUILD_WORLD)) continue;
				world.setDifficulty(to);
				Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "mv modify " + world.getName() + " set difficulty " + to.name().toLowerCase());
			}
		});
	}
}
