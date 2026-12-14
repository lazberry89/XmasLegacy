package org.lazberry.xmaslegacy.join;

import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.plugin.Initializer.ServerInitializer;
import org.lazberry.xmaslegacy.eula.EulaDialog;
import org.lazberry.xmaslegacy.location.DestinationType;
import org.lazberry.xmaslegacy.location.MainSpawnManager;
import org.lazberry.xmaslegacy.location.SpawnRepository;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.user.User;
import org.lazberry.xmaslegacy.user.database.UserSaveManager;
import org.lazberry.xmaslegacy.utils.ServerTransfer;
import org.lazberry.xmaslegacy.utils.ServerUtils;
import org.lazberry.xmaslegacy.utils.UserHandler;

/**
 * As not implementing Listeners annotation, this Listener should be
 * registered by all initializer that handles player join.
 * @see Listener
 * @see UserSaveManager
 * @see ServerInitializer
 * @see ServerTransfer
 */
@Slf4j
@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public final class ServerJoinListener implements Listener {
	private final @NotNull UserSaveManager us;
	private final @NotNull XmasLegacy plugin;
	private final @NotNull SpawnRepository spawnRepo;

	@Inject
	public ServerJoinListener(@NotNull UserSaveManager us, @NotNull XmasLegacy plugin, @NotNull SpawnRepository spawnRepo) {
		this.us = us;
		this.plugin = plugin;
		this.spawnRepo = spawnRepo;
	}

	@EventHandler(priority = EventPriority.HIGHEST)
	public void JoinProcess(PlayerJoinEvent e) {
		Player p = e.getPlayer();
		e.joinMessage(null);

		UserHandler.loadUser(p, true, user -> askEula(p, user));
		switch (ServerUtils.getServerType(this.plugin)) {
			case MAIN -> {
				MainSpawnManager val = spawnRepo.get(DestinationType.MAIN);
				val.joinEffect(p);
			}
			case WILD -> {}
		}
	}

	/** After the 3s arrival effect of {@link MainSpawnManager#joinEffect}. Called off the main thread. */
	private void askEula(@NotNull Player p, @NotNull User user) {
		if (user.isEula() || ServerUtils.getServerType(plugin) != ServerType.MAIN) return;
		Bukkit.getScheduler().runTaskLater(plugin, () -> {
			if (p.isOnline() && !user.isEula()) EulaDialog.open(p, user);
		}, 60L);
	}

	@EventHandler(priority = EventPriority.HIGHEST)
	public void LeaveMsg(PlayerQuitEvent e) {
		Player p = e.getPlayer();

		e.quitMessage(null);
		us.onQuitAsync(p.getUniqueId()).whenComplete((u, ex) -> {
			if (ex == null) log.info("User data saved for player: {}", p.getName());
			else log.error("Failed to save user data for player: {}", p.getName());
		});
	}
}