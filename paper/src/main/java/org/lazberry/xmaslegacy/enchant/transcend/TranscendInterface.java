package org.lazberry.xmaslegacy.enchant.transcend;

import io.th0rgal.oraxen.api.OraxenItems;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.enchant.material.EnchantMaterial;
import org.lazberry.xmaslegacy.enchant.transcend.TranscendRules.Pick;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.FloodgateUtils;
import org.lazberry.xmaslegacy.utils.InventoryHelper;
import org.lazberry.xmaslegacy.utils.ItemBuilder;

import java.util.List;

/** Laid out like the enchanting table: gear and stones on the left, one bar per row to choose from. The slots match design/transcend_gui/build.py. */
public final class TranscendInterface implements InventoryHolder {
	static final int GEAR = 18, STONE = 19;
	private static final int INFO = 10, BARS = 3, BEAM_COLUMN = 2, ICON_COLUMN = 3;
	private static final int[] SHRINE = {0, 1, 9, 10};
	/** The crystal comes last: how far an animated glyph moves the text after it is up to Oraxen. */
	private static final String TITLE = "<white><shift:-8><glyph:transcend_window><shift:-168><color:#404040>장비 초월</color><shift:-36><glyph:transcend_crystal>";

	private final Inventory inv;
	private final boolean art;
	/** The next options appear at once in the same slots: a second click right after a pick is not another pick. */
	long pickedAt;

	public TranscendInterface(@NotNull Player viewer) {
		// Bedrock clients don't get the Java resource pack.
		art = !FloodgateUtils.isFloodgate(viewer) && Bukkit.getPluginManager().isPluginEnabled("Oraxen");
		inv = Bukkit.createInventory(this, 27, art ? ColorUtils.minimessage(TITLE) : ColorUtils.chat(ColorUtils.gradient("[ 장비 초월 ]", true, TranscendRules.GRADIENT)));
		if (!art) {
			for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, InventoryHelper.background());
			inv.setItem(GEAR, null);
			inv.setItem(STONE, null);
		}
		update();
	}

	/** The option whose bar this slot belongs to, or -1. */
	static int option(int slot) {
		return slot >= 0 && slot < 9 * BARS && slot % 9 >= ICON_COLUMN ? slot / 9 : -1;
	}

	@Override
	public @NotNull Inventory getInventory() {
		return inv;
	}

	/** Shows what the gear and stones in the window allow. */
	void update() {
		ItemStack gear = inv.getItem(GEAR);
		boolean gearSet = Transcendence.isTranscended(gear);
		int stage = gearSet ? Transcendence.stage(gear) : 0;
		boolean complete = stage >= TranscendRules.MAX_STAGE;
		boolean ready = gearSet && !complete && stones() >= TranscendRules.cost(stage);
		if (!gearSet) {
			hint(-1, "need_gear", "&c초월한 장비를 왼쪽 칸에 올려주세요.", "&710강 장비를 들고 강화대를 클릭하면 초월해요.");
		} else if (complete) {
			hint(stage, "complete", TranscendRules.status(stage), "&7더 이상 초월할 수 없는 장비예요.");
			if (art) for (int bar = 0; bar < BARS; bar++) gems(bar, TranscendGrade.RARE, TranscendRules.status(stage));
		} else if (!ready) {
			String[] lines = {"&c초월석이 " + TranscendRules.cost(stage) + "개 필요해요.", "&7장비 옆 칸에 올려주세요."};
			hint(stage, "need_stone", lines);
			if (art) inv.setItem(12, OraxenItems.exists("transcendence_stone") ? text(OraxenItems.getItemById("transcendence_stone").build().asQuantity(Math.clamp(TranscendRules.cost(stage), 1, 64)), lines) : hidden(lines));
		} else {
			List<Pick> offers = Transcendence.offers(gear);
			inv.setItem(GEAR, gear);
			for (int i = 0; i < BARS; i++) offer(i, offers.get(i), TranscendRules.cost(stage));
			info(stage, TranscendRules.status(stage), "&7세 가지 중 하나를 골라주세요.", "&7초월석 " + TranscendRules.cost(stage) + "개가 쓰여요.");
		}
		if (art) for (int bar = 0; bar < BARS; bar++) inv.setItem(9 * bar + BEAM_COLUMN, ready || complete ? wide("beam_" + bar, TranscendRules.status(stage)) : null);
	}

	/** How many usable stones lie in the window. */
	int stones() {
		ItemStack stone = inv.getItem(STONE);
		return EnchantMaterial.isTranscendenceStone(stone) ? stone.getAmount() : 0;
	}

	/** Nothing to choose: the middle bar says why. */
	private void hint(int stage, String note, String... lines) {
		info(stage, lines);
		for (int slot = 0; slot < inv.getSize(); slot++)
			if (option(slot) >= 0) inv.setItem(slot, art ? hidden(lines) : InventoryHelper.background());
		if (art) name(1, note, lines);
	}

	/** The shrine: its ring fills up with the finished steps. A negative stage leaves it dark. */
	private void info(int stage, String... lines) {
		if (!art) {
			inv.setItem(INFO, text(new ItemStack(Material.AMETHYST_CLUSTER), lines));
			return;
		}
		for (int slot : SHRINE) inv.setItem(slot, hidden(lines));
		if (stage >= 0) inv.setItem(SHRINE[0], wide("ring_" + Math.min(stage, TranscendRules.MAX_STAGE), lines));
	}

	private void name(int bar, String name, String... lines) {
		for (int cell = 0; cell < 3; cell++) inv.setItem(9 * bar + ICON_COLUMN + 1 + cell, picture("name_" + name + "_" + cell, lines));
	}

	private void gems(int bar, TranscendGrade grade, String... lines) {
		for (int cell = 0; cell < 2; cell++) inv.setItem(9 * bar + ICON_COLUMN + 4 + cell, picture("grade_" + grade.name().toLowerCase() + "_" + cell, lines));
	}

	/** One of the lit pictures of design/transcend_gui/build.py, or only its tooltip where there is none (a short name leaves cells empty). */
	private static ItemStack picture(String name, String... lines) {
		var item = OraxenItems.getItemById("transcend_" + name);
		return item == null ? hidden(lines) : text(item.build(), lines);
	}

	/** A picture larger than its slot: its own item definition allows that (oversized_in_gui). The slots after it are drawn over it. */
	private static ItemStack wide(String name, String... lines) {
		return modelled(new NamespacedKey("xmaslegacy", "transcend_" + name), lines);
	}

	/** The art already shows what is here: only the tooltip is left. */
	private static ItemStack hidden(String... lines) {
		return modelled(NamespacedKey.minecraft("air"), lines);
	}

	private static ItemStack modelled(NamespacedKey model, String... lines) {
		ItemStack item = text(new ItemStack(Material.PAPER), lines);
		item.editMeta(m -> m.setItemModel(model));
		return item;
	}

	/** Fills a bar: the icon, the name, then gems for the grade. All of it shows the same tooltip. */
	private void offer(int bar, Pick pick, int cost) {
		var grade = pick.grade();
		String[] lines = {grade.color + "&l" + TranscendRules.describe(pick.option(), pick.amount()),
				grade.color + grade.label + " 등급", "", "&e클릭해서 선택 &7(초월석 " + cost + "개)"};
		int first = 9 * bar + ICON_COLUMN;
		ItemStack icon = text(new ItemStack(pick.option().icon), lines);
		if (grade == TranscendGrade.RARE) icon.editMeta(m -> m.setEnchantmentGlintOverride(true));
		inv.setItem(first, icon);
		if (!art) {
			for (int cell = 1; cell <= 5; cell++) inv.setItem(first + cell, text(new ItemStack(grade.pane), lines));
			return;
		}
		name(bar, pick.option().name().toLowerCase(), lines);
		gems(bar, grade, lines);
	}

	private static ItemStack text(ItemStack item, String... lines) {
		Component[] lore = new Component[lines.length - 1];
		for (int i = 1; i < lines.length; i++) lore[i - 1] = ColorUtils.chat(lines[i]);
		return ItemBuilder.of(XmasLegacy.getInstance(), item).name(ColorUtils.chat(lines[0])).lore(lore).hideAllFlags().build();
	}
}
