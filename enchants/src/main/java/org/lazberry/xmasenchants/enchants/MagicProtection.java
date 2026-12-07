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

/**
 * Magic Protection: Fire Protection's numbers, against magic damage. Joins the vanilla armor exclusive set,
 * so it never sits next to Protection, Fire, Blast or Projectile Protection.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MagicProtection implements XmasEnchants {
	private static final TypedKey<@NotNull Enchantment> KEY =
			EnchantmentKeys.create(Key.key("xmaslegacy", "magic_protection"));

	@Override
	public TypedKey<@NotNull Enchantment> key() {
		return KEY;
	}

	@Override
	public void define(EnchantmentRegistryEntry.Builder b, RegistryComposeEvent<@NotNull Enchantment,
			EnchantmentRegistryEntry.@NotNull Builder> e) {
		b.description(ColorUtils.chat("마법으로부터 보호"))
				.supportedItems(e.getOrCreateTag(ItemTypeTagKeys.ENCHANTABLE_ARMOR))
				.weight(5)
				.maxLevel(4)
				.minimumCost(EnchantmentRegistryEntry.EnchantmentCost.of(10, 8))
				.maximumCost(EnchantmentRegistryEntry.EnchantmentCost.of(18, 8))
				.anvilCost(2)
				.activeSlots(EquipmentSlotGroup.ARMOR)
				.exclusiveWith(e.getOrCreateTag(EnchantmentTagKeys.EXCLUSIVE_SET_ARMOR));
	}

	@Override
	public Set<TagKey<@NotNull Enchantment>> tags() {
		return Set.of(EnchantmentTagKeys.IN_ENCHANTING_TABLE, EnchantmentTagKeys.EXCLUSIVE_SET_ARMOR);
	}
}
