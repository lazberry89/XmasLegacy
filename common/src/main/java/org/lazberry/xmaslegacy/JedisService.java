package org.lazberry.xmaslegacy;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.framework.InitiatePriority;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.ConfigValue;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Priority;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import redis.clients.jedis.ConnectionPoolConfig;
import redis.clients.jedis.DefaultJedisClientConfig;
import redis.clients.jedis.JedisPubSub;
import redis.clients.jedis.RedisClient;
import redis.clients.jedis.params.SetParams;
import redis.clients.jedis.resps.Tuple;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Components.Include(type = ServerType.GLOBAL)
public class JedisService implements Initiator {
	private static final Logger log = LoggerFactory.getLogger(JedisService.class);
	private static RedisClient redisClient = null;
	/** Each subscriber and its channels, for {@link #subscriberChannels()}. */
	private static final Map<JedisPubSub, String> activeSubscribers = new ConcurrentHashMap<>();
	/** Redis AUTH password from config.yml (redis.password); empty means Redis has no requirepass. */
	private static volatile String password = "";

	public JedisService() {}

	@Inject
	public JedisService(@ConfigValue(path = "redis.password") String redisPassword) {
		password = redisPassword == null ? "" : redisPassword;
	}

	@Override
	@Priority(InitiatePriority.FAST)
	public void init() {
		initiateJedis();
	}

	@Override
	@Priority(InitiatePriority.DELAYED)
	public void close() {
		closeJedis();
	}

	public static void setUserServer(@NotNull UUID uuid, @NotNull String serverName) {
		setToJedis("user:" + uuid + ":server", serverName);
	}

	public static @Nullable String getUserServer(@NotNull UUID uuid) {
		return getFromJedis("user:" + uuid + ":server");
	}

	public static void removeUserServer(@NotNull UUID uuid) {
		if (redisClient == null) throw new IllegalStateException("Redis client is not connected! Check host or port.");
		redisClient.del("user:" + uuid + ":server");
	}

	public static void setToJedis(String key, String value) {
		if (redisClient == null) throw new IllegalStateException("Redis client is not connected! Check host or port.");
		redisClient.set(key, value);
	}

	public static String getFromJedis(String key) {
		if (redisClient == null) throw new IllegalStateException("Redis client is not connected! Check host or port.");
		return redisClient.get(key);
	}

	public static void removeKey(String key) {
		if (redisClient == null) throw new IllegalStateException("Redis client is not connected! Check host or port.");
		redisClient.del(key);
	}

	public static void setWithExpire(String key, String value, long seconds) {
		if (redisClient == null) throw new IllegalStateException("Redis client is not connected! Check host or port.");
		redisClient.set(key, value, SetParams.setParams().ex(seconds));
	}

	public static void publish(String channel, String message) {
		if (redisClient == null) throw new IllegalStateException("Redis client is not connected! Check host or port.");
		redisClient.publish(channel, message);
	}

	public static long ttl(String key) {
		if (redisClient == null) throw new IllegalStateException("Redis client is not connected!");
		return redisClient.ttl(key);
	}

	public static Set<String> smembers(String key) {
		if (redisClient == null) throw new IllegalStateException("Redis client is not connected! Check host or port.");
		return redisClient.smembers(key);
	}

	public static List<String> lrange(String key, long from, long to) {
		if (redisClient == null) throw new IllegalStateException("Redis client is not connected! Check host or port.");
		return redisClient.lrange(key, from, to);
	}

	public static List<String> lrange(String key) {
		return lrange(key, 0, -1);
	}

	public static void sadd(String key, String... members) {
		if (redisClient == null) throw new IllegalStateException("Redis client is not connected! Check host or port.");
		redisClient.sadd(key, members);
	}

	/** @return true if the key was missing and is now set */
	public static boolean setIfAbsent(String key, String value) {
		if (redisClient == null) throw new IllegalStateException("Redis client is not connected! Check host or port.");
		return "OK".equals(redisClient.set(key, value, SetParams.setParams().nx()));
	}

	public static long scard(String key) {
		if (redisClient == null) throw new IllegalStateException("Redis client is not connected! Check host or port.");
		return redisClient.scard(key);
	}

	/** Replaces the whole set; readers may see it empty for an instant in between. */
	public static void replaceSet(String key, Collection<String> members) {
		if (redisClient == null) throw new IllegalStateException("Redis client is not connected! Check host or port.");
		redisClient.del(key);
		if (!members.isEmpty()) redisClient.sadd(key, members.toArray(String[]::new));
	}

	public static void srem(String key, String... members) {
		if (redisClient == null) throw new IllegalStateException("Redis client is not connected! Check host or port.");
		redisClient.srem(key, members);
	}

	public static boolean sismember(String key, String member) {
		if (redisClient == null) throw new IllegalStateException("Redis client is not connected! Check host or port.");
		return redisClient.sismember(key, member);
	}

	public static void hset(String key, String field, String value) {
		if (redisClient == null) throw new IllegalStateException("Redis client is not connected! Check host or port.");
		redisClient.hset(key, field, value);
	}

	public static @Nullable String hget(String key, String field) {
		if (redisClient == null) throw new IllegalStateException("Redis client is not connected! Check host or port.");
		return redisClient.hget(key, field);
	}

	public static void hdel(String key, String... fields) {
		if (redisClient == null) throw new IllegalStateException("Redis client is not connected! Check host or port.");
		redisClient.hdel(key, fields);
	}

	public static void zadd(String key, String member, double score) {
		if (redisClient == null) throw new IllegalStateException("Redis client is not connected! Check host or port.");
		redisClient.zadd(key, score, member);
	}

	public static List<Tuple> zrevrangeWithScores(String key, long start, long stop) {
		if (redisClient == null) throw new IllegalStateException("Redis client is not connected! Check host or port.");
		return redisClient.zrevrangeWithScores(key, start, stop);
	}

	public static @Nullable Long zrevrank(String key, String member) {
		if (redisClient == null) throw new IllegalStateException("Redis client is not connected! Check host or port.");
		return redisClient.zrevrank(key, member);
	}

	public static @Nullable Double zscore(String key, String member) {
		if (redisClient == null) throw new IllegalStateException("Redis client is not connected! Check host or port.");
		return redisClient.zscore(key, member);
	}

	public static void addOnlineUser(UUID uuid) {
		if (redisClient == null) throw new IllegalStateException("Redis client is not connected! Check host or port.");
		sadd("network:online_users", uuid.toString());
	}

	public static void removeOnlineUser(UUID uuid) {
		if (redisClient == null) throw new IllegalStateException("Redis client is not connected! Check host or port.");
		srem("network:online_users", uuid.toString());
	}

	public static Set<UUID> getAllProxyUsers() {
		if (redisClient == null) throw new IllegalStateException("Redis client is not connected! Check host or port.");
		return smembers("network:online_users").stream()
				.map(s -> {
					try {
						return UUID.fromString(s);
					} catch (IllegalArgumentException e) {
						log.warn("Invalid UUID format in Redis online_users: {}", s);
						return null;
					}
				})
				.filter(Objects::nonNull)
				.collect(Collectors.toSet());
	}

	public static void subscribe(JedisPubSub jedisPubSub, String... channels) {
		if (redisClient == null) throw new IllegalStateException("Redis client is not connected! Check host or port.");
		activeSubscribers.put(jedisPubSub, String.join(", ", channels));

		Thread.ofVirtual()
				.name("Redis-Subscriber-" + String.join("-", channels))
				.start(() -> {
					// A dropped connection or a throwing onMessage ends subscribe(); without this loop chat, donations
					// and TPA would stay dead until the server restarts.
					while (activeSubscribers.containsKey(jedisPubSub) && redisClient != null) {
						try {
							redisClient.subscribe(jedisPubSub, channels);
							break; // unsubscribed on purpose
						} catch (Exception e) {
							if (!activeSubscribers.containsKey(jedisPubSub) || redisClient == null) break;
							log.error("Redis subscription to {} stopped; reconnecting in 3s.", String.join(", ", channels), e);
							try {
								Thread.sleep(3000);
							} catch (InterruptedException ie) {
								break;
							}
						}
					}
					activeSubscribers.remove(jedisPubSub);
				});

		log.info("Started Redis subscriber virtual thread for channels: {}", String.join(", ", channels));
	}

	public static void unsubscribe(JedisPubSub jedisPubSub) {
		if (jedisPubSub == null) return;
		activeSubscribers.remove(jedisPubSub); // first, so the reconnect loop ends
		try {
			if (jedisPubSub.isSubscribed()) {
				jedisPubSub.unsubscribe();
			}
		} catch (Exception e) {
			log.warn("Failed to unsubscribe pubsub: {}", e.getMessage());
		}
	}

	public static void initiateJedis() {
		try {
			if (redisClient != null) {
				closeJedis();
			}

			var builder = RedisClient.builder().hostAndPort("localhost", 6379).poolConfig(poolConfig());
			if (!password.isEmpty()) builder.clientConfig(DefaultJedisClientConfig.builder().password(password).build());
			redisClient = builder.build();

			log.info("Redis (RedisClient) initialized successfully.");
		} catch (Exception e) {
			log.error("Failed to initialize Redis: {}", e.getMessage());
		}
	}

	/**
	 * Every subscriber keeps one pooled connection for good (main has 8), and the default pool holds only 8:
	 * with all of them taken, a call from the server thread waited forever and froze the server.
	 */
	static @NotNull ConnectionPoolConfig poolConfig() {
		var config = new ConnectionPoolConfig();
		config.setMaxTotal(MAX_CONNECTIONS);
		config.setMaxIdle(MAX_CONNECTIONS);
		config.setMaxWait(Duration.ofSeconds(2)); // fail the call instead of freezing the server thread
		return config;
	}

	/** Subscribers (8 on main today) plus room for commands from the server thread and async tasks. */
	static final int MAX_CONNECTIONS = 32;

	/** Connections in use, idle, callers waiting for one, and the pool size; null while not connected. */
	public record PoolUsage(int active, int idle, int waiting, int max) {
		/** Waiting callers block their thread (the server thread too) for up to 2 s. */
		public boolean tight() {
			return waiting > 0 || active >= max - 2;
		}
	}

	public static @Nullable PoolUsage poolUsage() {
		var client = redisClient;
		if (client == null) return null;
		var pool = client.getPool();
		return new PoolUsage(pool.getNumActive(), pool.getNumIdle(), pool.getNumWaiters(), pool.getMaxTotal());
	}

	/** Each subscriber holds one connection for good. */
	public static @NotNull List<String> subscriberChannels() {
		return activeSubscribers.values().stream().sorted().toList();
	}

	public static void closeJedis() {
		log.info("Closing Redis service and active subscribers (count: {})...", activeSubscribers.size());
		for (JedisPubSub sub : Set.copyOf(activeSubscribers.keySet())) {
			activeSubscribers.remove(sub);
			try {
				if (sub.isSubscribed()) {
					sub.unsubscribe();
				}
			} catch (Exception e) {
				log.warn("Failed to unsubscribe pubsub during shutdown: {}", e.getMessage());
			}
		}
		activeSubscribers.clear();

		if (redisClient != null) {
			try {
				redisClient.close();
			} catch (Exception e) {
				log.warn("Failed to close Redis client: {}", e.getMessage());
			} finally {
				redisClient = null;
			}
		}
	}
}
