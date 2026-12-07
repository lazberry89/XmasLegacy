package org.lazberry.xmasenchants.enchants;

import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.TypedKey;
import io.papermc.paper.registry.data.EnchantmentRegistryEntry;
import io.papermc.paper.registry.event.RegistryComposeEvent;
import io.papermc.paper.registry.keys.EnchantmentKeys;
import io.papermc.paper.registry.keys.tags.ItemTypeTagKeys;
import io.papermc.paper.registry.set.RegistrySet;
import net.kyori.adventure.key.Key;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.utils.ColorUtils;

@SuppressWarnings("UnstableApiUsage")
public final class Bleeding implements XmasEnchants {
	private static final TypedKey<@NotNull Enchantment> KEY =
			EnchantmentKeys.create(Key.key("xmaslegacy", "bleeding"));

	@Override
	public TypedKey<@NotNull Enchantment> key() {
		return KEY;
	}

	@Override
	public void define(EnchantmentRegistryEntry.Builder b, RegistryComposeEvent<@NotNull Enchantment,
			EnchantmentRegistryEntry.@NotNull Builder> e) {
		b.description(ColorUtils.chat("출혈"))
				.supportedItems(e.getOrCreateTag(ItemTypeTagKeys.ENCHANTABLE_WEAPON))
				.weight(2)
				.maxLevel(3)
				.minimumCost(EnchantmentRegistryEntry.EnchantmentCost.of(10, 8))
				.maximumCost(EnchantmentRegistryEntry.EnchantmentCost.of(30, 8))
				.anvilCost(4)
				.activeSlots(EquipmentSlotGroup.MAINHAND)
				// Vanilla checks both sides, so fire aspect needs no matching entry.
				.exclusiveWith(RegistrySet.keySet(RegistryKey.ENCHANTMENT, EnchantmentKeys.FIRE_ASPECT));
	}
}
