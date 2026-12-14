package org.lazberry.xmaslegacy.api;

import org.bukkit.Bukkit;
import org.lazberry.xmaslegacy.api.wep.WebApiClient;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.utils.ProxyBukkit;

@Components.Exclude(type = ServerType.LOBBY)
public class ServerApiManager {
	private final WebApiClient apiClient;

	@Inject
	public ServerApiManager(WebApiClient apiClient) {
		this.apiClient = apiClient;
	}

	public void updateServerUserCount() {
		int count = ProxyBukkit.getOnlineCount(ServerType.MAIN, ServerType.WILD);
		apiClient.updateOnlinePlayerCount(count, Bukkit.getMaxPlayers());
	}
}
