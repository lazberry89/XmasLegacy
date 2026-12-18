package org.lazberry.xmaslegacy.join.preregistration;

import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.join.PlayerDataReadyEvent;

@Listeners
@Components.Include(type = ServerType.MAIN)
public class RewardListener implements Listener {
	private final PreregistrationManager registrationManager;
	private final XmasLegacy plugin;

	@Inject
	public RewardListener(PreregistrationManager registrationManager, XmasLegacy plugin) {
		this.registrationManager = registrationManager;
		this.plugin = plugin;
	}

	@EventHandler
	public void onUserLoadFinished(PlayerDataReadyEvent e) {
		var player = e.getPlayer();
		registrationManager.isPreregistrationRewardPended(player.getUniqueId()).whenComplete((value, ex) -> {
			if (ex != null) return;
			// The answer comes on an HTTP thread; inventory and sounds need the main thread.
			if (value) Bukkit.getScheduler().runTask(plugin, () ->
					registrationManager.grantPreregistrationReward(player));
		});
	}
}
