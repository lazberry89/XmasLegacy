package org.lazberry.xmaslegacy.wild.frozen;

import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.enchant.listener.enchantments.SlaughterListener;
import org.lazberry.xmaslegacy.icing.FrostCurse;
import org.lazberry.xmaslegacy.utils.BarCreator;
import org.lazberry.xmaslegacy.utils.ColorUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * One fight against Frozen, from the circle on the ground to the last of his dust. A silent zombie carries the hitbox and finds the way;
 * looks come from {@link FrozenModel}, everything he does from here. Nothing of it is saved: an unloaded chunk ends the fight.
 */
final class FrozenFight {
	enum Phase { RITUAL, RISING, GUARD, WAKING, KING, CHANGING, ICE, OVER }

	private static final double BODY_HEALTH = 1000, ICE_HEALTH = 900; // meant for four, however many come; the server allows 1024
	private static final double WARRIOR_HEALTH = 90;
	private static final int WARRIORS = 7;
	// What players take is half of these + 1 on easy, and 1.5 times on hard; then their armour comes off.
	// On hard, as wild is set, a full +10 netherite set (75 health) loses 14.5 to a swing, both rakes together too, and 40 to a slam. FrozenDamageTest keeps that.
	static final double CUT = 133, SLAM = 227, RAKE = 92, POUND = 227;
	private static final double WARRIOR_CUT = 40;
	static final double ICICLE = 22.5, BEAM = 18; // magic: armour does not help, Protection and Magic Protection do
	private static final int CHILL = 5, BEAM_CHILL = 8, WARRIOR_CHILL = 4;
	static final float LOOK_UP = -40; // about where his face is from in front of him
	static final int SHIELD_WEAR = 40; // of 336 for one of his blows, or two would break it
	private static final double SHARE = 50; // of his 1900: one blow of a second account earns nothing

	private static final int NEAR = 48; // who is in the fight
	private static final int GIVE_UP = 20 * 45; // nobody left there
	private static final double START_REACH = 5.2, BEAM_FROM = 7, BEAM_LENGTH = 28;
	private static final int REST = 14; // between two moves
	private static final int BEAM_EVERY = 20 * 9, SLAM_EVERY = 20 * 4; // and up to as much again by chance
	private static final int AFTER_HIT = 8; // from a blow to the next move of the same chain, instead of the whole recovery
	private static final int IMPATIENT = 20 * 7, IMPATIENT_ICE = 20 * 5; // nobody in reach for so long: he comes to them
	static final float SLOW = 0.8f, FAST = 1.25f; // the same move late or early: watch it, do not count. Drawn by tempo.py as _slow and _fast
	private static final float[] PACES = {SLOW, 1, FAST};
	private static final int BEAM_LOCK = 8; // his palm stands still so long before he shoots
	private static final double BEAM_CHASE = 0.24, BEAM_CHASE_ICE = 0.27; // blocks a tick: a walking player makes 0.22, a sprinting one 0.28
	static final int WAVE = 10; // between two icicles for the same player
	private static final int ICICLES_GUARD = 20 * 6, ICICLES_KING = 20 * 9, ICICLES_ICE = 20 * 6;
	static final int WARN = 22, FALL = 7; // from the circle to the icicle, and from the sky to the ground
	private static final int STUCK = 20 * 5;
	private static final int REVEAL = 20 * 60; // warriors still hiding then start to glow

	// Lengths and moments in ticks of the animations written by design/mobs/frozen
	static final int CIRCLE = 60, RISE = 132, AWAKEN = 52, CHANGE = 104, DEATH = 124;
	static final int CUT_LASTS = 36, SLAM_LASTS = 48, BEAM_LASTS = 84, ICICLE_LASTS = 56, RAKE_LASTS = 32, POUND_LASTS = 44;
	static final int WARRIOR_RISE = 48, WARRIOR_ATTACK = 24, WARRIOR_DEATH = 44;
	private static final int RIGHT_HAND = 18, LEFT_HAND = 31, HEAD = 44, KNEE = 65, ROAR = 96, PLANT = 121;
	private static final int CUT_HIT = 19, SLAM_HIT = 23, BEAM_AIM = 9, BEAM_FIRE = 41, BEAM_END = 69, ICICLE_CALL = 10, RAKE_1 = 10, RAKE_2 = 19, POUND_HIT = 21;
	private static final int CHANGE_BURST = 52, CHANGE_ROAR = 76, WARRIOR_HIT = 11;

	private final FrozenBoss boss;
	private final Location home;
	private final Set<UUID> party; // of the one who called him: nobody else may fight
	private List<String> names = List.of(); // of those sealed in
	private final BarCreator bar = BarCreator.create(ColorUtils.chat("&b프로즌"), BossBar.Color.BLUE);
	private final Map<UUID, Warrior> warriors = new HashMap<>();
	private final Map<UUID, Double> fighters = new HashMap<>(); // and what they took from him
	private final Set<UUID> watching = new HashSet<>();
	private final List<Later> later = new ArrayList<>();
	private final List<Runnable> circles = new ArrayList<>();
	private final List<FrozenModel.Piece> beam = new ArrayList<>();

	private Phase phase = Phase.RITUAL;
	private @Nullable Zombie mob;
	private @Nullable Runnable bigCircle;
	private @Nullable FrozenSeal seal;
	private int age, since, alone, icicles, free, beamAt, slamAt, stuck, told, links, closeAt;
	private float pace = 1;
	private @Nullable String move;
	private boolean striking;
	private @Nullable Vector aim;
	private Location last;

	private record Later(int at, Runnable run) {}

	private static final class Warrior {
		private final Zombie mob;
		private int busyUntil;

		private Warrior(Zombie mob, int busyUntil) {
			this.mob = mob;
			this.busyUntil = busyUntil;
		}
	}

	FrozenFight(FrozenBoss boss, Location home, Set<UUID> party) {
		this.boss = boss;
		this.party = party;
		this.home = home.clone();
		this.home.setPitch(0);
		this.last = home;
		if (FrozenBoss.modelled()) bigCircle = FrozenModel.circle(home, 4);
		sound(home, Sound.BLOCK_BEACON_ACTIVATE, 2, 0.5f);
		sound(home, Sound.ENTITY_WARDEN_NEARBY_CLOSEST, 2, 0.6f);
	}

	// --- what others ask ---------------------------------------------------------------------------------------------------------------------------

	Location home() {
		return home;
	}

	Phase phase() {
		return phase;
	}

	@Nullable Zombie mob() {
		return mob;
	}

	int warriorsLeft() {
		return warriors.size();
	}

	boolean isBoss(Entity entity) {
		return mob != null && mob.getUniqueId().equals(entity.getUniqueId());
	}

	boolean isWarrior(Entity entity) {
		return warriors.containsKey(entity.getUniqueId());
	}

	/** @return false for the zombie's own bites: only the blows of the animations count */
	boolean isStriking() {
		return striking;
	}

	boolean canBeHurt() {
		return phase == Phase.KING || phase == Phase.ICE;
	}

	/** Everyone who was sealed in with him, also who fell or left since. */
	List<String> names() {
		return names;
	}

	/** Everyone who hurt him and is still online. */
	Collection<Player> fighters() {
		return fighters.entrySet().stream().filter(f -> f.getValue() >= SHARE).map(f -> Bukkit.getPlayer(f.getKey())).filter(p -> p != null && p.isOnline()).toList();
	}

	// --- time ----------------------------------------------------------------------------------------------------------------------------------------

	/** @return false once it is over */
	boolean tick() {
		age++;
		since++;
		for (Later l : List.copyOf(later)) {
			if (l.at > age || !later.remove(l)) continue; // not there any more: an earlier one ended the fight
			l.run.run();
			if (phase == Phase.OVER && later.isEmpty()) return false;
		}
		if (phase == Phase.OVER) return !later.isEmpty();
		if (phase == Phase.RITUAL) {
			ritual();
			return true;
		}
		if (mob == null || !mob.isValid()) {
			end();
			return false;
		}
		if (seal == null) { // as soon as there is somebody to hold
			List<Player> inside = home.getWorld().getPlayers().stream().filter(p -> FrozenSeal.stands(p) && ring(p.getLocation())).toList();
			List<Player> seated = inside.stream().filter(this::fights).toList();
			if (!seated.isEmpty()) {
				seal = new FrozenSeal(home, seated); // puts everybody else out
				names = seated.stream().map(Player::getName).toList();
				seated.forEach(p -> p.sendActionBar(ColorUtils.chat("&b봉인되었습니다. 싸움이 끝날 때까지 나갈 수 없습니다.")));
				inside.stream().filter(p -> !seated.contains(p)).forEach(p -> p.sendMessage(ColorUtils.chat("&b프로즌을 소환한 사람의 파티가 아니어서 봉인 밖으로 밀려났습니다.")));
			}
		} else {
			seal.tick();
			if (seal.isLost()) {
				lose();
				return true;
			}
			if (!ring(mob.getLocation())) mob.teleport(home);
		}
		if (age % 10 == 0 && !look()) return false;
		switch (phase) {
			case RISING -> rising();
			case GUARD -> guard();
			case WAKING -> { if (since >= AWAKEN) go(Phase.KING); }
			case KING, ICE -> hunt();
			case CHANGING -> changing();
			default -> {}
		}
		if (phase != Phase.RISING && age % 3 == 0) cold();
		warriors.values().removeIf(w -> !w.mob.isValid());
		for (Warrior w : warriors.values()) march(w);
		return true;
	}

	private void go(Phase next) {
		phase = next;
		since = 0;
		free = age + REST;
		closeAt = age;
		links = 0;
		if (next == Phase.KING || next == Phase.ICE) mob.setAware(true);
	}

	private void later(int ticks, Runnable run) {
		later.add(new Later(age + ticks, run));
	}

	/** Runs in the middle of a move, unless he has died or changed since. */
	private void inMove(int ticks, Runnable run) {
		Phase now = phase;
		later(ticks, () -> { if (phase == now) run.run(); });
	}

	/** Who is here: the bar, and an end when everybody is gone. @return false when it ended */
	private boolean look() {
		List<Player> here = players(NEAR);
		alone = here.isEmpty() ? alone + 10 : 0;
		if (alone >= GIVE_UP) {
			burst(mob.getLocation(), 80, 2);
			end();
			return false;
		}
		Set<UUID> now = new HashSet<>();
		for (Player p : home.getWorld().getPlayers())
			if (p.getLocation().distanceSquared(mob.getLocation()) < NEAR * NEAR) {
				now.add(p.getUniqueId());
				bar.addPlayer(p);
			}
		for (UUID id : watching) if (!now.contains(id)) bar.removePlayer(Bukkit.getPlayer(id));
		watching.clear();
		watching.addAll(now);
		bar();
		return true;
	}

	private void bar() {
		if (phase == Phase.GUARD) bar.setTitle(ColorUtils.chat("&b프로즌 &7- 남은 얼음전사 &f" + warriors.size())).setProgress(warriors.size(), WARRIORS);
		else {
			boolean ice = phase == Phase.ICE || phase == Phase.CHANGING;
			AttributeInstance max = mob.getAttribute(Attribute.MAX_HEALTH);
			bar.setTitle(ColorUtils.chat(ice ? "&b&l빙결화된 프로즌" : "&3&l프로즌")).setColor(ice ? BossBar.Color.WHITE : BossBar.Color.BLUE);
			if (max != null) bar.setProgress((float) (mob.getHealth() / max.getValue()));
		}
	}

	// --- arrival -------------------------------------------------------------------------------------------------------------------------------------

	private void ritual() {
		double turn = age * 0.22, wide = 7.5 * (1 - since / (CIRCLE * 1.3));
		for (int i = 0; i < 3; i++) {
			double a = turn + i * 2 * Math.PI / 3;
			home.getWorld().spawnParticle(Particle.SNOWFLAKE, home.clone().add(Math.cos(a) * wide, 0.3 + since * 0.03, Math.sin(a) * wide), 3, 0.1, 0.1, 0.1, 0.02);
			home.getWorld().spawnParticle(Particle.END_ROD, home.clone().add(Math.cos(-a) * wide, 0.2, Math.sin(-a) * wide), 1, 0, 0, 0, 0.02);
		}
		if (since % 20 == 0) sound(home, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 2, 0.5f + since / 100f);
		for (double a = turn / 9; a < 2 * Math.PI + turn / 9; a += 0.2) // where the wall will stand
			home.getWorld().spawnParticle(Particle.SNOWFLAKE, home.clone().add(Math.cos(a) * FrozenSeal.RADIUS, 0.3, Math.sin(a) * FrozenSeal.RADIUS), 1, 0, 0.4, 0, 0.01);
		if (since % 10 == 1) playersAt(home, NEAR, FrozenSeal::stands).forEach(p -> p.sendActionBar(ColorUtils.chat(party.contains(p.getUniqueId()) ? "&b눈보라 고리 안이 곧 봉인됩니다. 안에 있어야 참가할 수 있습니다." : "&b곧 봉인됩니다. 소환한 사람의 파티만 참가할 수 있습니다.")));
		if (since < CIRCLE) return;
		mob = zombie(home, 2.8, z -> {
			z.setCollidable(false); // or his own warriors push him around
			set(z, Attribute.STEP_HEIGHT, 1.6);
			set(z, Attribute.KNOCKBACK_RESISTANCE, 1);
			set(z, Attribute.FOLLOW_RANGE, NEAR);
			set(z, Attribute.MOVEMENT_SPEED, 0.21);
			health(z, BODY_HEALTH);
			z.setAware(false); // stands still but still falls
			z.customName(ColorUtils.chat("&3프로즌"));
			z.addScoreboardTag(FrozenBoss.TAG);
		});
		if (mob == null) { // another plugin refused it
			end();
			return;
		}
		if (FrozenBoss.modelled()) {
			FrozenModel.wear(mob, FrozenModel.BODY, "arrive");
			FrozenModel.stance(mob, FrozenModel.BODY, "guard");
		}
		phase = Phase.RISING;
		since = 0;
	}

	private void rising() {
		if (since == RIGHT_HAND || since == LEFT_HAND) {
			Location at = beside(since == RIGHT_HAND ? 1.7 : -1.7, 0.1, 1.4);
			ground(at, 60, 0.5);
			sound(at, Sound.ENTITY_IRON_GOLEM_ATTACK, 1.6f, 0.5f);
			sound(at, Sound.BLOCK_GLASS_BREAK, 1, 0.5f);
		}
		if (since > HEAD && since < KNEE && since % 3 == 0) {
			ground(beside(0, 0.1, 0.4), 50, 1.3);
			sound(home, Sound.BLOCK_GRAVEL_BREAK, 1.4f, 0.5f);
		}
		if (since == KNEE) sound(home, Sound.ENTITY_WARDEN_STEP, 2, 0.5f);
		if (since == ROAR) roar(0.6f);
		if (since == ROAR + 6) sound(home, Sound.BLOCK_AMETHYST_CLUSTER_PLACE, 2, 0.5f);
		if (since == PLANT) {
			Location at = beside(0, 0.1, 1.7);
			ground(at, 60, 0.6);
			sound(at, Sound.BLOCK_ANVIL_LAND, 1.4f, 0.5f);
			call();
		}
		if (since < RISE) return;
		if (bigCircle != null) bigCircle.run();
		bigCircle = null;
		icicles = age + 60;
		go(Phase.GUARD);
	}

	private void roar(float pitch) {
		Location at = mob.getLocation();
		sound(at, Sound.ENTITY_WARDEN_ROAR, 3, pitch);
		sound(at, Sound.ENTITY_ENDER_DRAGON_GROWL, 1.5f, 0.6f);
		burst(at, 120, 2.5);
		at.getWorld().spawnParticle(Particle.SONIC_BOOM, at.clone().add(0, 4.5, 0), 1);
		for (Player p : players(7)) push(p, 1.3, 0.45);
	}

	/** His dead come out of circles around him. */
	private void call() {
		double turn = ThreadLocalRandom.current().nextDouble(Math.PI);
		for (int i = 0; i < WARRIORS; i++) {
			double a = turn + i * 2 * Math.PI / WARRIORS;
			Location at = FrozenGround.near(home.clone().add(Math.cos(a) * 7, 0, Math.sin(a) * 7), 5);
			if (at == null) at = home.clone();
			at.setDirection(at.toVector().subtract(home.toVector()).setY(0).add(new Vector(1e-4, 0, 0)));
			Location spot = at;
			Runnable close = FrozenBoss.modelled() ? FrozenModel.circle(spot, 0.6f) : () -> {};
			circles.add(close);
			later(12 + i * 4, () -> raise(spot));
			later(12 + i * 4 + WARRIOR_RISE, () -> { if (circles.remove(close)) close.run(); });
		}
	}

	private void raise(Location at) {
		Zombie z = zombie(at, 1.15, w -> {
			health(w, WARRIOR_HEALTH);
			set(w, Attribute.MOVEMENT_SPEED, 0.26);
			set(w, Attribute.KNOCKBACK_RESISTANCE, 0.3);
			set(w, Attribute.FOLLOW_RANGE, NEAR);
			w.setAware(false);
			w.customName(ColorUtils.chat("&b얼음전사"));
		});
		if (z == null) return;
		warriors.put(z.getUniqueId(), new Warrior(z, age + WARRIOR_RISE));
		if (FrozenBoss.modelled()) FrozenModel.wear(z, FrozenModel.WARRIOR, "spawn");
		ground(at, 30, 0.5);
		sound(at, Sound.BLOCK_GLASS_BREAK, 1, 0.6f);
		sound(at, Sound.ENTITY_SKELETON_AMBIENT, 1, 0.5f);
	}

	static @Nullable Zombie zombie(Location at, double scale, Consumer<Zombie> more) {
		Zombie mob = at.getWorld().spawn(at, Zombie.class, false, z -> { // false: no baby, no chicken, no random gear
			z.setPersistent(false);
			z.setBodyYaw(at.getYaw()); // or every body starts facing south
			z.setSilent(true);
			z.setCanBreakDoors(false);
			z.setCanPickupItems(false);
			z.setRemoveWhenFarAway(false);
			z.getEquipment().clear();
			set(z, Attribute.SCALE, scale);
			set(z, Attribute.ARMOR, 0);
			set(z, Attribute.SPAWN_REINFORCEMENTS, 0);
			more.accept(z);
		});
		return mob.isValid() ? mob : null;
	}

	static void health(Zombie z, double health) {
		set(z, Attribute.MAX_HEALTH, health);
		z.setHealth(health);
	}

	static void set(Zombie mob, Attribute attribute, double value) {
		AttributeInstance instance = mob.getAttribute(attribute);
		if (instance != null) instance.setBaseValue(value);
	}

	// --- the guard: he stands and calls icicles until his warriors are dead ----------------------------------------------------------------------------

	private void guard() {
		if (warriors.isEmpty() && since > WARRIORS * 4) { // the last of them has come out by then
			if (FrozenBoss.modelled()) {
				FrozenModel.endStance(mob, FrozenModel.BODY, "guard");
				FrozenModel.play(mob, FrozenModel.BODY, "awaken");
			}
			go(Phase.WAKING);
			inMove(9, () -> ground(beside(0, 0.1, 1.7), 60, 0.6));
			inMove(16, () -> roar(0.7f));
			beamAt = age + AWAKEN + 60;
			slamAt = age + AWAKEN + 40;
			icicles = age + AWAKEN + ICICLES_KING;
			return;
		}
		Player near = nearest(NEAR);
		if (near != null) turn(near.getLocation(), 2.5f);
		if (since == REVEAL) warriors.values().forEach(w -> w.mob.setGlowing(true));
		if (age < icicles || near == null) return;
		icicles = age + ICICLES_GUARD;
		if (FrozenBoss.modelled()) FrozenModel.play(mob, FrozenModel.BODY, "icicle");
		sound(mob.getLocation(), Sound.ENTITY_EVOKER_PREPARE_SUMMON, 2, 0.6f);
		inMove(ICICLE_CALL, () -> icicles(3, 2));
	}

	void shielded(@NotNull Player by) {
		sound(mob.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_HIT, 1, 0.5f);
		mob.getWorld().spawnParticle(Particle.SNOWFLAKE, by.getEyeLocation().add(by.getEyeLocation().getDirection().multiply(2)), 6, 0.2, 0.2, 0.2, 0.05);
		if (phase != Phase.GUARD || age - told < 30) return;
		told = age;
		by.sendActionBar(ColorUtils.chat("&b얼음전사가 살아 있는 동안 프로즌은 다치지 않습니다."));
	}

	/** One under every player, the next ones where he is running to, and some around the king so that standing still elsewhere is not safe either. */
	private void icicles(int more, int waves) {
		for (Player p : players(NEAR)) {
			icicle(p.getLocation());
			hunted(p, p.getLocation(), waves - 1);
		}
		var random = ThreadLocalRandom.current();
		for (int i = 0; i < more; i++) {
			double a = random.nextDouble(2 * Math.PI), d = random.nextDouble(4, 12);
			icicle(mob.getLocation().add(Math.cos(a) * d, 0, Math.sin(a) * d));
		}
	}

	private void hunted(Player p, Location before, int waves) {
		if (waves > 0) inMove(WAVE, () -> {
			Location now = p.getLocation();
			if (!fights(p) || now.getWorld() != before.getWorld()) return;
			icicle(now.clone().add(ahead(before.toVector(), now.toVector())));
			hunted(p, now, waves - 1);
		});
	}

	/** How far somebody who went this way in one wave gets until the icicle is down. */
	static Vector ahead(Vector before, Vector now) {
		Vector way = now.clone().subtract(before).setY(0).multiply((WARN + FALL) / (double) WAVE);
		return way.length() > 10 ? way.normalize().multiply(10) : way; // thrown or teleported
	}

	private void icicle(Location near) {
		Location at = FrozenGround.near(near, 8);
		if (at == null) return;
		at.setYaw(ThreadLocalRandom.current().nextFloat() * 360);
		at.setPitch(0);
		Runnable close = FrozenBoss.modelled() ? FrozenModel.circle(at, 0.9f) : () -> {};
		circles.add(close);
		sound(at, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, 0.6f);
		later(WARN, () -> {
			if (FrozenBoss.modelled()) FrozenModel.once(at, FrozenModel.ICICLE, "fall", 1);
			sound(at, Sound.ENTITY_BREEZE_SHOOT, 1, 0.6f);
		});
		later(WARN + FALL, () -> {
			if (circles.remove(close)) close.run();
			burst(at, 40, 0.8);
			sound(at, Sound.BLOCK_GLASS_BREAK, 1.6f, 0.5f);
			sound(at, Sound.ITEM_TRIDENT_HIT_GROUND, 1.6f, 0.5f);
			if (mob == null || !mob.isValid()) return;
			for (Player p : playersAt(at, 1.9)) if (Math.abs(p.getLocation().getY() - at.getY()) < 3) hit(mob, p, ICICLE, DamageType.MAGIC, CHILL);
		});
	}

	// --- warriors --------------------------------------------------------------------------------------------------------------------------------------

	private void march(Warrior w) {
		if (age < w.busyUntil) return;
		if (!w.mob.isAware()) w.mob.setAware(true);
		if (age % 20 == 0) {
			if (!ring(w.mob.getLocation())) w.mob.teleport(home); // or the king waits for it forever
			w.mob.setTarget(nearestTo(w.mob.getLocation(), NEAR));
		}
		if (!(w.mob.getTarget() instanceof Player target) || !fights(target) || !reaches(w.mob, target, 1.7)) return;
		w.busyUntil = age + WARRIOR_ATTACK + 8;
		w.mob.setAware(false);
		face(w.mob, target.getLocation(), 360);
		if (FrozenBoss.modelled()) FrozenModel.play(w.mob, FrozenModel.WARRIOR, "attack");
		later(WARRIOR_HIT, () -> {
			if (!w.mob.isValid()) return;
			sound(w.mob.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1, 0.7f);
			if (fights(target) && reaches(w.mob, target, 2.6)) hit(w.mob, target, WARRIOR_CUT, DamageType.MOB_ATTACK, WARRIOR_CHILL);
		});
	}

	void warriorDied(@NotNull Zombie dead) {
		warriors.remove(dead.getUniqueId());
		if (FrozenBoss.modelled()) FrozenModel.die(dead, FrozenModel.WARRIOR);
		Location at = dead.getLocation();
		sound(at, Sound.ENTITY_SKELETON_DEATH, 1, 0.5f);
		later(19, () -> {
			burst(at, 25, 0.6);
			sound(at, Sound.BLOCK_GLASS_BREAK, 1, 0.7f);
		});
		if (mob != null && mob.isValid()) bar();
	}

	// --- the hunt --------------------------------------------------------------------------------------------------------------------------------------

	private void hunt() {
		boolean ice = phase == Phase.ICE;
		if (age >= icicles) {
			icicles = age + (ice ? ICICLES_ICE : ICICLES_KING);
			icicles(ice ? 5 : 2, ice ? 3 : 2);
		}
		if (age < free) return;
		if (!mob.isAware()) mob.setAware(true);
		Player target = nearest(NEAR);
		if (target == null) return;
		if (age % 10 == 0) {
			mob.setTarget(target);
			steps(ice);
		}
		if (links == 0 && age >= beamAt) { // not only at the nearest: archers behind a fighter are not safe
			List<Player> far = new ArrayList<>(players(BEAM_LENGTH - 4));
			far.removeIf(p -> p.getLocation().distanceSquared(mob.getLocation()) < BEAM_FROM * BEAM_FROM || !mob.hasLineOfSight(p));
			if (!far.isEmpty()) {
				beam(far.get(ThreadLocalRandom.current().nextInt(far.size())));
				return;
			}
		}
		double away = target.getLocation().distance(mob.getLocation());
		if (away <= START_REACH) {
			stuck = 0;
			closeAt = age;
			if (links == 0) links = ThreadLocalRandom.current().nextInt(1, 4) + (ice ? 1 : 0); // blows until he has to rest
			links--;
			boolean slam = age >= slamAt;
			if (slam) slamAt = soon(SLAM_EVERY);
			if (ice) {
				if (slam) pound(target);
				else rake(target);
			} else if (slam) slam(target);
			else cut(target);
		} else if (stuck >= STUCK || age - closeAt >= (ice ? IMPATIENT_ICE : IMPATIENT)) leap(target);
	}

	private int soon(int ticks) {
		return age + ticks + ThreadLocalRandom.current().nextInt(ticks);
	}

	/** Footsteps, and whether he gets anywhere: he is wider and taller than most ways. */
	private void steps(boolean ice) {
		Location now = mob.getLocation();
		boolean moved = now.getWorld() == last.getWorld() && now.distanceSquared(last) > 0.16;
		last = now;
		stuck = moved ? 0 : stuck + 10;
		if (moved) sound(now, ice ? Sound.BLOCK_AMETHYST_BLOCK_STEP : Sound.ENTITY_WARDEN_STEP, 1.6f, 0.5f);
		if (moved && !ice) sound(now, Sound.BLOCK_GRINDSTONE_USE, 0.2f, 0.5f); // the axe drags
	}

	/** Gone in a gust of snow, and there. */
	private void leap(Player target) {
		stuck = 0;
		closeAt = age;
		links = 0;
		Location to = target.getLocation(), at = null;
		for (int i = 0; i < 8 && at == null; i++) {
			double a = ThreadLocalRandom.current().nextDouble(2 * Math.PI);
			at = FrozenGround.near(to.clone().add(Math.cos(a) * 4.5, 0, Math.sin(a) * 4.5), 4);
			if (at != null && !ring(at)) at = null;
		}
		if (at == null) return;
		burst(mob.getLocation(), 100, 2);
		sound(mob.getLocation(), Sound.ENTITY_BREEZE_WIND_BURST, 2, 0.5f);
		at.setDirection(to.toVector().subtract(at.toVector()).setY(0));
		mob.teleport(at);
		burst(at, 100, 2);
		free = age + 20;
	}

	private void act(String animation, int lasts, float speed) {
		mob.setAware(false);
		mob.getPathfinder().stopPathfinding();
		pace = speed;
		free = age + beat(lasts) + REST;
		if (!FrozenBoss.modelled()) return;
		String model = phase == Phase.ICE ? FrozenModel.ICE : FrozenModel.BODY;
		if (move != null) FrozenModel.endStance(mob, model, move); // the end of the last one, cut short by a chain
		move = pace == SLOW ? animation + "_slow" : pace == FAST ? animation + "_fast" : animation;
		FrozenModel.play(mob, model, move);
	}

	/** A blow at a pace nobody knows before, and the next one right after it while the chain lasts. */
	private void blow(String animation, int lasts, int lastHit) {
		act(animation, lasts, PACES[ThreadLocalRandom.current().nextInt(PACES.length)]);
		if (links > 0) free = age + beat(lastHit) + AFTER_HIT;
	}

	/** A moment of the animation at the pace it is played with. */
	private int beat(int tick) {
		return beat(tick, pace);
	}

	static int beat(int tick, float pace) {
		return Math.round(tick / pace);
	}

	/** These come from above: only a shield held up against them helps, any other is knocked away. @return whether it held */
	private boolean wardsOff(Player p) {
		if (!p.isBlocking()) return false;
		if (looksUp(p.getPitch())) {
			p.damageItemStack(p.getActiveItemHand(), SHIELD_WEAR);
			sound(p.getLocation(), Sound.ITEM_SHIELD_BLOCK, 1.5f, 0.6f);
			return true;
		}
		p.sendActionBar(ColorUtils.chat("&b내려찍기는 위를 보고 막아야 합니다!"));
		p.clearActiveItem();
		p.setCooldown(Material.SHIELD, 100);
		sound(p.getLocation(), Sound.ITEM_SHIELD_BREAK, 1, 0.8f);
		return false;
	}

	static boolean looksUp(float pitch) {
		return pitch <= LOOK_UP;
	}

	/** Turns to the target while a move winds up. */
	private void follow(Player target, int until, float speed) {
		for (int i = 0; i < until; i++) inMove(i + 1, () -> { if (fights(target)) turn(target.getLocation(), speed); });
	}

	private void cut(Player target) {
		blow("attack", CUT_LASTS, CUT_HIT);
		follow(target, beat(CUT_HIT) - 5, 12);
		sound(mob.getLocation(), Sound.ENTITY_WARDEN_ATTACK_IMPACT, 1, 0.5f * pace);
		inMove(beat(CUT_HIT), () -> {
			swept(1);
			ahead(6.6, 95, p -> hit(mob, p, CUT, slaughter(), 0));
		});
	}

	private void slam(Player target) {
		blow("slam", SLAM_LASTS, SLAM_HIT);
		follow(target, beat(SLAM_HIT) - 5, 10);
		sound(mob.getLocation(), Sound.ENTITY_WARDEN_ANGRY, 2, 0.6f * pace);
		inMove(beat(SLAM_HIT), () -> {
			Location at = beside(0, 0.1, 4.2);
			shock(at, 4);
			for (Player p : playersAt(at, 4)) if (p.getLocation().getY() - at.getY() < 2.5) {
				if (wardsOff(p)) continue;
				hit(mob, p, SLAM, slaughter(), 0);
				push(p, 0.5, 0.7);
			}
		});
	}

	private void rake(Player target) {
		blow("attack", RAKE_LASTS, RAKE_2);
		follow(target, beat(RAKE_2) - 3, 14);
		for (int hit : new int[]{RAKE_1, RAKE_2}) inMove(beat(hit), () -> {
			swept(1.4f);
			mob.setVelocity(mob.getLocation().getDirection().setY(0).normalize().multiply(0.35));
			ahead(6.2, 80, p -> {
				p.setNoDamageTicks(0); // the second rake comes too soon after the first to count otherwise
				hit(mob, p, RAKE, DamageType.MOB_ATTACK, CHILL);
			});
		});
	}

	/** Ice breaks out of the ground all around, and a ring of icicles follows. */
	private void pound(Player target) {
		blow("slam", POUND_LASTS, POUND_HIT);
		follow(target, beat(POUND_HIT) - 5, 10);
		sound(mob.getLocation(), Sound.ENTITY_BREEZE_CHARGE, 2, 0.5f * pace);
		inMove(beat(POUND_HIT), () -> {
			Location at = mob.getLocation();
			shock(at, 6);
			for (Player p : players(6)) if (Math.abs(p.getLocation().getY() - at.getY()) < 0.6) { // a jump in time saves
				if (wardsOff(p)) continue;
				hit(mob, p, POUND, DamageType.MOB_ATTACK, CHILL);
				push(p, 0.8, 0.6);
			}
			for (int i = 0; i < 8; i++) icicle(at.clone().add(Math.cos(i * Math.PI / 4) * 8, 0, Math.sin(i * Math.PI / 4) * 8));
		});
	}

	/** Circles open before his hand, he winds the cold up in them, and lets it go where the target was a moment ago. The beam comes after them, faster than they walk and slower than they sprint. */
	private void beam(Player target) {
		act("beam", BEAM_LASTS, 1);
		beamAt = soon(BEAM_EVERY) + BEAM_LASTS;
		follow(target, BEAM_FIRE - BEAM_LOCK, 9);
		inMove(BEAM_AIM, () -> sound(mob.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 2, 0.6f));
		for (int i = BEAM_AIM + 6; i < BEAM_FIRE; i += 2) {
			float wound = (i - BEAM_AIM) / (float) (BEAM_FIRE - BEAM_AIM);
			inMove(i, () -> {
				Location hand = hand();
				var random = ThreadLocalRandom.current();
				for (int k = 0; k < 5; k++) { // drawn into the palm
					Vector from = new Vector(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize().multiply(2.6);
					hand.getWorld().spawnParticle(Particle.SNOWFLAKE, hand.clone().add(from), 0, -from.getX(), -from.getY(), -from.getZ(), 0.12);
				}
				sound(hand, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 1.4f, 0.6f + wound);
			});
		}
		inMove(BEAM_FIRE - BEAM_LOCK, () -> {
			Location hand = hand();
			aim = fights(target) && target.getWorld() == hand.getWorld() ? middle(target).subtract(hand.toVector()).normalize() : hand.getDirection();
		});
		inMove(BEAM_FIRE, () -> {
			Location hand = hand();
			sound(hand, Sound.ENTITY_WARDEN_SONIC_BOOM, 2, 1.3f);
			sound(hand, Sound.ENTITY_BREEZE_WIND_BURST, 2, 0.5f);
		});
		for (int i = BEAM_FIRE; i < BEAM_END; i++) {
			int now = i - BEAM_FIRE;
			inMove(i, () -> shine(target, now));
		}
		later(BEAM_END, this::endBeam);
	}

	private void shine(Player target, int now) {
		Location hand = hand();
		if (fights(target) && target.getWorld() == hand.getWorld()) {
			Vector to = middle(target).subtract(hand.toVector());
			aim = toward(aim, to, (phase == Phase.ICE ? BEAM_CHASE_ICE : BEAM_CHASE) / Math.max(4, to.length()));
			if (Math.toDegrees(aim.clone().setY(0).angle(mob.getLocation().getDirection().setY(0))) > 35) // turning swings his hand along, so the beam gains on them
				face(mob, hand.clone().add(aim.clone().multiply(10)), 4);
		}
		var wall = hand.getWorld().rayTraceBlocks(hand, aim, BEAM_LENGTH, FluidCollisionMode.NEVER, true);
		double length = wall == null ? BEAM_LENGTH : Math.max(1, wall.getHitPosition().distance(hand.toVector()));
		Location end = hand.clone().add(aim.clone().multiply(length));
		hand.setDirection(aim);
		int pieces = FrozenBoss.modelled() ? (int) Math.ceil(length / 4) : 0;
		while (beam.size() > pieces) beam.removeLast().close();
		for (int i = 0; i < pieces; i++) {
			Location at = hand.clone().add(aim.clone().multiply(i * 4));
			if (i < beam.size()) beam.get(i).set(at);
			else beam.add(FrozenModel.beam(at));
		}
		for (double d = 0; d < length; d += 1.5) hand.getWorld().spawnParticle(Particle.SNOWFLAKE, hand.clone().add(aim.clone().multiply(d)), 1, 0.4, 0.4, 0.4, 0.02);
		burst(end, 8, 0.4);
		end.getWorld().spawnParticle(Particle.DUST, end, 6, 0.6, 0.6, 0.6, 0, new Particle.DustOptions(Color.fromRGB(0x9FE4FF), 1.8f));
		if (now % 10 != 0) return;
		sound(end, Sound.BLOCK_GLASS_BREAK, 1, 1.4f);
		for (Player p : hand.getWorld().getPlayers()) {
			if (!fights(p)) continue;
			Vector to = middle(p).subtract(hand.toVector());
			double along = to.dot(aim);
			if (along < 0 || along > length + 0.8 || to.clone().subtract(aim.clone().multiply(along)).length() > 1.3) continue;
			hit(mob, p, BEAM, DamageType.MAGIC, 0);
			if (!p.isDead()) boss.chill(p, BEAM_CHILL); // also right after another blow, when the damage does not count
			push(p, 0.35, 0.1);
		}
	}

	private void endBeam() {
		beam.forEach(FrozenModel.Piece::close);
		beam.clear();
	}

	// --- change and death ------------------------------------------------------------------------------------------------------------------------------

	/** @return the health to go on with as ice, or null when it was ice already and really dies */
	@Nullable Double die() {
		endBeam();
		if (phase == Phase.ICE) {
			dissolve();
			return null;
		}
		phase = Phase.CHANGING;
		since = 0;
		mob.setAware(false);
		mob.setFireTicks(0);
		mob.setTarget(null);
		health(mob, ICE_HEALTH);
		set(mob, Attribute.MOVEMENT_SPEED, 0.32); // faster than a walking player, slower than a sprinting one
		mob.customName(ColorUtils.chat("&b빙결화된 프로즌"));
		if (FrozenBoss.modelled()) FrozenModel.change(mob);
		sound(mob.getLocation(), Sound.ENTITY_WARDEN_DEATH, 2, 0.6f);
		sound(mob.getLocation(), Sound.BLOCK_ANVIL_LAND, 1, 0.5f);
		return mob.getHealth();
	}

	private void changing() {
		Location at = mob.getLocation();
		if (since > 30 && since < CHANGE_BURST && since % 4 == 0) {
			sound(at, Sound.BLOCK_GLASS_BREAK, 1.2f, 0.5f + since / 100f);
			burst(at, 14, 1);
		}
		if (since == CHANGE_BURST) {
			sound(at, Sound.ENTITY_GENERIC_EXPLODE, 2, 0.7f);
			sound(at, Sound.BLOCK_GLASS_BREAK, 2, 0.5f);
			burst(at, 200, 2);
			for (Player p : players(6)) push(p, 1.2, 0.5);
		}
		if (since == CHANGE_ROAR) roar(1.1f);
		if (since < CHANGE) return;
		if (FrozenBoss.modelled()) FrozenModel.takeOff(mob, FrozenModel.BODY);
		icicles = age + 40;
		beamAt = age + 100;
		slamAt = age + 60;
		go(Phase.ICE);
	}

	/** On one knee, on the other, and then snow, from the ground up. */
	private void dissolve() {
		Location at = mob.getLocation();
		phase = Phase.OVER;
		if (FrozenBoss.modelled()) FrozenModel.die(mob, FrozenModel.ICE);
		bar.removeAll();
		clear();
		unseal();
		sound(at, Sound.ENTITY_WARDEN_DEATH, 2, 0.8f);
		for (int knee : new int[]{19, 40}) later(knee, () -> {
			ground(at.clone().add(0, 0.1, 0), 50, 1);
			sound(at, Sound.ENTITY_WARDEN_STEP, 2, 0.5f);
			sound(at, Sound.BLOCK_GLASS_BREAK, 1.2f, 0.5f);
		});
		later(56, () -> sound(at, Sound.ENTITY_PLAYER_BREATH, 2, 0.5f)); // the arms fall
		for (int t = 66; t < 108; t += 2) {
			double high = (t - 66) / 42.0 * 3.8;
			later(t, () -> {
				Location now = at.clone().add(0, 0.3 + high, 0);
				at.getWorld().spawnParticle(Particle.SNOWFLAKE, now, 26, 1, 0.4, 1, 0.06);
				at.getWorld().spawnParticle(Particle.WHITE_ASH, now, 60, 1.4, 0.8, 1.4, 0);
				at.getWorld().spawnParticle(Particle.END_ROD, now, 3, 0.9, 0.4, 0.9, 0.03);
				if (high % 0.7 < 0.2) sound(at, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.6f, 0.6f + (float) high / 4);
			});
		}
		later(DEATH, () -> sound(at, Sound.BLOCK_BEACON_DEACTIVATE, 1.5f, 0.6f));
	}

	/** Everybody in the ring is dead or knocked out: he and his dead fall apart, and nobody gets anything for it. */
	private void lose() {
		Location at = mob.getLocation();
		playersAt(home, NEAR, FrozenSeal::plays).forEach(p -> p.sendMessage(ColorUtils.chat("&b모두 쓰러져 봉인이 풀렸습니다. 프로즌이 얼음으로 돌아갑니다.")));
		if (FrozenBoss.modelled()) {
			warriors.values().forEach(w -> FrozenModel.die(w.mob, FrozenModel.WARRIOR));
			FrozenModel.takeOff(mob, FrozenModel.ICE);
			if (phase == Phase.ICE || phase == Phase.CHANGING) {
				FrozenModel.takeOff(mob, FrozenModel.BODY);
				FrozenModel.die(mob, FrozenModel.ICE);
			} else FrozenModel.crumble(mob);
		}
		warriors.values().forEach(w -> burst(w.mob.getLocation(), 25, 0.6));
		phase = Phase.OVER;
		bar.removeAll();
		clear();
		mob.remove();
		unseal();
		sound(at, Sound.ENTITY_WARDEN_DEATH, 2, 0.6f);
		for (int t = 0; t < 60; t += 12) later(t + 1, () -> {
			burst(at, 60, 1.5);
			sound(at, Sound.BLOCK_GLASS_BREAK, 1.6f, 0.5f);
		});
	}

	private void unseal() {
		if (seal == null) return;
		FrozenSeal opened = seal;
		seal = null;
		opened.open();
		later(FrozenSeal.MELT, opened::remove);
	}

	/** Without the death: nobody is left, or the server stops. */
	void end() {
		phase = Phase.OVER;
		clear();
		if (seal != null) seal.remove();
		later.clear();
		bar.removeAll();
		if (mob != null) mob.remove();
	}

	private void clear() {
		later.clear();
		if (bigCircle != null) bigCircle.run();
		bigCircle = null;
		circles.forEach(Runnable::run);
		circles.clear();
		endBeam();
		warriors.values().forEach(w -> w.mob.remove());
		warriors.clear();
	}

	void hurtBy(@Nullable Player by, double damage) {
		if (by != null && party.contains(by.getUniqueId())) fighters.merge(by.getUniqueId(), damage, Double::sum);
		boolean ice = phase == Phase.ICE;
		sound(mob.getLocation(), ice ? Sound.BLOCK_GLASS_HIT : Sound.ENTITY_IRON_GOLEM_HURT, 1, 0.6f);
		sound(mob.getLocation(), ice ? Sound.BLOCK_AMETHYST_CLUSTER_HIT : Sound.ENTITY_STRAY_HURT, 1, 0.6f);
	}

	// --- small things ----------------------------------------------------------------------------------------------------------------------------------

	private void hit(Zombie by, Player victim, double damage, DamageType type, int chill) {
		striking = true;
		double before = victim.getHealth() + victim.getAbsorptionAmount();
		try {
			victim.damage(damage, DamageSource.builder(type).withCausingEntity(by).withDirectEntity(by).build());
		} finally {
			striking = false;
		}
		if (chill > 0 && victim.getHealth() + victim.getAbsorptionAmount() < before) boss.chill(victim, chill); // not through a shield
	}

	static DamageType frost() {
		return FrostCurse.TYPE == null ? DamageType.FREEZE : FrostCurse.TYPE;
	}

	private static DamageType slaughter() {
		return SlaughterListener.SLAUGHTERED == null ? DamageType.MOB_ATTACK : SlaughterListener.SLAUGHTERED;
	}

	/** Whom he goes for. The knocked out are left to their friends. */
	private boolean fights(Player p) {
		return FrozenSeal.stands(p) && party.contains(p.getUniqueId()) && (seal == null || seal.has(p));
	}

	private boolean ring(Location at) {
		return FrozenSeal.isAround(home, at);
	}

	private List<Player> players(double within) {
		return playersAt(mob == null ? home : mob.getLocation(), within);
	}

	private List<Player> playersAt(Location at, double within) {
		return playersAt(at, within, this::fights);
	}

	private static List<Player> playersAt(Location at, double within, Predicate<Player> who) {
		return at.getWorld().getPlayers().stream().filter(p -> who.test(p) && p.getLocation().distanceSquared(at) <= within * within).toList();
	}

	private @Nullable Player nearest(double within) {
		return nearestTo(mob.getLocation(), within);
	}

	private @Nullable Player nearestTo(Location at, double within) {
		return playersAt(at, within).stream().min(Comparator.comparingDouble(p -> p.getLocation().distanceSquared(at))).orElse(null);
	}

	private void ahead(double reach, double angle, Consumer<Player> run) {
		Vector front = mob.getLocation().getDirection().setY(0).normalize();
		for (Player p : players(reach)) {
			Vector to = p.getLocation().toVector().subtract(mob.getLocation().toVector()).setY(0);
			if (to.lengthSquared() < 1.5 || Math.toDegrees(to.angle(front)) <= angle) run.accept(p);
		}
	}

	private static boolean reaches(Zombie mob, LivingEntity victim, double reach) {
		return victim.getWorld() == mob.getWorld() && mob.hasLineOfSight(victim) && mob.getBoundingBox().expand(reach, 1.2, reach).overlaps(victim.getBoundingBox());
	}

	private void turn(Location to, float speed) {
		face(mob, to, speed);
	}

	static void face(Zombie mob, Location to, float speed) {
		Location at = mob.getLocation();
		Vector way = to.toVector().subtract(at.toVector()).setY(0);
		if (way.lengthSquared() < 0.01) return;
		float want = at.clone().setDirection(way).getYaw(), off = ((want - at.getYaw()) % 360 + 540) % 360 - 180;
		float yaw = at.getYaw() + Math.clamp(off, -speed, speed);
		mob.setRotation(yaw, 0);
		mob.setBodyYaw(yaw);
	}

	/** @return {@code from}, turned towards {@code to} by at most that angle */
	static Vector toward(Vector from, Vector to, double most) {
		Vector goal = to.clone().normalize();
		double angle = from.angle(goal);
		if (!(angle > most)) return goal; // also when it is not a number
		Vector axis = from.clone().crossProduct(goal);
		return axis.lengthSquared() < 1e-9 ? goal : from.clone().rotateAroundAxis(axis.normalize(), most).normalize();
	}

	/** A place seen from him: blocks to his right, up and ahead. */
	private Location beside(double right, double up, double ahead) {
		Location at = mob.getLocation();
		at.setPitch(0);
		Vector front = at.getDirection();
		return at.add(front.clone().multiply(ahead)).add(new Vector(-front.getZ(), 0, front.getX()).multiply(right)).add(0, up, 0);
	}

	/** Just before the circles at his left hand while he shoots. */
	private Location hand() {
		return beside(-0.95, 4, 4.2);
	}

	private static Vector middle(Player p) {
		return p.getLocation().toVector().add(new Vector(0, p.getHeight() * 0.55, 0));
	}

	private void push(Player p, double away, double up) {
		Vector way = p.getLocation().toVector().subtract(mob.getLocation().toVector()).setY(0);
		if (way.lengthSquared() < 0.01) way = mob.getLocation().getDirection().setY(0);
		p.setVelocity(p.getVelocity().add(way.normalize().multiply(away).setY(up)));
	}

	private void swept(float pitch) {
		sound(mob.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 2, 0.5f * pitch);
		for (int i = -2; i <= 2; i++) mob.getWorld().spawnParticle(Particle.SWEEP_ATTACK, beside(i * 1.4, 2, 3.6 - Math.abs(i) * 0.6), 1);
	}

	static void shock(Location at, double wide) {
		sound(at, Sound.ENTITY_GENERIC_EXPLODE, 2, 0.6f);
		sound(at, Sound.BLOCK_GLASS_BREAK, 2, 0.5f);
		for (double r = 1; r <= wide; r += 1)
			for (double a = 0; a < 2 * Math.PI; a += 0.9 / r) ground(at.clone().add(Math.cos(a) * r, 0.1, Math.sin(a) * r), 3, 0.15);
		burst(at, 80, wide / 3);
	}

	static void ground(Location at, int count, double wide) {
		var below = at.clone().subtract(0, 0.6, 0).getBlock();
		at.getWorld().spawnParticle(Particle.BLOCK, at, count, wide, 0.2, wide, 0.1, (below.isSolid() ? below.getType() : Material.SNOW_BLOCK).createBlockData());
	}

	static void burst(Location at, int count, double wide) {
		Location middle = at.clone().add(0, 1, 0);
		at.getWorld().spawnParticle(Particle.BLOCK, middle, count, wide, wide, wide, 0.1, Material.BLUE_ICE.createBlockData());
		at.getWorld().spawnParticle(Particle.SNOWFLAKE, middle, count / 2, wide, wide, wide, 0.15);
	}

	private void cold() {
		Location at = mob.getLocation();
		at.getWorld().spawnParticle(Particle.SNOWFLAKE, at.clone().add(0, 2.6, 0), 3, 1, 1.6, 1, 0.01);
		at.getWorld().spawnParticle(Particle.WHITE_ASH, at.clone().add(0, 0.4, 0), 8, 1.6, 0.3, 1.6, 0);
	}

	static void sound(Location at, Sound sound, float volume, float pitch) {
		at.getWorld().playSound(at, sound, SoundCategory.HOSTILE, volume, pitch);
	}
}
