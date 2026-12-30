package org.lazberry.xmaslegacy.rank.database;

import org.lazberry.xmaslegacy.rank.RankType;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface RankRepository {
	CompletableFuture<Map<UUID, Double>> loadRankData(RankType rankType);

	/** What each user is shown as: the alias, else the Minecraft name (same rule as User#getDisplayName). */
	CompletableFuture<Map<UUID, String>> loadDisplayNames();
}
