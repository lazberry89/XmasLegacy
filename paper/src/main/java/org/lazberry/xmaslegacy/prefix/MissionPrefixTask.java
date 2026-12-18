package org.lazberry.xmaslegacy.prefix;

import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Task;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.plugin.Tasks;
import org.lazberry.xmaslegacy.settings.Alert;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ProxyBukkit;

/** THOUSAND_RICH: the first player on the network to hold 10,000,000. Checked every 30 seconds until someone has it. */
@Slf4j
@Task
@Components.Exclude(type = ServerType.LOBBY)
public class MissionPrefixTask implements Tasks {
	static final long RICH_GOAL = 10_000_000L;

	private final UserManager um;
	private BukkitTask task;
	private volatile boolean taken, asking;

	@Inject
	public MissionPrefixTask(UserManager um) {
		this.um = um;
	}

	@Override
	public void startTask(@NotNull XmasLegacy plugin) {
		if (task != null) task.cancel();
		task = Bukkit.getScheduler().runTaskTimer(plugin, this::check, 20L * 30, 20L * 30);
	}

	private void check() {
		if (taken || asking) return;
		for (Player p : Bukkit.getOnlinePlayers()) {
			var user = um.getUser(p.getUniqueId());
			if (user == null || user.getDollars() < RICH_GOAL || MissionPrefixListener.isStaff(p)) continue;
			asking = true; // one claim at a time; the database lets only one player win anyway
			PrefixHandler.grant(p, MissionPrefix.THOUSAND_RICH).whenComplete((won, ex) -> {
				asking = false;
				if (ex != null) {
					log.error("Failed to grant THOUSAND_RICH to {}.", p.getName(), ex);
					return;
				}
				taken = true;
				if (won) ProxyBukkit.broadcast(ColorUtils.chat(Alert.XmasLegacy + " &6" + p.getName() + "&f님이 서버 최초로 1천만원을 모아 칭호 ")
						.append(MissionPrefix.THOUSAND_RICH.prefix()).append(ColorUtils.chat("&f를 차지했습니다!")));
			});
			return;
		}
	}

	@Override
	public void stopTask() {
		if (task != null) {
			task.cancel();
			task = null;
		}
	}
}
