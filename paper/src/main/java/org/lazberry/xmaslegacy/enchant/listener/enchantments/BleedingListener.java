package org.lazberry.xmaslegacy.enchant.listener.enchantments;

import com.destroystokyo.paper.event.player.PlayerAttackEntityCooldownResetEvent;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.key.Key;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.ComplexEntityPart;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.enchant.BleedingManager;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;

/** Bleeding (xmaslegacy:bleeding, registered by XmasEnchants): a fully charged melee hit starts a bleed. */
@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class BleedingListener implements Listener {
	private static final Enchantment BLEEDING = RegistryAccess.registryAccess()
			.getRegistry(RegistryKey.ENCHANTMENT)
			.get(Key.key("xmaslegacy", "bleeding"));

	private final BleedingManager bleedingManager;

	@Inject
	public BleedingListener(BleedingManager bleedingManager) {
		this.bleedingManager = bleedingManager;
	}

	@EventHandler
	public void rememberSwing(PlayerAttackEntityCooldownResetEvent e) {
		bleedingManager.rememberSwing(e.getPlayer(), e.getCooledAttackStrength());
	}

	@EventHandler
	public void forget(PlayerQuitEvent e) {
		bleedingManager.forget(e.getPlayer());
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void applyBleed(EntityDamageByEntityEvent e) {
		if (BLEEDING == null) return; // XmasEnchants is not installed
		if (e.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) return; // also skips bleed ticks (MAGIC)
		if (!(e.getDamager() instanceof LivingEntity attacker) || attacker.getEquipment() == null) return;
		// Only players have an attack cooldown; mobs always hit at full strength, like vanilla enchantments.
		if (attacker instanceof Player player && !bleedingManager.isCharged(player)) return;

		Entity hit = e.getEntity() instanceof ComplexEntityPart part ? part.getParent() : e.getEntity();
		if (!(hit instanceof LivingEntity victim)) return;

		int level = attacker.getEquipment().getItemInMainHand().getEnchantmentLevel(BLEEDING);
		if (level > 0) bleedingManager.bleed(victim, attacker, level);
	}

	/**
	 * Bleed ticks keep their own value: armor upgrades and
	 * Magic Protection scale hits earlier, and no protection enchantment (vanilla's MAGIC modifier) cuts them.
	 */
	@SuppressWarnings("deprecation") // DamageModifier is the only way to drop vanilla's enchantment protection
	@EventHandler(priority = EventPriority.HIGH) // before KnockoutListener asks whether it kills
	public void keepTickDamage(EntityDamageEvent e) {
		double dealing = bleedingManager.dealing();
		if (dealing < 0 || e.getCause() != EntityDamageEvent.DamageCause.MAGIC) return;
		e.setDamage(dealing);
		if (e.isApplicable(EntityDamageEvent.DamageModifier.MAGIC)) e.setDamage(EntityDamageEvent.DamageModifier.MAGIC, 0);
	}
}
