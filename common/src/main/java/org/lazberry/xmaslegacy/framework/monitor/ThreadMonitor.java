package org.lazberry.xmaslegacy.framework.monitor;

import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.JedisService;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * Logs which threads the JVM runs and how much CPU each used, plus memory and Redis pool usage, every 5 minutes.
 * Warns within 10 seconds when the Redis pool is nearly used up (that froze main on 2026-12-03).
 * Virtual threads (the Redis subscribers) are not listed by the JVM, so the report names their channels instead.
 */
@Components.Include(type = ServerType.GLOBAL)
public class ThreadMonitor implements Initiator {
	private static final Logger log = LoggerFactory.getLogger(ThreadMonitor.class);
	static final long REPORT_SECONDS = 300, CHECK_SECONDS = 10;
	private static final int TOP = 10;

	private final ThreadMXBean threads = ManagementFactory.getThreadMXBean();
	/** CPU nanoseconds per thread id at the last report, to show what each used since then. */
	private final Map<Long, Long> lastCpu = new HashMap<>();
	private long lastReportNanos = System.nanoTime();
	private boolean warned;
	private ScheduledExecutorService timer;

	@Override
	public void init() {
		if (threads.isThreadCpuTimeSupported()) threads.setThreadCpuTimeEnabled(true);
		timer = Executors.newSingleThreadScheduledExecutor(r -> {
			Thread t = new Thread(r, "XmasLegacy-ThreadMonitor");
			t.setDaemon(true);
			return t;
		});
		timer.scheduleAtFixedRate(guard(this::checkRedis), CHECK_SECONDS, CHECK_SECONDS, TimeUnit.SECONDS);
		timer.scheduleAtFixedRate(guard(this::report), 60, REPORT_SECONDS, TimeUnit.SECONDS);
	}

	@Override
	public void close() {
		if (timer != null) timer.shutdownNow();
	}

	/** A scheduled task that throws is never run again. */
	private static Runnable guard(Runnable task) {
		return () -> {
			try {
				task.run();
			} catch (Throwable t) {
				log.warn("Thread monitor failed", t);
			}
		};
	}

	private void checkRedis() {
		var pool = JedisService.poolUsage();
		boolean tight = pool != null && pool.tight();
		if (tight && !warned) log.warn("[Threads] Redis pool nearly used up: {}. Subscribers: {}", pool, JedisService.subscriberChannels());
		else if (!tight && warned) log.info("[Threads] Redis pool back to normal: {}", pool);
		warned = tight;
	}

	private void report() {
		long now = System.nanoTime();
		long interval = Math.max(1, now - lastReportNanos);
		lastReportNanos = now;

		ThreadInfo[] infos = threads.getThreadInfo(threads.getAllThreadIds(), 0);
		Map<Long, Long> cpu = new HashMap<>();
		List<Usage> used = new ArrayList<>();
		Map<Thread.State, Integer> states = new EnumMap<>(Thread.State.class);
		Map<String, Integer> groups = new TreeMap<>();
		List<String> blocked = new ArrayList<>();
		for (ThreadInfo info : infos) {
			if (info == null) continue; // ended meanwhile
			states.merge(info.getThreadState(), 1, Integer::sum);
			groups.merge(group(info.getThreadName()), 1, Integer::sum);
			if (info.getThreadState() == Thread.State.BLOCKED)
				blocked.add(info.getThreadName() + " (waits for " + info.getLockOwnerName() + ")");
			long total = threads.getThreadCpuTime(info.getThreadId());
			if (total < 0) continue; // not measured
			cpu.put(info.getThreadId(), total);
			used.add(new Usage(info.getThreadName(), info.getThreadState(), total - lastCpu.getOrDefault(info.getThreadId(), 0L)));
		}
		lastCpu.clear();
		lastCpu.putAll(cpu);

		Runtime rt = Runtime.getRuntime();
		long usedMb = (rt.totalMemory() - rt.freeMemory()) >> 20;
		StringBuilder out = new StringBuilder("[Threads] report\n");
		out.append(String.format("  Memory: %d / %d MB, CPU cores: %d%n", usedMb, rt.maxMemory() >> 20, rt.availableProcessors()));
		out.append(String.format("  Threads: %d now, %d at most, by state %s%n", infos.length, threads.getPeakThreadCount(), states));
		out.append("  Redis pool: ").append(JedisService.poolUsage()).append('\n');
		var subs = JedisService.subscriberChannels();
		out.append("  Redis subscribers (one connection each): ").append(subs.size()).append(' ').append(subs).append('\n');
		out.append("  Most CPU in the last ").append(interval / 1_000_000_000L).append(" s:\n");
		for (Usage u : top(used, TOP))
			out.append(String.format("    %5.1f%%  %-9s %s%n", u.cpuNanos * 100.0 / interval, u.state, u.name));
		out.append("  Thread groups: ").append(groups.entrySet().stream()
				.map(e -> e.getValue() > 1 ? e.getKey() + " x" + e.getValue() : e.getKey())
				.collect(Collectors.joining(", "))).append('\n');
		if (!blocked.isEmpty()) out.append("  BLOCKED: ").append(blocked).append('\n');
		log.info(out.toString().stripTrailing()); // one call, so lines from other threads do not cut into it
	}

	record Usage(String name, Thread.State state, long cpuNanos) {}

	static @NotNull List<Usage> top(@NotNull List<Usage> used, int n) {
		return used.stream().sorted(Comparator.comparingLong(Usage::cpuNanos).reversed()).limit(n).toList();
	}

	/** "Craft Scheduler Thread - 12" and "- 3" are one pool: numbers become #. */
	static @NotNull String group(@NotNull String threadName) {
		return threadName.replaceAll("\\d+", "#");
	}
}
