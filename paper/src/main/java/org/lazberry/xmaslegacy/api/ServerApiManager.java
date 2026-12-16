package org.lazberry.xmaslegacy.api;

import org.bukkit.Bukkit;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.api.wep.WebApiClient;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.party.PartyManager;
import org.lazberry.xmaslegacy.plugin.Initializer.ServerInitializer;
import org.lazberry.xmaslegacy.utils.ProxyBukkit;
import org.lazberry.xmaslegacy.utils.ServerUtils;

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
}
