package org.lazberry.xmaslegacy.enchant.listener.enchantments;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.key.Key;
import org.bukkit.damage.DamageType;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;

import java.util.Set;

/**
 * Magic Protection (xmaslegacy:magic_protection, registered by XmasEnchants): 2 protection points per level against
 * magic, like Fire Protection against fire. Vanilla still applies Protection's own points afterwards, so the extra cut
 * is scaled to keep the vanilla total within its 20-point (80%) cap.
 */
@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class MagicProtectionEnchantListener implements Listener {
	// Per instance, not static: the registry exists only on a running server, so tests can load this class.
	private final Enchantment magicProtection = RegistryAccess.registryAccess()
			.getRegistry(RegistryKey.ENCHANTMENT)
			.get(Key.key("xmaslegacy", "magic_protection"));

	// Poison, harming potions, evoker fangs, dragon breath. Bleed ticks are MAGIC too, but BleedingListener resets them.
	private final Set<DamageType> magic = Set.of(DamageType.MAGIC, DamageType.INDIRECT_MAGIC, DamageType.DRAGON_BREATH);

	@EventHandler(ignoreCancelled = true)
	public void reduce(EntityDamageEvent e) {
		if (magicProtection == null) return; // XmasEnchants is not installed
		if (!(e.getEntity() instanceof LivingEntity victim) || victim.getEquipment() == null) return;
		if (!magic.contains(e.getDamageSource().getDamageType())) return;

		int levels = 0, protection = 0;
		for (ItemStack armor : victim.getEquipment().getArmorContents()) {
			if (armor == null) continue;
			levels += armor.getEnchantmentLevel(magicProtection);
			protection += armor.getEnchantmentLevel(Enchantment.PROTECTION);
		}
		if (levels == 0) return;
		e.setDamage(e.getDamage() * multiplier(protection, levels));
	}

	/** What is left of the damage before vanilla takes its own Protection points off. */
	static double multiplier(int protectionLevels, int magicLevels) {
		int vanilla = Math.min(protectionLevels, 20);
		int total = Math.min(protectionLevels + magicLevels * 2, 20);
		return (1 - total * 0.04) / (1 - vanilla * 0.04);
	}
}
