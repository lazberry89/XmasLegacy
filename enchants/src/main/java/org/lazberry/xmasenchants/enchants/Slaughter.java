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

/** Slaughter: axes only. A charged hit stops the target healing and slows it, once every 30 seconds. */
@SuppressWarnings("UnstableApiUsage")
public final class Slaughter implements XmasEnchants {
	private static final TypedKey<@NotNull Enchantment> KEY =
			EnchantmentKeys.create(Key.key("xmaslegacy", "slaughter"));

	@Override
	public TypedKey<@NotNull Enchantment> key() {
		return KEY;
	}

	@Override
	public void define(EnchantmentRegistryEntry.Builder b, RegistryComposeEvent<@NotNull Enchantment,
			EnchantmentRegistryEntry.@NotNull Builder> e) {
		b.description(ColorUtils.chat("도륙"))
				.supportedItems(e.getOrCreateTag(ItemTypeTagKeys.AXES))
				.weight(1)
				.maxLevel(1)
				.minimumCost(EnchantmentRegistryEntry.EnchantmentCost.of(25, 0))
				.maximumCost(EnchantmentRegistryEntry.EnchantmentCost.of(55, 0))
				.anvilCost(8)
				.activeSlots(EquipmentSlotGroup.MAINHAND);
	}
}
