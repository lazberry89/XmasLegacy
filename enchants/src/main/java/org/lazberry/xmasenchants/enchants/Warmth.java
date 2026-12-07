package org.lazberry.xmasenchants.enchants;

import io.papermc.paper.registry.TypedKey;
import io.papermc.paper.registry.data.EnchantmentRegistryEntry;
import io.papermc.paper.registry.event.RegistryComposeEvent;
import io.papermc.paper.registry.keys.EnchantmentKeys;
import io.papermc.paper.registry.keys.tags.ItemTypeTagKeys;
import net.kyori.adventure.key.Key;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.utils.ColorUtils;

/** Warmth: armor that slows how fast the icing state drops. Very rare: lowest weight and a high enchanting cost. */
@SuppressWarnings("UnstableApiUsage")
public final class Warmth implements XmasEnchants {
	private static final TypedKey<@NotNull Enchantment> KEY =
			EnchantmentKeys.create(Key.key("xmaslegacy", "warmth"));

	@Override
	public TypedKey<@NotNull Enchantment> key() {
		return KEY;
	}

	@Override
	public void define(EnchantmentRegistryEntry.Builder b, RegistryComposeEvent<@NotNull Enchantment,
			EnchantmentRegistryEntry.@NotNull Builder> e) {
		b.description(ColorUtils.chat("온기"))
				.supportedItems(e.getOrCreateTag(ItemTypeTagKeys.ENCHANTABLE_ARMOR))
				.weight(1)
				.maxLevel(2)
				.minimumCost(EnchantmentRegistryEntry.EnchantmentCost.of(25, 10))
				.maximumCost(EnchantmentRegistryEntry.EnchantmentCost.of(55, 10))
				.anvilCost(8)
				.activeSlots(EquipmentSlotGroup.ARMOR);
	}
}
