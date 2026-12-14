package org.lazberry.xmaslegacy.user;

import org.jetbrains.annotations.Blocking;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.JedisService;

import java.util.Locale;
import java.util.UUID;

/** Bans for the whole network, kept in Redis and enforced by the proxy. Every method blocks and throws if Redis is down. */
public final class NetworkBans {
	/** uuid -> name */
	private static final String BANS = "network:bans";
	/** lower-case name -> uuid, to lift a ban by name */
	private static final String NAMES = "network:bans:names";

	private NetworkBans() {}

	@Blocking
	public static void ban(@NotNull UUID uuid, @NotNull String name) {
		JedisService.hset(NAMES, name.toLowerCase(Locale.ROOT), uuid.toString());
		JedisService.hset(BANS, uuid.toString(), name);
	}

	/** @return false if nobody of that name is banned */
	@Blocking
	public static boolean unban(@NotNull String name) {
		String key = name.toLowerCase(Locale.ROOT);
		String uuid = JedisService.hget(NAMES, key);
		if (uuid == null) return false;
		JedisService.hdel(BANS, uuid);
		JedisService.hdel(NAMES, key);
		return true;
	}

	@Blocking
	public static boolean isBanned(@NotNull UUID uuid) {
		return JedisService.hget(BANS, uuid.toString()) != null;
	}
}
