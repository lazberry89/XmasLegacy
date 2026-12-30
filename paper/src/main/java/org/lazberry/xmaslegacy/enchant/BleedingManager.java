package org.lazberry.xmaslegacy.enchant;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Runs the bleeds of the Bleeding enchantment: a bleeding target loses a share of its max health every second,
 * through armor. A bleeding target cannot be bled again until it ends.
 */
@Components.Exclude(type = ServerType.LOBBY)
public class BleedingManager implements Initiator {
	static final int[] TICKS = {3, 5, 7};
	static final double[] PERCENT = {0.03, 0.04, 0.05};
	static final double MIN_DAMAGE = 0.5;
	static final double BOSS_CAP = 3;
	private static final double BOSS_HEALTH = 500;
	private static final float CHARGED = 0.9f;
	private static final Set<EntityType> BOSSES = Set.of(EntityType.ENDER_DRAGON, EntityType.WITHER, EntityType.WARDEN, EntityType.ELDER_GUARDIAN);
	private static final Particle.DustOptions BLOOD = new Particle.DustOptions(Color.fromRGB(150, 0, 0), 1.1f);

	private final XmasLegacy plugin;
	/** By victim. */
	private final Map<UUID, Bleed> bleeds = new HashMap<>();
	/** The attack strength of each player's latest swing: vanilla resets it before the damage event fires. */
	private final Map<UUID, Float> swingStrength = new HashMap<>();
	private BukkitTask task;
	/** The bleed tick being dealt right now, or -1. */
	private double dealing = -1;

	private static final class Bleed {
		final UUID attacker;
		final int level;
		int remaining;

		Bleed(UUID attacker, int level) {
			this.attacker = attacker;
			this.level = level;
			this.remaining = TICKS[level - 1];
		}
	}

	@Inject
	public BleedingManager(XmasLegacy plugin) {
		this.plugin = plugin;
	}

	@Override
	public void init() {
		task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
	}

	@Override
	public void close() {
		if (task != null) task.cancel();
		bleeds.clear();
	}

	public void rememberSwing(Player player, float strength) {
		swingStrength.put(player.getUniqueId(), strength);
	}

	public void forget(Player player) {
		swingStrength.remove(player.getUniqueId());
	}

	public boolean isCharged(Player player) {
		return swingStrength.getOrDefault(player.getUniqueId(), 0f) >= CHARGED;
	}

	/** Starts a bleed unless the victim is already bleeding: a running bleed is never refreshed or replaced. */
	public void bleed(LivingEntity victim, LivingEntity attacker, int level) {
		bleeds.putIfAbsent(victim.getUniqueId(), new Bleed(attacker.getUniqueId(), Math.min(level, TICKS.length)));
	}

	/** The bleed tick being dealt right now, or -1 when none is. */
	public double dealing() {
		return dealing;
	}

	private void tick() {
		var it = bleeds.entrySet().iterator();
		while (it.hasNext()) {
			var entry = it.next();
			Bleed bleed = entry.getValue();
			if (!(Bukkit.getEntity(entry.getKey()) instanceof LivingEntity victim) || !victim.isValid() || victim.isDead()) {
				it.remove();
				continue;
			}

			hurt(victim, bleed);
			if (--bleed.remaining <= 0) it.remove();
		}
	}

	private void hurt(LivingEntity victim, Bleed bleed) {
		boolean pvp = victim instanceof Player;
		var maxHealth = victim.getAttribute(Attribute.MAX_HEALTH);
		double max = maxHealth == null ? victim.getHealth() : maxHealth.getValue();
		double amount = damage(victim.getHealth(), max, bleed.level, pvp, isBoss(victim.getType(), max));
		if (amount <= 0) return;

		LivingEntity attacker = Bukkit.getEntity(bleed.attacker) instanceof LivingEntity living ? living : null;
		DamageSource.Builder source = DamageSource.builder(DamageType.MAGIC); // magic ignores armor points
		if (attacker != null) source.withCausingEntity(attacker).withDirectEntity(attacker);

		// Bleed ticks must neither be eaten by nor eat the hit invulnerability of real attacks, nor knock back.
		int invulnerable = victim.getNoDamageTicks();
		var velocity = victim.getVelocity();
		victim.setNoDamageTicks(0);
		dealing = amount;
		try {
			victim.damage(amount, source.build());
		} finally {
			dealing = -1;
		}
		victim.setNoDamageTicks(invulnerable);
		victim.setVelocity(velocity);

		victim.getWorld().spawnParticle(Particle.DUST, victim.getLocation().add(0, victim.getHeight() * 0.6, 0),
				8, 0.25, 0.3, 0.25, BLOOD);
		victim.getWorld().playSound(victim.getLocation(), Sound.BLOCK_POINTED_DRIPSTONE_DRIP_LAVA, 0.6f, 0.7f);
	}

	/** By health too: Frozen is a zombie to the server, and a share of his 1000 health killed him in seconds. */
	static boolean isBoss(EntityType type, double maxHealth) {
		return BOSSES.contains(type) || maxHealth >= BOSS_HEALTH;
	}

	/** Damage of one bleed tick, a share of max health. Players take half and are never brought below 1 health by bleeding. */
	static double damage(double health, double maxHealth, int level, boolean pvp, boolean boss) {
		double amount = Math.max(MIN_DAMAGE, maxHealth * PERCENT[level - 1] * (pvp ? 0.5 : 1));
		if (boss) amount = Math.min(amount, BOSS_CAP);
		if (pvp) amount = Math.min(amount, health - 1);
		return amount;
	}
}
