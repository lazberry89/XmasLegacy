package org.lazberry.xmaslegacy.api;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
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

	/** Pages of 100, the most the web gives at once. */
	static final int PREREG_PAGE = 100;
	/** 30,000 players: past this the list is surely broken, not long. */
	private static final int PREREG_MAX_PAGES = 300;
	private static final long PREREG_CACHE_MILLIS = 5 * 60_000L;

	private Set<UUID> preregCache;
	private long preregFetchedAt;
	private CompletableFuture<Set<UUID>> preregLoading;

	/**
	 * Every page of the list, not only the newest 100, so early registrants count too. The whole list is kept for
	 * 5 minutes: players who never registered would otherwise read every page on every join.
	 * False when the web cannot be asked; the reward flag stays unset, so the next join tries again.
	 */
	public CompletableFuture<Boolean> isPreregisteredPlayer(UUID uuid) {
		return preregisteredUuids().handle((set, ex) -> ex == null && set.contains(uuid));
	}

	private synchronized CompletableFuture<Set<UUID>> preregisteredUuids() {
		if (preregCache != null && System.currentTimeMillis() - preregFetchedAt < PREREG_CACHE_MILLIS)
			return CompletableFuture.completedFuture(preregCache);
		if (preregLoading != null) return preregLoading;
		var loading = readPages(0, ConcurrentHashMap.newKeySet());
		preregLoading = loading;
		loading.whenComplete((set, ex) -> {
			synchronized (this) {
				preregLoading = null;
				if (ex == null) {
					preregCache = set;
					preregFetchedAt = System.currentTimeMillis();
				}
			}
		});
		return loading;
	}

	private static CompletableFuture<Set<UUID>> readPages(int page, Set<UUID> found) {
		return WebApiClient.getPreregisteredPage(page * PREREG_PAGE, PREREG_PAGE).thenCompose(players -> {
			int before = found.size();
			players.forEach(p -> found.add(p.uuid()));
			// A page with nothing new means the web ignores offset: stop instead of asking 300 times.
			boolean nothingNew = found.size() == before;
			if (players.size() < PREREG_PAGE || nothingNew || page + 1 >= PREREG_MAX_PAGES) return CompletableFuture.completedFuture(found);
			return readPages(page + 1, found);
		});
	}
}
