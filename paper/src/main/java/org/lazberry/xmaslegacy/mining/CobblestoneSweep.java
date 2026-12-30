package org.lazberry.xmaslegacy.mining;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Item;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Task;
import org.lazberry.xmaslegacy.plugin.Tasks;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.mining.logics.MineManager;

/** The cobblestone nobody picks up in the mine. Vanilla never clears it: every new drop that merges into a pile makes the pile young again. */
@Task
@Components.Include(type = ServerType.MAIN)
public class CobblestoneSweep implements Tasks {
	private static final long EVERY = 20 * 60 * 2;

	private final MineManager mm;
	private @Nullable BukkitTask task;

	@Inject
	public CobblestoneSweep(MineManager mm) {
		this.mm = mm;
	}

	@Override
	public void startTask(@NotNull XmasLegacy plugin) {
		if (task == null) task = Bukkit.getScheduler().runTaskTimer(plugin, this::sweep, EVERY, EVERY);
	}

	@Override
	public void stopTask() {
		if (task == null) return;
		task.cancel();
		task = null;
	}

	void sweep() {
		var world = mm.getWorld();
		if (world == null) return;
		for (Item item : world.getEntitiesByClass(Item.class))
			if (item.getItemStack().getType() == Material.COBBLESTONE && mm.isInsideMine(item.getLocation())) item.remove();
	}
}
