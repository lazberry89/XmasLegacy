package org.lazberry.xmaslegacy.enchant.listener.enchantments;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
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
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.enchant.BleedingManager;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.utils.Vignette;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Slaughter (xmaslegacy:slaughter, registered by XmasEnchants): a charged axe hit cleaves the target
 * (mob or player), stops it healing and slows it. A player's axe then goes on the vanilla 30s item cooldown; mobs have none.
 */
@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class SlaughterListener implements Listener {
	private static final Enchantment SLAUGHTER = RegistryAccess.registryAccess()
			.getRegistry(RegistryKey.ENCHANTMENT)
			.get(Key.key("xmaslegacy", "slaughter"));
	private static final int COOLDOWN_TICKS = 30 * 20;
	private static final long NO_HEAL_MS = 5_000;
	private static final PotionEffect SLOW = new PotionEffect(PotionEffectType.SLOWNESS, 60, 0);
	private static final Particle.DustOptions EDGE = new Particle.DustOptions(Color.fromRGB(255, 60, 60), 1.4f);
	private static final Particle.DustOptions TRAIL = new Particle.DustOptions(Color.fromRGB(110, 0, 15), 1.1f);
	private static final int ARC_POINTS = 18;
	private static final int ARC_TICKS = 3;

	private final XmasLegacy plugin;
	private final BleedingManager bleedingManager;
	/** Victim -> until when it cannot heal. */
	private final Map<UUID, Long> noHealUntil = new HashMap<>();

	@Inject
	public SlaughterListener(XmasLegacy plugin, BleedingManager bleedingManager) {
		this.plugin = plugin;
		this.bleedingManager = bleedingManager;
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void slaughter(EntityDamageByEntityEvent e) {
		if (SLAUGHTER == null) return; // XmasEnchants is not installed
		if (e.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) return;
		if (!(e.getDamager() instanceof LivingEntity attacker) || attacker.getEquipment() == null) return;
		ItemStack axe = attacker.getEquipment().getItemInMainHand();
		if (axe.getEnchantmentLevel(SLAUGHTER) <= 0) return;
		// Mobs have no item cooldown and always hit fully charged, so they trigger on every hit.
		if (attacker instanceof Player player) {
			if (player.hasCooldown(axe)) return;
			if (!bleedingManager.isCharged(player)) return; // BleedingListener records every player's swing strength
		}

		Entity hit = e.getEntity() instanceof ComplexEntityPart part ? part.getParent() : e.getEntity();
		if (!(hit instanceof LivingEntity victim)) return;

		long now = System.currentTimeMillis();
		noHealUntil.values().removeIf(t -> t <= now); // only a few targets are ever blocked at once
		noHealUntil.put(victim.getUniqueId(), now + NO_HEAL_MS);
		if (attacker instanceof Player player) player.setCooldown(axe, COOLDOWN_TICKS);
		victim.addPotionEffect(SLOW);
		cleave(attacker, victim);
		if (victim instanceof Player target) redScreen(target);
	}

	/** Red screen edge while the player cannot heal; a later Slaughter hit extends it. */
	private void redScreen(Player target) {
		Vignette.sendVignetteEffect(target);
		Bukkit.getScheduler().runTaskLater(plugin, () -> {
			Long until = noHealUntil.get(target.getUniqueId());
			if (target.isOnline() && (until == null || until <= System.currentTimeMillis() + 50))
				Vignette.clearVignette(target);
		}, NO_HEAL_MS / 50);
	}

	@EventHandler(ignoreCancelled = true)
	public void blockHealing(EntityRegainHealthEvent e) {
		Long until = noHealUntil.get(e.getEntity().getUniqueId());
		if (until != null && until > System.currentTimeMillis()) e.setCancelled(true);
	}

	/** A crescent swept across the victim over a few ticks, then the impact: blood, chips off the ground, a heavy chop. */
	private void cleave(LivingEntity attacker, LivingEntity victim) {
		Location center = victim.getLocation().add(0, victim.getHeight() * 0.55, 0);
		Vector aim = center.toVector().subtract(attacker.getEyeLocation().toVector()).setY(0);
		Vector toward = (aim.lengthSquared() < 1e-6 ? attacker.getLocation().getDirection().setY(0) : aim).normalize();
		Vector side = new Vector(-toward.getZ(), 0, toward.getX());
		double reach = Math.max(1.0, victim.getWidth() * 1.2);
		var world = victim.getWorld();

		world.playSound(center, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1f, 0.55f);
		for (int tick = 0; tick < ARC_TICKS; tick++) {
			int from = tick * ARC_POINTS / ARC_TICKS, to = (tick + 1) * ARC_POINTS / ARC_TICKS;
			Bukkit.getScheduler().runTaskLater(plugin, () -> {
				for (int i = from; i < to; i++) {
					double t = i / (double) (ARC_POINTS - 1) * 2 - 1; // -1 .. 1
					Location edge = center.clone()
							.add(side.clone().multiply(t * reach))
							.add(0, -t * reach * 0.7, 0)                         // high on one side, low on the other
							.add(toward.clone().multiply(-(1 - t * t) * 0.45)); // bow toward the attacker
					world.spawnParticle(Particle.DUST, edge, 2, 0.03, 0.03, 0.03, EDGE);
					world.spawnParticle(Particle.DUST, edge.add(toward.clone().multiply(0.15)).add(0, 0.08, 0),
							1, 0.04, 0.04, 0.04, TRAIL);
				}
			}, tick);
		}

		Bukkit.getScheduler().runTaskLater(plugin, () -> {
			world.spawnParticle(Particle.SWEEP_ATTACK, center, 2, 0.2, 0.1, 0.2);
			world.spawnParticle(Particle.BLOCK, center, 24, 0.25, 0.3, 0.25, 0.1, Material.REDSTONE_BLOCK.createBlockData());
			world.spawnParticle(Particle.CRIT, center, 14, 0.3, 0.3, 0.3, 0.35);
			var ground = victim.getLocation().subtract(0, 0.2, 0).getBlock();
			if (ground.getType().isSolid())
				world.spawnParticle(Particle.BLOCK, victim.getLocation().add(0, 0.1, 0), 14, 0.35, 0.05, 0.35, 0.1, ground.getBlockData());
			world.playSound(center, Sound.ENTITY_PLAYER_ATTACK_STRONG, 1f, 0.7f);
			world.playSound(center, Sound.ITEM_AXE_STRIP, 1f, 0.6f);
			world.playSound(center, Sound.ITEM_MACE_SMASH_GROUND, 0.5f, 0.8f);
		}, ARC_TICKS);
	}
}
