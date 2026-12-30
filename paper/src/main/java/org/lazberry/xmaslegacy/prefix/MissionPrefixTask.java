package org.lazberry.xmaslegacy.prefix;

import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Task;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.plugin.Tasks;
import org.lazberry.xmaslegacy.settings.Alert;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ProxyBukkit;
import org.lazberry.xmaslegacy.wild.WildWorlds;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Every 30 seconds: THOUSAND_RICH, the first player on the network to hold 10,000,000, until someone has it, and what
 * no event tells the {@link MissionPrefixTracker}: money, levels, places, dates and the vanilla statistics.
 */
@Slf4j
@Task
@Components.Exclude(type = ServerType.LOBBY)
public class MissionPrefixTask implements Tasks {
	static final long RICH_GOAL = 10_000_000L;

	private static final ZoneId KST = ZoneId.of("Asia/Seoul");
	private static final Set<Statistic> STATISTICS = Arrays.stream(MissionPrefix.values())
			.filter(prefix -> "stat".equals(prefix.getTrigger())).flatMap(prefix -> prefix.getSubjects().stream())
			.map(Statistic::valueOf).collect(Collectors.toCollection(() -> EnumSet.noneOf(Statistic.class)));

	private final UserManager um;
	private final MissionPrefixTracker titles;
	/** Statistics as last counted. Only for players whose data is synced: before that they are another server's or none. */
	private final Map<UUID, Map<Statistic, Integer>> seen = new HashMap<>();
	private BukkitTask task;
	private volatile boolean taken, asking;

	@Inject
	public MissionPrefixTask(UserManager um, MissionPrefixTracker titles) {
		this.um = um;
		this.titles = titles;
	}

	@Override
	public void startTask(@NotNull XmasLegacy plugin) {
		if (task != null) task.cancel();
		task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
			check();
			Bukkit.getOnlinePlayers().forEach(this::poll);
		}, 20L * 30, 20L * 30);
		Bukkit.getOnlinePlayers().forEach(this::begin); // plugin reload: nobody joins again
	}

	/** Once the player's data is synced: what the statistics say now was counted before. */
	void begin(@NotNull Player p) {
		Map<Statistic, Integer> now = new EnumMap<>(Statistic.class);
		for (Statistic s : STATISTICS) now.put(s, p.getStatistic(s));
		seen.put(p.getUniqueId(), now);
	}

	/** Counts the last seconds too. */
	void end(@NotNull Player p) {
		poll(p);
		seen.remove(p.getUniqueId());
	}

	private void poll(Player p) {
		var last = seen.get(p.getUniqueId());
		var user = um.getUser(p.getUniqueId());
		if (last == null || user == null) return;
		for (Statistic s : STATISTICS) {
			int now = p.getStatistic(s), more = now - last.put(s, now);
			if (more > 0) titles.count(p, user, "stat", s.name(), more);
		}
		titles.reach(p, user, "money", "", user.getDollars());
		titles.reach(p, user, "level", "", user.getLevel());
		titles.reach(p, user, "xp_level", "", p.getLevel());
		titles.reach(p, user, "playtime", "", user.getPlayTime());
		titles.reach(p, user, "mastery", user.getRole().name(), user.getMastery().ordinal());

		if (p.getWorld().getName().equals(WildWorlds.WILDERNESS)) {
			var at = p.getLocation();
			titles.reach(p, user, "pos", "EAST", at.getBlockX());
			titles.reach(p, user, "pos", "WEST", -at.getBlockX());
			titles.reach(p, user, "pos", "SOUTH", at.getBlockZ());
			titles.reach(p, user, "pos", "NORTH", -at.getBlockZ());
			titles.reach(p, user, "pos", "FAR", (long) Math.hypot(at.getX(), at.getZ()));
			titles.reach(p, user, "pos", "HIGH", at.getBlockY());
			titles.reach(p, user, "pos", "DEEP", -at.getBlockY());
		}

		var inventory = p.getInventory();
		if (Arrays.stream(inventory.getStorageContents()).allMatch(i -> i != null && i.getType() == Material.DIRT))
			titles.count(p, user, "moment", "all_dirt", 1);
		if (inventory.getHelmet() != null && inventory.getHelmet().getType() == Material.CARVED_PUMPKIN)
			titles.count(p, user, "moment", "pumpkin_head", 1);
		if (user.getLevel() >= 10 && user.getDollars() == 0) titles.count(p, user, "moment", "zero_money", 1);
		String day = specialDay(LocalDate.now(KST));
		if (day != null) titles.count(p, user, "moment", day, 1);
	}

	static @Nullable String specialDay(@NotNull LocalDate date) {
		return switch (date.getMonthValue() * 100 + date.getDayOfMonth()) {
			case 101 -> "new_year";
			case 401 -> "april_fool";
			case 1225 -> "christmas";
			default -> null;
		};
	}

	private void check() {
		if (taken || asking) return;
		for (Player p : Bukkit.getOnlinePlayers()) {
			var user = um.getUser(p.getUniqueId());
			if (user == null || user.getDollars() < RICH_GOAL || MissionPrefixListener.isStaff(p)) continue;
			asking = true; // one claim at a time; the database lets only one player win anyway
			PrefixHandler.grant(p, MissionPrefix.THOUSAND_RICH).whenComplete((won, ex) -> {
				asking = false;
				if (ex != null) {
					log.error("Failed to grant THOUSAND_RICH to {}.", p.getName(), ex);
					return;
				}
				taken = true;
				if (won) ProxyBukkit.broadcast(ColorUtils.chat(Alert.XmasLegacy + " &6" + p.getName() + "&f님이 서버 최초로 1천만원을 모아 칭호 ")
						.append(MissionPrefix.THOUSAND_RICH.prefix()).append(ColorUtils.chat("&f를 차지했습니다!")));
			});
			return;
		}
	}

	@Override
	public void stopTask() {
		if (task != null) {
			task.cancel();
			task = null;
		}
		seen.clear();
	}
}
