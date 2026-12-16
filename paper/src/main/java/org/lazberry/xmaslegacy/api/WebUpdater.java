package org.lazberry.xmaslegacy.api;

import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Task;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.plugin.Tasks;

@Task
@Components.Exclude(type = ServerType.LOBBY)
public class WebUpdater implements Tasks {
	private final ServerApiManager apiManager;
	private BukkitTask task;

	@Inject
	public WebUpdater(ServerApiManager apiManager) {
		this.apiManager = apiManager;
	}

	@Override
	public void startTask(@NotNull XmasLegacy plugin) {
		if (task != null) task.cancel();
		task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
			apiManager.updateServerUserCount();
			apiManager.updateUserPositions();
		}, 0L, 5 * 20L);
	}

	@Override
	public void stopTask() {
		if (task != null) {
			task.cancel();
			task = null;
		}
	}
}
