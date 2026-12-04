package org.lazberry.xmaslegacy.quest;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Entry point for reporting quest progress from anywhere (also code that runs on the lobby, where there are no quests:
 * there it does nothing). Any thread.
 */
public final class Quests {
	private static volatile @Nullable QuestManager manager;

	private Quests() {}

	static void setManager(@Nullable QuestManager newManager) {
		manager = newManager;
	}

	/**
	 * @param trigger what happened, e.g. {@code "adv"}, {@code "break"}, {@code "kill"}
	 * @param subject what it happened to, e.g. an advancement id or a material or entity type name
	 */
	public static void progress(@Nullable Player player, @NotNull String trigger, @NotNull String subject, int amount) {
		var current = manager;
		if (current != null && player != null && amount > 0) current.progress(player, trigger, subject, amount);
	}
}
