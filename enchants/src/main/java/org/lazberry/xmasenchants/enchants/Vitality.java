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

/** Vitality: armor that raises max health. The effect is VitalityEnchantListener in XmasLegacy. */
@SuppressWarnings("UnstableApiUsage")
public final class Vitality implements XmasEnchants {
	private static final TypedKey<@NotNull Enchantment> KEY =
			EnchantmentKeys.create(Key.key("xmaslegacy", "vitality"));

	@Override
	public TypedKey<@NotNull Enchantment> key() {
		return KEY;
	}

	@Override
	public void define(EnchantmentRegistryEntry.Builder b, RegistryComposeEvent<@NotNull Enchantment,
			EnchantmentRegistryEntry.@NotNull Builder> e) {
		b.description(ColorUtils.chat("생명력"))
				.supportedItems(e.getOrCreateTag(ItemTypeTagKeys.ENCHANTABLE_ARMOR))
				.weight(2)
				.maxLevel(3)
				.minimumCost(EnchantmentRegistryEntry.EnchantmentCost.of(15, 10))
				.maximumCost(EnchantmentRegistryEntry.EnchantmentCost.of(45, 10))
				.anvilCost(4)
				.activeSlots(EquipmentSlotGroup.ARMOR);
	}
}
