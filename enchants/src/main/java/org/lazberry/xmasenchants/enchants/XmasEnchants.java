package org.lazberry.xmasenchants.enchants;

import io.papermc.paper.registry.TypedKey;
import io.papermc.paper.registry.data.EnchantmentRegistryEntry;
import io.papermc.paper.registry.event.RegistryComposeEvent;
import io.papermc.paper.registry.keys.tags.EnchantmentTagKeys;
import io.papermc.paper.registry.tag.TagKey;
import org.bukkit.enchantments.Enchantment;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

@SuppressWarnings("UnstableApiUsage")
public interface XmasEnchants {
	TypedKey<@NotNull Enchantment> key();

	void define(EnchantmentRegistryEntry.Builder b, RegistryComposeEvent<@NotNull Enchantment,
			EnchantmentRegistryEntry.@NotNull Builder> e);

	/** Enchantment tags this joins. Override only when it needs more than the enchanting table. */
	default Set<TagKey<@NotNull Enchantment>> tags() {
		return Set.of(EnchantmentTagKeys.IN_ENCHANTING_TABLE);
	}
}
