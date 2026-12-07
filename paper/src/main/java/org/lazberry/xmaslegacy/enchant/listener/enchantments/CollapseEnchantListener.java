package org.lazberry.xmaslegacy.enchant.listener.enchantments;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.Particle;
import org.bukkit.enchantments.Enchantment;
import io.papermc.paper.event.entity.EntityDamageItemEvent;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerItemBreakEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.utils.ServerUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Collapse (xmaslegacy:collapse, registered by XmasEnchants): when an armor piece carrying it breaks,
 * the wearer (player or mob) becomes invulnerable for a moment and an explosion goes off where they stand. Higher level, bigger both.
 */
@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class CollapseEnchantListener implements Listener {
	// Per instance, not static: the registry exists only on a running server.
	private final Enchantment collapse = RegistryAccess.registryAccess()
			.getRegistry(RegistryKey.ENCHANTMENT)
			.get(Key.key("xmaslegacy", "collapse"));

	private final Map<UUID, Integer> invulnerableUntil = new HashMap<>(); // wearer -> server tick

	@EventHandler
	public void onBreak(PlayerItemBreakEvent e) {
		collapse(e.getPlayer(), e.getBrokenItem());
	}

	/** Mobs have no break event: this is the hit that takes the last durability off their armor (vanilla wears mob armor only via Thorns). */
	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onMobArmorDamage(EntityDamageItemEvent e) {
		if (!(e.getEntity() instanceof LivingEntity wearer) || wearer instanceof Player || !(e.getItem().getItemMeta() instanceof Damageable meta)) return;
		int max = meta.hasMaxDamage() ? meta.getMaxDamage() : e.getItem().getType().getMaxDurability();
		if (max > 0 && meta.getDamage() + e.getDamage() >= max) collapse(wearer, e.getItem());
	}

	private void collapse(LivingEntity wearer, ItemStack broken) {
		if (collapse == null) return; // XmasEnchants is not installed
		int level = broken.getEnchantmentLevel(collapse);
		if (level <= 0) return;

		boolean strong = level >= 2;
		// Blocks break and fire spreads everywhere but the economy (main) server, where builds must stay safe.
		boolean wild = ServerUtils.getServerType(XmasLegacy.getInstance()) != ServerType.MAIN;
		var event = new CollapseEvent(wearer, broken, level, strong ? 4.0f : 3.0f, strong ? 40 : 20, wild, wild && strong);
		if (!event.callEvent()) return;

		// Invulnerable first, so the wearer's own explosion cannot hurt them.
		int now = Bukkit.getCurrentTick();
		invulnerableUntil.values().removeIf(until -> until < now); // dead mobs never take the hit that would clear them
		invulnerableUntil.put(wearer.getUniqueId(), now + event.getInvulnerableTicks());
		var loc = wearer.getLocation();
		wearer.getWorld().createExplosion(loc, event.getPower(), event.isSetFire(), event.isBreakBlocks(), wearer); // level 2 sets fire
		wearer.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, loc.add(0, 1, 0), 40, 0.4, 0.6, 0.4, 0.3);
	}

	@EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
	public void onDamage(EntityDamageEvent e) {
		Integer until = invulnerableUntil.get(e.getEntity().getUniqueId());
		if (until == null) return;
		if (Bukkit.getCurrentTick() > until) {
			invulnerableUntil.remove(e.getEntity().getUniqueId());
			return;
		}
		var cause = e.getCause();
		if (cause != EntityDamageEvent.DamageCause.VOID && cause != EntityDamageEvent.DamageCause.KILL) e.setCancelled(true);
	}

	@EventHandler
	public void onQuit(PlayerQuitEvent e) {
		invulnerableUntil.remove(e.getPlayer().getUniqueId());
	}
}
