package org.lazberry.xmaslegacy.prefix;

import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.user.User;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Counts the {@link MissionPrefix} titles that have a trigger and grants them. Everything reported through
 * {@code Quests.progress} arrives here; counts live in {@code QuestData}, so they add up over the servers. Main thread.
 */
@Slf4j
@Components.Exclude(type = ServerType.LOBBY)
public class MissionPrefixTracker {
	private static final long ASK_AGAIN = 10 * 60_000L;
	private static final Map<String, List<MissionPrefix>> BY_TRIGGER = Arrays.stream(MissionPrefix.values())
			.filter(prefix -> prefix.getTrigger() != null).collect(Collectors.groupingBy(MissionPrefix::getTrigger));

	/** One-owner titles asked for lately. They are mostly taken, and the database should not hear of every later kill. */
	private final Map<MissionPrefix, Long> asked = new EnumMap<>(MissionPrefix.class);

	@Inject
	public MissionPrefixTracker() {}

	/** Something happened {@code amount} more times. */
	public void count(@NotNull Player player, @NotNull User user, @NotNull String trigger, @NotNull String subject, int amount) {
		for (MissionPrefix prefix : counted(user, trigger, subject, amount)) award(player, user, prefix);
	}

	/** Something stands at {@code value} now: money, level, height. Nothing is remembered. */
	public void reach(@NotNull Player player, @NotNull User user, @NotNull String trigger, @NotNull String subject, long value) {
		for (MissionPrefix prefix : reached(user, trigger, subject, value)) award(player, user, prefix);
	}

	/** Adds to the titles not owned yet and returns those at their goal. */
	static @NotNull List<MissionPrefix> counted(@NotNull User user, @NotNull String trigger, @NotNull String subject, int amount) {
		List<MissionPrefix> done = new ArrayList<>();
		for (MissionPrefix prefix : open(user, trigger, subject))
			if (user.getQuests().addTitle(prefix.name(), amount, prefix.getGoal())) done.add(prefix);
		return done;
	}

	static @NotNull List<MissionPrefix> reached(@NotNull User user, @NotNull String trigger, @NotNull String subject, long value) {
		return open(user, trigger, subject).stream().filter(prefix -> value >= prefix.getGoal()).toList();
	}

	private static List<MissionPrefix> open(User user, String trigger, String subject) {
		return BY_TRIGGER.getOrDefault(trigger, List.of()).stream()
				.filter(prefix -> prefix.matches(subject) && !user.getAvailablePrefix().contains(prefix)).toList();
	}

	private void award(Player player, User user, MissionPrefix prefix) {
		if (prefix.isReusable()) {
			if (!user.addPrefix(prefix)) return;
			user.getQuests().forgetTitle(prefix.name());
			PrefixHandler.sendAlertEffect(player, prefix);
			return;
		}
		if (MissionPrefixListener.isStaff(player) || !mayAsk(prefix, System.currentTimeMillis())) return;
		PrefixHandler.grant(player, prefix).thenAccept(won -> {
			if (won) PrefixHandler.announceOwner(player, prefix);
		}).exceptionally(ex -> {
			log.error("Failed to grant mission title {} to {}.", prefix, player.getName(), ex);
			return null;
		});
	}

	/** Whether to ask the database for a one-owner title now; the next time is {@link #ASK_AGAIN} later. */
	boolean mayAsk(@NotNull MissionPrefix prefix, long now) {
		Long last = asked.get(prefix);
		if (last != null && now - last < ASK_AGAIN) return false;
		asked.put(prefix, now);
		return true;
	}
}
