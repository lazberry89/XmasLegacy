package org.lazberry.xmasenchants.enchants;

import io.papermc.paper.registry.TypedKey;
import io.papermc.paper.registry.data.EnchantmentRegistryEntry;
import io.papermc.paper.registry.event.RegistryComposeEvent;
import io.papermc.paper.registry.keys.EnchantmentKeys;
import io.papermc.paper.registry.keys.tags.EnchantmentTagKeys;
import io.papermc.paper.registry.keys.tags.ItemTypeTagKeys;
import io.papermc.paper.registry.tag.TagKey;
import net.kyori.adventure.key.Key;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.utils.ColorUtils;

import java.util.Set;

/** Collapse: when the armor piece breaks, its wearer is briefly invulnerable and explodes. Very rare, like Warmth.
 * A curse (red name, a grindstone can't remove it) that still shows up in the enchanting table. */
@SuppressWarnings("UnstableApiUsage")
public final class Collapse implements XmasEnchants {
	private static final TypedKey<@NotNull Enchantment> KEY =
			EnchantmentKeys.create(Key.key("xmaslegacy", "collapse"));

	@Override
	public TypedKey<@NotNull Enchantment> key() {
		return KEY;
	}

	@Override
	public void define(EnchantmentRegistryEntry.Builder b, RegistryComposeEvent<@NotNull Enchantment,
			EnchantmentRegistryEntry.@NotNull Builder> e) {
		b.description(ColorUtils.chat("붕괴"))
				.supportedItems(e.getOrCreateTag(ItemTypeTagKeys.ENCHANTABLE_ARMOR))
				.weight(1)
				.maxLevel(2)
				.minimumCost(EnchantmentRegistryEntry.EnchantmentCost.of(25, 10))
				.maximumCost(EnchantmentRegistryEntry.EnchantmentCost.of(55, 10))
				.anvilCost(8)
				.activeSlots(EquipmentSlotGroup.ARMOR);
	}

	@Override
	public Set<TagKey<@NotNull Enchantment>> tags() {
		return Set.of(EnchantmentTagKeys.IN_ENCHANTING_TABLE, EnchantmentTagKeys.CURSE);
	}
}
