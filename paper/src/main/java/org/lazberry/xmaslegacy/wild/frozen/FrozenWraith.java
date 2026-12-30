package org.lazberry.xmaslegacy.wild.frozen;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.utils.ColorUtils;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Somebody who froze to death in the mist, with a splinter of Frozen's heart behind the ribs.
 * It comes closer while nobody looks, screams and claws when it is near, and hangs there with its heart bare when the claws miss.
 * The body is an unseen zombie; {@link FrozenWraiths} keeps and moves them.
 */
final class FrozenWraith {
	enum State { RISING, STALKING, CHARGING, EXPOSED }

	/** As long as the model's animations, in ticks. */
	static final int RISE = 32, CHARGE = 44, BARE = 48;
	private static final int LOCK = 13, DASH = 17, CLAW_1 = 22, CLAW_2 = 26, MISSED = 32; // moments of the charge
	private static final double HEALTH = 60, CLAW = 14; // the claw before difficulty and armour
	private static final int CHILL = 4; // for each of the two claws
	private static final double SEES = 48, LEAPS = 7.5, REACH = 2.6;
	private static final double IN_VIEW = Math.cos(Math.toRadians(45));
	private static final int ANGRY = 100; // hurt from afar it comes no matter who looks
	private static final int REST = 30, STUCK = 60, GIVE_UP = 200, HEARTBEAT = 30;

	private final FrozenWraiths wraiths;
	final Zombie mob;
	private State state = State.RISING;
	private int age, since, freeAt, angryUntil, lost;
	private boolean watched, striking, hit;
	private @Nullable Player target;
	private Vector way = new Vector();
	private double closest;

	private FrozenWraith(FrozenWraiths wraiths, Zombie mob) {
		this.wraiths = wraiths;
		this.mob = mob;
	}

	/** @return null when another plugin refused it */
	static @Nullable FrozenWraith rise(FrozenWraiths wraiths, Location at) {
		Zombie mob = FrozenFight.zombie(at, 1.3, z -> {
			FrozenFight.health(z, HEALTH);
			FrozenFight.set(z, Attribute.MOVEMENT_SPEED, 0.28);
			FrozenFight.set(z, Attribute.FOLLOW_RANGE, SEES);
			FrozenFight.set(z, Attribute.STEP_HEIGHT, 1.1);
			z.setAware(false);
			z.customName(ColorUtils.chat("&b서리 망령"));
		});
		if (mob == null) return null;
		Bukkit.getMobGoals().removeAllGoals(mob); // it walks only where stalk() sends it
		if (FrozenBoss.modelled()) FrozenModel.wear(mob, FrozenModel.WRAITH, "spawn");
		FrozenFight.sound(at, Sound.PARTICLE_SOUL_ESCAPE, 2, 0.5f);
		return new FrozenWraith(wraiths, mob);
	}

	State state() {
		return state;
	}

	boolean isWatched() {
		return watched;
	}

	boolean isStriking() {
		return striking;
	}

	/** @return false once it is gone */
	boolean tick() {
		if (!mob.isValid()) return false;
		age++;
		since++;
		if (age % 20 == 0 && wraiths.isUnwelcome(mob.getLocation())) {
			vanish();
			return false;
		}
		switch (state) {
			case RISING -> { if (since >= RISE) go(State.STALKING); }
			case STALKING -> {
				stalk();
				if (lost > GIVE_UP) {
					vanish();
					return false;
				}
			}
			case CHARGING -> charge();
			case EXPOSED -> {
				if (since % 4 == 0) mob.getWorld().spawnParticle(Particle.END_ROD, heart(), 2, 0.15, 0.2, 0.15, 0.02);
				if (since >= BARE) rest();
			}
		}
		if (age % 5 == 0) mob.getWorld().spawnParticle(Particle.SNOWFLAKE, mob.getLocation().add(0, 0.3, 0), 1, 0.4, 0.2, 0.4, 0.01);
		return true;
	}

	private void go(State next) {
		state = next;
		since = 0;
		boolean walks = next == State.STALKING;
		if (!walks) {
			mob.getPathfinder().stopPathfinding();
			look(false);
		}
		mob.setAware(walks);
		closest = Double.MAX_VALUE;
	}

	private void rest() {
		freeAt = age + REST;
		go(State.STALKING);
	}

	// --- nobody looks ----------------------------------------------------------------------------------------------------------------------------------

	private void stalk() {
		if (age % 3 == 0) {
			target = nearest();
			if (mob.getTarget() != target) mob.setTarget(target); // the server puts far monsters without one to sleep
			look(age >= angryUntil && isSeen(mob.getLocation()));
		}
		if (target == null || !FrozenSeal.stands(target)) {
			mob.getPathfinder().stopPathfinding();
			lost++;
			return;
		}
		Location to = target.getLocation();
		double away = to.distance(mob.getLocation());
		if (age % HEARTBEAT == 0 && away < 16) target.playSound(mob.getLocation(), Sound.ENTITY_WARDEN_HEARTBEAT, 0.8f, 1.2f);
		if (away <= LEAPS && age >= freeAt && mob.hasLineOfSight(target)) {
			lost = 0;
			go(State.CHARGING);
			hit = false;
			if (FrozenBoss.modelled()) FrozenModel.play(mob, FrozenModel.WRAITH, "charge");
			FrozenFight.sound(mob.getLocation(), Sound.ENTITY_GHAST_SCREAM, 1.6f, 0.55f);
			FrozenFight.sound(mob.getLocation(), Sound.ENTITY_FOX_SCREECH, 1.2f, 0.5f);
			return;
		}
		if (watched) {
			lost = 0;
			FrozenFight.face(mob, to, 6);
			return;
		}
		if (age % 5 != 0) return;
		if (away > 2.5) mob.getPathfinder().moveTo(target, 1);
		else mob.getPathfinder().stopPathfinding();
		if (away <= 2.5 || away < closest - 0.5) {
			closest = away;
			lost = 0;
		} else if ((lost += 5) >= STUCK) slip(to);
	}

	/** Water, ice or a cliff in the way, or they outran it: it comes out of the mist again, closer and where nobody looks. */
	private void slip(Location to) {
		var random = ThreadLocalRandom.current();
		Location spot = FrozenGround.spot(to, random.nextDouble(2 * Math.PI), random.nextDouble(12, 20));
		if (spot == null || wraiths.isUnwelcome(spot) || isSeen(spot)) return;
		mob.teleport(spot);
		closest = Double.MAX_VALUE;
		lost = 0;
		FrozenFight.sound(spot, Sound.PARTICLE_SOUL_ESCAPE, 2, 0.5f);
	}

	private void look(boolean seen) {
		if (watched == seen) return;
		watched = seen;
		if (seen) mob.getPathfinder().stopPathfinding();
		if (!FrozenBoss.modelled()) return;
		if (seen) FrozenModel.stance(mob, FrozenModel.WRAITH, "watched");
		else FrozenModel.endStance(mob, FrozenModel.WRAITH, "watched");
	}

	private static boolean isSeen(Location at) {
		Location middle = at.clone().add(0, 1.4, 0), eyes = at.clone().add(0, 2.2, 0);
		for (Player p : middle.getNearbyPlayers(SEES, FrozenSeal::stands)) {
			Location eye = p.getEyeLocation();
			if (inView(eye.getDirection(), middle.toVector().subtract(eye.toVector())) && p.hasLineOfSight(eyes)) return true;
		}
		return false;
	}

	/** About what a screen shows, and never something that stands in the player. */
	static boolean inView(Vector looks, Vector there) {
		return there.lengthSquared() < 1 || looks.dot(there.clone().normalize()) > IN_VIEW;
	}

	private @Nullable Player nearest() {
		Player best = null;
		double least = SEES * SEES;
		for (Player p : mob.getLocation().getNearbyPlayers(SEES, FrozenSeal::stands)) {
			double d = p.getLocation().distanceSquared(mob.getLocation());
			if (d < least) {
				least = d;
				best = p;
			}
		}
		return best;
	}

	// --- the scream ------------------------------------------------------------------------------------------------------------------------------------

	private void charge() {
		if (since <= LOCK && target != null && target.getWorld() == mob.getWorld()) { // afterwards it flies where they were
			FrozenFight.face(mob, target.getLocation(), 30);
			way = target.getLocation().toVector().subtract(mob.getLocation().toVector()).setY(0);
			double far = way.length();
			if (far > 0.01) way.multiply(Math.max(0, Math.min(far - 1, LEAPS)) / (CLAW_1 - DASH) / far);
		}
		if (since >= DASH && since < CLAW_1) mob.setVelocity(way.clone().setY(mob.getVelocity().getY()));
		if (since == CLAW_1) mob.setVelocity(new Vector(0, mob.getVelocity().getY(), 0));
		if (since == CLAW_1 || since == CLAW_2) claw();
		if (since == MISSED && !hit) {
			go(State.EXPOSED);
			if (FrozenBoss.modelled()) FrozenModel.play(mob, FrozenModel.WRAITH, "exposed");
			FrozenFight.sound(mob.getLocation(), Sound.BLOCK_GLASS_BREAK, 1.2f, 0.6f);
			FrozenFight.sound(mob.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 2, 0.8f);
		} else if (since >= CHARGE) rest();
	}

	/** Everybody in front of it. A shield or a party that takes the blow counts as a miss. */
	private void claw() {
		Location at = mob.getLocation();
		FrozenFight.sound(at, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1, 0.6f);
		Vector ahead = at.getDirection().setY(0);
		for (Player p : at.getNearbyPlayers(REACH + 1, FrozenSeal::stands)) {
			Vector to = p.getLocation().toVector().subtract(at.toVector());
			if (Math.abs(to.getY()) > 2.5 || to.setY(0).length() > REACH || to.length() > 0.7 && to.dot(ahead) < to.length() * 0.3) continue;
			double before = p.getHealth() + p.getAbsorptionAmount();
			p.setNoDamageTicks(0); // the second claw comes too soon after the first
			striking = true;
			try {
				p.damage(CLAW, DamageSource.builder(DamageType.MOB_ATTACK).withCausingEntity(mob).withDirectEntity(mob).build());
			} finally {
				striking = false;
			}
			if (p.getHealth() + p.getAbsorptionAmount() >= before) continue;
			hit = true;
			wraiths.chill(p, CHILL);
		}
	}

	// --- its own wounds --------------------------------------------------------------------------------------------------------------------------------

	void hurt() {
		if (state == State.STALKING) angryUntil = age + ANGRY;
		boolean bare = state == State.EXPOSED;
		FrozenFight.sound(mob.getLocation(), bare ? Sound.BLOCK_AMETHYST_CLUSTER_BREAK : Sound.ENTITY_STRAY_HURT, 1.2f, bare ? 0.7f : 0.5f);
		if (bare) mob.getWorld().spawnParticle(Particle.CRIT, heart(), 12, 0.2, 0.3, 0.2, 0.3);
	}

	/** The model without the mob plays the death. */
	void die() {
		if (FrozenBoss.modelled()) FrozenModel.die(mob, FrozenModel.WRAITH);
		FrozenFight.sound(mob.getLocation(), Sound.ENTITY_GHAST_DEATH, 0.8f, 0.5f);
		mob.getWorld().spawnParticle(Particle.SOUL, mob.getLocation().add(0, 1.4, 0), 10, 0.3, 0.6, 0.3, 0.03);
	}

	/** Blown away without dying. */
	void vanish() {
		Location middle = mob.getLocation().add(0, 1.4, 0);
		middle.getWorld().spawnParticle(Particle.WHITE_SMOKE, middle, 40, 0.35, 0.8, 0.35, 0.02);
		middle.getWorld().spawnParticle(Particle.SNOWFLAKE, middle, 25, 0.35, 0.8, 0.35, 0.05);
		mob.remove();
	}

	private @NotNull Location heart() {
		return mob.getLocation().add(0, 1.6, 0).add(mob.getLocation().getDirection().setY(0).multiply(0.4));
	}
}
