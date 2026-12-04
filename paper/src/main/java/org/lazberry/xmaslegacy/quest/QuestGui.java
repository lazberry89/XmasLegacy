package org.lazberry.xmaslegacy.quest;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ItemBuilder;
import org.lazberry.xmaslegacy.utils.ReadOnlyGui;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code /퀘스트}: one row. The 9 starter quests until every one is done and paid, then only the day's quests.
 * Progress is in the lore; clicking a finished quest pays it (QuestListener).
 */
public class QuestGui implements ReadOnlyGui {
	private static final int[] DAILY_SLOTS = {2, 4, 6};
	private static final int BAR = 10;

	private final Inventory inventory;
	private final boolean starters;

	public QuestGui(@NotNull QuestData quests) {
		var plugin = XmasLegacy.getInstance();
		StarterQuest[] all = StarterQuest.values();
		starters = !QuestManager.startersClaimed(quests);

		if (starters) {
			inventory = Bukkit.createInventory(this, 9,
					ColorUtils.chat("&8필수 퀘스트 (" + quests.starterCount() + "/" + all.length + ")"));
			for (int i = 0; i < all.length; i++)
				inventory.setItem(i, starter(plugin, all[i], quests.isStarterDone(all[i].id()), quests.isStarterClaimed(all[i].id())));
			return;
		}

		long done = quests.daily().stream().filter(QuestData.Daily::done).count();
		inventory = Bukkit.createInventory(this, 9, ColorUtils.chat("&8데일리 퀘스트 (" + done + "/" + quests.daily().size() + ")"));
		for (int i = 0; i < DAILY_SLOTS.length && i < quests.daily().size(); i++) {
			var daily = quests.daily().get(i);
			DailyQuest kind = DailyQuest.byId(daily.id());
			if (kind != null) inventory.setItem(DAILY_SLOTS[i], daily(plugin, kind, daily));
		}
	}

	/** The starter quest shown at {@code slot}, or null. */
	public @Nullable StarterQuest starterAt(int slot) {
		StarterQuest[] all = StarterQuest.values();
		return starters && slot >= 0 && slot < all.length ? all[slot] : null;
	}

	/** Index into the day's quests shown at {@code slot}, or -1. */
	public int dailyAt(int slot) {
		if (starters) return -1;
		for (int i = 0; i < DAILY_SLOTS.length; i++) if (DAILY_SLOTS[i] == slot) return i;
		return -1;
	}

	private static ItemStack starter(XmasLegacy plugin, StarterQuest quest, boolean done, boolean claimed) {
		List<Component> lore = new ArrayList<>();
		for (String line : quest.description()) lore.add(c("&f" + line));
		lore.add(c(""));
		lore.add(c(progressLine(done ? 1 : 0, 1)));
		lore.add(c(""));
		lore.add(c("&e보상"));
		lore.add(c(" &f" + String.format("%,d", quest.money()) + "원, 경험치 " + StarterQuest.EXP));
		if (quest.item() != null) lore.add(reward(quest.item().material(), quest.item().amount()));
		lore.add(c(""));
		lore.add(c(status(done, claimed)));
		return item(plugin, quest.icon(), name(done, claimed, "&e") + quest.title(), done && !claimed, lore);
	}

	private static ItemStack daily(XmasLegacy plugin, DailyQuest kind, QuestData.Daily daily) {
		List<Component> lore = new ArrayList<>();
		lore.add(c(progressLine(kind.shown(daily.progress()), kind.shown(daily.goal()))));
		lore.add(c(""));
		lore.add(c("&e보상"));
		lore.add(c(" &f" + String.format("%,d", kind.money(daily.goal())) + "원, 경험치 " + kind.exp(daily.goal())));
		if (kind.item() != null) lore.add(reward(kind.item().material(), kind.item().amount()));
		lore.add(c(""));
		lore.add(c(status(daily.done(), daily.claimed())));
		lore.add(c("&8매일 자정(한국 시간)에 바뀝니다."));
		boolean waiting = daily.done() && !daily.claimed();
		return item(plugin, kind.icon(), name(daily.done(), daily.claimed(), "&b") + kind.title(daily.goal()), waiting, lore);
	}

	/** In progress, finished but not paid (click), or paid. */
	static @NotNull String status(boolean done, boolean claimed) {
		if (!done) return "&7진행 중";
		return claimed ? "&a✔ 지급됨" : "&6● 미지급 &f- 클릭해서 보상 받기";
	}

	private static String name(boolean done, boolean claimed, String inProgress) {
		return !done ? inProgress : claimed ? "&a" : "&6&l";
	}

	/** "■■■■□□□□□□ 37/64" */
	static @NotNull String progressLine(int progress, int goal) {
		int filled = goal <= 0 ? BAR : Math.min(BAR, progress * BAR / goal);
		return "&a" + "■".repeat(filled) + "&8" + "■".repeat(BAR - filled) + " &f" + String.format("%,d/%,d", Math.min(progress, goal), goal);
	}

	/** The item's name in the player's own language. */
	private static Component reward(Material material, int amount) {
		return c(" &f").append(Component.translatable(material.translationKey())).append(c("&f x" + amount));
	}

	private static Component c(String text) {
		return ColorUtils.chat(text).decoration(TextDecoration.ITALIC, false);
	}

	private static ItemStack item(XmasLegacy plugin, Material material, String name, boolean glint, List<Component> lines) {
		return ItemBuilder.of(plugin, material)
				.name(ColorUtils.chat(name).decoration(TextDecoration.ITALIC, false))
				.lore(lines)
				.setGlint(glint)
				.hideAllFlags()
				.build();
	}

	@Override
	public @NotNull Inventory getInventory() {
		return inventory;
	}
}
