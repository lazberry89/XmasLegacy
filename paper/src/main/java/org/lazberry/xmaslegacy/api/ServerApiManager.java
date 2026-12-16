package org.lazberry.xmaslegacy.api;

import org.bukkit.Bukkit;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.api.wep.WebApiClient;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.party.PartyManager;
import org.lazberry.xmaslegacy.utils.ProxyBukkit;
import org.lazberry.xmaslegacy.utils.ServerUtils;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Components.Exclude(type = ServerType.LOBBY)
public class ServerApiManager {
	private final XmasLegacy plugin;
	private final WebApiClient apiClient;

	@Inject
	public ServerApiManager(WebApiClient apiClient, PartyManager partyManager, XmasLegacy plugin) {
		this.apiClient = apiClient;
		this.plugin = plugin;
		// Party changes go to the web voice so it connects only party members.
		partyManager.setOnPartyChange((uuid, partyId) ->
				apiClient.updatePlayerParty(uuid, Bukkit.getOfflinePlayer(uuid).getName(), partyId));
	}

	public void updateServerUserCount() {
		int count = ProxyBukkit.getOnlineCount(ServerType.MAIN, ServerType.WILD);
		apiClient.updateOnlinePlayerCount(count, Bukkit.getMaxPlayers());
	}

	public void updateUserPositions() {
		ServerType type = ServerUtils.getServerType(plugin);
		apiClient.updatePlayerLocation(type.name(), Bukkit.getOnlinePlayers());
	}

	public CompletableFuture<Boolean> isServerOpened() {
		return apiClient.getServerInfo().handle((info, ex) -> {
			// getServerInfo gives null, not an exception, when the request fails.
			if (ex != null || info == null) return false;
			return info.addressRevealed();
		});
	}

	public CompletableFuture<Boolean> isPreregisteredPlayer(UUID uuid) {
		return WebApiClient.getPreregisteredPlayers(100).handle((list, ex) -> {
			if (ex != null) return false;
			return list.stream().anyMatch(preg ->
					preg.uuid().equals(uuid));
		});
	}
}
