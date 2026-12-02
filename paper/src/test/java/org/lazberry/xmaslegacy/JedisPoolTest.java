package org.lazberry.xmaslegacy;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import redis.clients.jedis.JedisPubSub;

import java.net.Socket;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/** Needs Redis on localhost:6379 without a password, skipped otherwise. */
class JedisPoolTest {
	private final List<JedisPubSub> subs = new ArrayList<>();

	@AfterEach
	void close() {
		JedisService.closeJedis();
	}

	@Test
	void commandsStillRunWithMoreSubscribersThanTheDefaultPool() throws Exception {
		try (var ignored = new Socket("localhost", 6379)) {
		} catch (Exception e) {
			Assumptions.abort("no Redis on localhost:6379");
		}
		JedisService.initiateJedis();
		for (int i = 0; i < 9; i++) { // main has 8; the default pool is 8
			var sub = new JedisPubSub() {};
			subs.add(sub);
			JedisService.subscribe(sub, "pool-test-" + i);
		}
		Thread.sleep(1000); // let every subscriber take its connection
		assertTimeoutPreemptively(Duration.ofSeconds(5), () -> JedisService.smembers("pool-test-set"));
	}
}
