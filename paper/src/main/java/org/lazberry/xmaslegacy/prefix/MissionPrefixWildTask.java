package org.lazberry.xmaslegacy.prefix;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Task;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.plugin.Tasks;
import org.lazberry.xmaslegacy.quest.Quests;
import org.lazberry.xmaslegacy.wild.frozen.FrozenMist;
import org.lazberry.xmaslegacy.wild.frozen.FrozenBoss;
import org.lazberry.xmaslegacy.wild.frozen.FrozenStormTask;

import java.util.Arrays;

/** The frozen mist's part of the mission titles: seconds spent in it and Frozen killed for good. */
@Task
@Components.Include(type = {ServerType.MAIN, ServerType.WILD})
public class MissionPrefixWildTask implements Tasks, Listener {
	private static final int SECONDS = 5;

	private final FrozenStormTask storm;
	private final FrozenBoss frozen;
	private BukkitTask task;

	@Inject
	public MissionPrefixWildTask(FrozenStormTask storm, FrozenBoss frozen) {
		this.storm = storm;
		this.frozen = frozen;
	}

	@Override
	public void startTask(@NotNull XmasLegacy plugin) {
		if (task != null) return;
		task = Bukkit.getScheduler().runTaskTimer(plugin, () -> Bukkit.getOnlinePlayers().forEach(this::check), 20L * SECONDS, 20L * SECONDS);
	}

	@Override
	public void stopTask() {
		if (task == null) return;
		task.cancel();
		task = null;
	}

	private void check(Player p) {
		if (p.isDead() || p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR || !FrozenMist.isAt(p.getLocation())) return;
		Quests.progress(p, "mist_time", "", SECONDS);
		if (storm.hits(p)) Quests.progress(p, "storm_time", "", SECONDS);
		if (Arrays.stream(p.getInventory().getArmorContents()).allMatch(i -> i == null || i.isEmpty()))
			Quests.progress(p, "mist_bare", "", SECONDS);
	}

	/** Cancelled: it only shed its skin and goes on as ice. */
	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void kill(EntityDeathEvent e) {
		for (Player p : frozen.slayers(e.getEntity())) Quests.progress(p, "frozen", "", 1); // everyone who fought him, not only the last blow
	}
}
