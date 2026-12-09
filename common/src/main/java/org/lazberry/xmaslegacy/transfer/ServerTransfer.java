package org.lazberry.xmaslegacy.transfer;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.JedisService;
import redis.clients.jedis.JedisPubSub;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Moves a player to another server through the proxy.
 * Request: {@code requestId:playerUuid:server} on {@link #REQUEST_CHANNEL}.
 * Reply: {@code requestId:RESULT} on {@link #RESULT_CHANNEL}.
 */
public final class ServerTransfer {
	public static final String REQUEST_CHANNEL = "xmas:transfer";
	public static final String RESULT_CHANNEL = "xmas:transfer-result";
	private static final long TIMEOUT_SECONDS = 10;
	private static final String LOCATION_KEY = "transfer:location:";

	private static final Map<UUID, CompletableFuture<TransferResult>> pending = new ConcurrentHashMap<>();
	private static volatile CompletableFuture<Void> subscribed;

	private ServerTransfer() {}

	/** Completes with FAIL if the proxy does not answer within 10 seconds. Never completes exceptionally. */
	public static @NotNull CompletableFuture<TransferResult> transfer(@NotNull UUID player, @NotNull String server) {
		UUID requestId = UUID.randomUUID();
		var future = new CompletableFuture<TransferResult>()
				.completeOnTimeout(TransferResult.FAIL, TIMEOUT_SECONDS, TimeUnit.SECONDS);
		pending.put(requestId, future);
		future.whenComplete((r, e) -> pending.remove(requestId));

		// Publish only once the reply subscription is live, or a fast reply would be lost.
		CompletableFuture.completedFuture(null).thenCompose(v -> subscribe()).thenRun(() -> JedisService.publish(REQUEST_CHANNEL, requestId + ":" + player + ":" + server))
				.exceptionally(e -> {
					future.complete(TransferResult.FAIL);
					return null;
				});
		return future;
	}

	/**
	 * Like {@link #transfer(UUID, String)}, then the target server teleports the player to {@code location} on join.
	 * The spot is dropped if the move does not succeed, so a later join is not pulled there.
	 */
	public static @NotNull CompletableFuture<TransferResult> transfer(@NotNull UUID player, @NotNull String server,
	                                                                 @NotNull TransferLocation location) {
		try {
			// 30s covers the connect; a stale spot must not catch the player's next normal join.
			JedisService.setWithExpire(LOCATION_KEY + player, location.serialize(), 30L);
		} catch (Exception e) {
			return CompletableFuture.completedFuture(TransferResult.FAIL);
		}
		return transfer(player, server).thenApply(result -> {
			if (result != TransferResult.SUCCESS) {
				try {
					JedisService.removeKey(LOCATION_KEY + player);
				} catch (Exception ignored) {
					// expires in 30s anyway
				}
			}
			return result;
		});
	}

	/** Takes the spot a {@link #transfer(UUID, String, TransferLocation)} left for this player, once. */
	public static @Nullable TransferLocation takeArrivalLocation(@NotNull UUID player) {
		String key = LOCATION_KEY + player;
		String value = JedisService.getFromJedis(key);
		if (value != null) JedisService.removeKey(key);
		return TransferLocation.deserialize(value);
	}

	/** Subscribes on first use, so servers that never transfer (and the proxy) hold no extra Redis connection. */
	private static CompletableFuture<Void> subscribe() {
		var ready = subscribed;
		if (ready != null) return ready;
		synchronized (ServerTransfer.class) {
			if (subscribed != null) return subscribed;
			var onSubscribe = new CompletableFuture<Void>();
			JedisService.subscribe(new JedisPubSub() {
				@Override
				public void onSubscribe(String channel, int count) {
					onSubscribe.complete(null);
				}

				@Override
				public void onMessage(String channel, String message) {
					String[] parts = message.split(":", 2);
					if (parts.length < 2) return;
					try {
						var future = pending.get(UUID.fromString(parts[0]));
						if (future != null) future.complete(TransferResult.valueOf(parts[1]));
					} catch (IllegalArgumentException ignored) {
						// An exception escaping onMessage ends the subscription.
					}
				}
			}, RESULT_CHANNEL);
			return subscribed = onSubscribe;
		}
	}
}
