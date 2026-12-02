package org.lazberry.xmaslegacy.framework.monitor;

import org.junit.jupiter.api.Test;
import org.lazberry.xmaslegacy.JedisService;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ThreadMonitorTest {

	@Test
	void numberedThreadsShareAGroup() {
		assertEquals("Craft Scheduler Thread - #", ThreadMonitor.group("Craft Scheduler Thread - 12"));
		assertEquals(ThreadMonitor.group("Netty Epoll Server IO #3"), ThreadMonitor.group("Netty Epoll Server IO #10"));
		assertEquals("Server thread", ThreadMonitor.group("Server thread"));
	}

	@Test
	void topIsTheBusiestFirst() {
		var a = new ThreadMonitor.Usage("a", Thread.State.RUNNABLE, 5);
		var b = new ThreadMonitor.Usage("b", Thread.State.RUNNABLE, 50);
		var c = new ThreadMonitor.Usage("c", Thread.State.WAITING, 1);
		assertEquals(List.of(b, a), ThreadMonitor.top(List.of(a, b, c), 2));
	}

	@Test
	void poolIsTightWhenCallersWaitOrAlmostAllAreTaken() {
		assertFalse(new JedisService.PoolUsage(9, 3, 0, 32).tight());
		assertTrue(new JedisService.PoolUsage(30, 0, 0, 32).tight());
		assertTrue(new JedisService.PoolUsage(8, 0, 1, 8).tight());
	}
}
