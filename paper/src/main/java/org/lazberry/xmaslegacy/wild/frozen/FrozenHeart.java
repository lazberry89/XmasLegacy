package org.lazberry.xmaslegacy.wild.frozen;

import io.th0rgal.oraxen.api.OraxenItems;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ItemBuilder;
import org.lazberry.xmaslegacy.utils.KeyUtils;

/** What wakes Frozen, the pieces it is put together from, and what he leaves. */
public final class FrozenHeart {
	public static final NamespacedKey KEY = KeyUtils.get("frozen_heart"), SHARD_KEY = KeyUtils.get("frozen_heart_shard"), POWER_KEY = KeyUtils.get("frozen_power");

	private FrozenHeart() {}

	public static @NotNull ItemStack heart(int amount) {
		return base("frozen_heart", Material.HEART_OF_THE_SEA)
				.name(ColorUtils.chat("&b&l얼어붙은 심장"))
				.lore(ColorUtils.chat("&7아직도 아주 느리게 뛰고 있다."), ColorUtils.chat(""), ColorUtils.chat("&f안개 낀 땅의 바닥에 던지면"), ColorUtils.chat("&f땅속에 잠든 &3프로즌&f이 깨어난다."))
				.setGlint(true)
				.setRarity(ItemRarity.EPIC)
				.setTag(KEY, true)
				.setAmount(amount)
				.build();
	}

	public static @NotNull ItemStack shard(int amount) {
		return base("frozen_heart_shard", Material.PRISMARINE_SHARD)
				.name(ColorUtils.chat("&b&l얼어붙은 심장 조각"))
				.lore(ColorUtils.chat("&7손에 쥐면 희미한 고동이 느껴진다."), ColorUtils.chat(""), ColorUtils.chat("&f다이아몬드, 프리즘 조각과 조합하면"), ColorUtils.chat("&b얼어붙은 심장&f이 된다."))
				.setRarity(ItemRarity.RARE)
				.setTag(SHARD_KEY, true)
				.setAmount(amount)
				.build();
	}

	public static @NotNull ItemStack power(int amount) {
		return base("frozen_power", Material.BLAZE_POWDER)
				.name(ColorUtils.chat("&b&l프로즌의 마력"))
				.lore(ColorUtils.chat("&7주인을 잃고도 식을 줄 모르는 냉기."), ColorUtils.chat(""), ColorUtils.chat("&f블레이즈 가루, 엔더 진주와 조합하면"), ColorUtils.chat("&b엔더의 눈&f이 된다."))
				.setGlint(true)
				.setRarity(ItemRarity.EPIC)
				.setTag(POWER_KEY, true)
				.setAmount(amount)
				.build();
	}

	private static ItemBuilder base(String id, Material without) {
		var oraxen = OraxenItems.getItemById(id);
		return ItemBuilder.of(XmasLegacy.getInstance(), oraxen == null ? new ItemStack(without) : oraxen.build());
	}
}
