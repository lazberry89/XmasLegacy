package org.lazberry.xmaslegacy.enchant.transcend;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.enchant.EnchantManager;
import org.lazberry.xmaslegacy.enchant.transcend.TranscendRules.Pick;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.KeyUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** Transcendence as it is stored on 10강 gear. The bonuses to attributes are set by {@link EnchantManager#updateItemBuffs}. */
public final class Transcendence {
	private static final NamespacedKey STAGE = KeyUtils.get("transcend_stage"), PICKS = KeyUtils.get("transcend_picks"),
			OFFERS = KeyUtils.get("transcend_offers"), LINES = KeyUtils.get("transcend_lines");
	private static final Map<String, String> MATERIALS = Map.of("WOODEN", "나무", "STONE", "돌", "COPPER", "구리", "IRON", "철", "GOLDEN", "금",
			"DIAMOND", "다이아몬드", "NETHERITE", "네더라이트", "LEATHER", "가죽", "CHAINMAIL", "사슬", "TURTLE", "거북 등딱지");
	private static final Map<String, String> SHAPES = Map.of("SWORD", "검", "AXE", "도끼", "PICKAXE", "곡괭이", "SHOVEL", "삽",
			"HELMET", "투구", "CHESTPLATE", "흉갑", "LEGGINGS", "레깅스", "BOOTS", "부츠");

	private Transcendence() {}

	public static boolean isTranscended(@Nullable ItemStack item) {
		return KeyUtils.hasKey(item, STAGE);
	}

	/** Steps taken, 0 to {@link TranscendRules#MAX_STAGE}. */
	static int stage(@NotNull ItemStack item) {
		return Math.clamp(KeyUtils.get(item, STAGE, 0), 0, TranscendRules.MAX_STAGE);
	}

	public static boolean canBegin(@NotNull ItemStack item, @Nullable Integer level) {
		return level != null && level >= 10 && TranscendOption.Kind.of(item.getType()) != null && !isTranscended(item);
	}

	/** 10강 gear becomes ready to take stones. */
	public static void begin(@NotNull ItemStack item) {
		KeyUtils.set(item, STAGE, 0);
		render(item);
	}

	public static double total(@Nullable ItemStack item, @NotNull TranscendOption option) {
		return item == null || item.isEmpty() ? 0 : total(item.getItemMeta(), option);
	}

	public static double total(@NotNull ItemMeta meta, @NotNull TranscendOption option) {
		return TranscendRules.total(TranscendRules.read(KeyUtils.get(meta, PICKS, String.class)), option);
	}

	/** The three options of the next step. They stay on the item until one is taken, or taking it out and back in would roll again for free. */
	static @NotNull List<Pick> offers(@NotNull ItemStack item) {
		var kind = TranscendOption.Kind.of(item.getType());
		if (kind == null) return List.of();
		List<Pick> offers = TranscendRules.read(KeyUtils.get(item, OFFERS, String.class));
		if (offers.size() == 3) return offers;
		offers = TranscendRules.roll(kind, ThreadLocalRandom.current());
		KeyUtils.set(item, OFFERS, TranscendRules.write(offers));
		return offers;
	}

	static void take(@NotNull ItemStack item, @NotNull Pick pick, @NotNull EnchantManager ecm) {
		List<Pick> picks = TranscendRules.read(KeyUtils.get(item, PICKS, String.class));
		picks.add(pick);
		int stage = stage(item) + 1;
		item.editMeta(meta -> {
			KeyUtils.set(meta, PICKS, TranscendRules.write(picks));
			KeyUtils.set(meta, STAGE, stage);
			KeyUtils.remove(meta, OFFERS);
		});
		ecm.updateItemBuffs(item, 10); // renders too
	}

	/** Writes the name and the lore again. Lines something else added below stay. */
	public static void render(@NotNull ItemStack item) {
		if (!isTranscended(item)) return;
		int stage = stage(item);
		item.editMeta(meta -> {
			meta.displayName(name(meta, item.getType()));

			List<Pick> picks = TranscendRules.read(KeyUtils.get(meta, PICKS, String.class));
			List<Component> lore = new ArrayList<>();
			lore.add(ColorUtils.chat(TranscendRules.stars(stage)));
			lore.add(ColorUtils.chat(TranscendRules.status(stage)));
			for (var option : TranscendOption.values()) {
				double total = TranscendRules.total(picks, option);
				if (total > 0) lore.add(ColorUtils.chat("&7" + TranscendRules.describe(option, total)));
			}
			int own = lore.size();
			List<Component> old = meta.lore();
			if (old != null) lore.addAll(old.subList(Math.min(KeyUtils.get(meta, LINES, 2), old.size()), old.size())); // 2: the stars and "강화가능"
			meta.lore(lore);
			KeyUtils.set(meta, LINES, own);
		});
	}

	private static Component name(ItemMeta meta, Material type) {
		String text = "";
		if (meta.hasDisplayName()) text = PlainTextComponentSerializer.plainText().serialize(meta.displayName());
		else if (meta.hasItemName()) text = PlainTextComponentSerializer.plainText().serialize(meta.itemName());
		String own = koreanName(type);
		// A name given here before the smithing table made it netherite.
		if (text.isBlank() || own != null && MATERIALS.values().contains(text.replace(own.substring(own.lastIndexOf(' ')), ""))) text = own;
		Component name = text == null ? Component.translatable(type).color(TextColor.fromHexString("#9638F8"))
				: ColorUtils.chat(ColorUtils.gradient(text, true, TranscendRules.GRADIENT));
		return name.decoration(TextDecoration.ITALIC, false);
	}

	/** The game's own name is only known to the client, which cannot color it letter by letter. */
	private static @Nullable String koreanName(Material type) {
		String[] parts = type.name().split("_");
		String material = MATERIALS.get(parts[0]), shape = SHAPES.get(parts[parts.length - 1]);
		return material == null || shape == null ? null : material + " " + shape;
	}
}
