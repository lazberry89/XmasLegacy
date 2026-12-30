package org.lazberry.xmaslegacy.wild.frozen;

import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.Color;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Trident;
import org.bukkit.entity.Zombie;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.knockout.KnockoutPlayer;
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

/**
 * One fight against the frost swordsman, the boss before Frozen. Built like {@link FrozenFight}: a silent zombie carries the hitbox and finds the way,
 * {@link FrozenModel} shows him, and everything he does comes from here. {@link SwordEnergy} says which skill is next.
 */
final class SwordsmanFight {
	enum Phase { ARRIVING, FIRST, CHANGING, SECOND, OVER }

	static final double HEALTH = 1000, CHANGE_AT = 400; // the server allows 1024
	// Before difficulty and armour, meant for a +7 party on hard. SwordsmanTest keeps what is left of them.
	static final double CUT = 36, SKILL = 65, WAVE = 35, REFLECTED = 30;
	// What a blow that lands takes at least, of the whole health: better armour forgives more mistakes, but he has to be read at +10 too.
	static final double LEAST = 0.08, LEAST_SKILL = 0.25;
	// Nobody escapes these, of the whole health. They never kill: the blow after them does.
	static final double PRESSURE = 0.06, PRESSURE_SECOND = 0.1, OUTBREAK = 0.3;
	private static final int BLEED = 3; // the level of the enchantment
	private static final int CHILL = 3, SKILL_CHILL = 6; // in the second phase only
	private static final double SHARE = 20; // of his 1000: less earns nothing

	private static final int NEAR = 48, GIVE_UP = 20 * 45;
	private static final double REACH = 4.5, CUT_REACH = 5, WHIRL_FROM = 7, WAVE_FROM = 20, DRAW_FROM = 11;
	static final double WHIRL_REACH = 9, SHOCK_REACH = 16; // the blade, and the shock that runs on over the ground: drawn by burst() in swordsman_motion.py
	private static final int SHOCK_TICKS = 7;
	private static final double LEVEL = 2.5; // higher or lower than this his sword does not reach
	private static final int REST = 5, REST_SECOND = 2;
	private static final int WINDED = 24; // after skills in a row: the moment to strike back
	private static final int IMPATIENT = 20 * 4; // nobody in reach for so long: he comes to them
	private static final int VANISH_EVERY = 20 * 18;
	static final int WAVES = 3;
	private static final double WAVE_SPEED = 1.2, WAVE_LENGTH = 24;
	private static final double DASH = 10;
	private static final int TELL = 10; // from the sudden gold to the dash

	// Lengths and moments in ticks of the animations written by design/mobs/frost_swordsman
	static final int ARRIVE = 140, ARRIVE_HIT = 97; // his first whirl is the end of it
	private static final int SEAL_AT = 60, SWORD_LANDS = 12, ARRIVE_SHOWN = 60, ARRIVE_AURA = 66, ARRIVE_LANDS = 78;
	static final int[] CUT_LASTS = {21, 19}, CUT_HIT = {8, 7}, WAVE_LASTS = {24, 21, 25}, WAVE_LEAVES = {9, 6, 8};
	static final int CUT_LINK = 13;
	static final int[] WAVE_LINK = {16, 13};
	static final int WHIRL_LASTS = 50, WHIRL_HIT = 24, DRAW_LASTS = 43, DRAW_FROM_TICK = 22, DRAW_TICKS = 10, DRAW_LOCK = 8;
	static final int CHANGE = 152, VANISH = 60, AMBUSH = 27, AMBUSH_HIT = 12, DEFLECT = 12, DEATH = 220;
	private static final int CHANGE_DRAWN = 114, CHANGE_AURA = 138;

	private final FrozenBoss boss;
	private final Location home;
	private final Set<UUID> party; // of the one who called him: nobody else may fight
	private final Zombie mob;
	private final SwordEnergy energy = new SwordEnergy(ThreadLocalRandom.current());
	private final BarCreator bar = BarCreator.create(ColorUtils.chat("&b서리 검객"), BossBar.Color.WHITE);
	private final Map<UUID, Double> fighters = new HashMap<>(); // and what they took from him
	private final Set<UUID> watching = new HashSet<>();
	private final List<Later> later = new ArrayList<>();
	private final List<Wave> waves = new ArrayList<>();
	private final Set<UUID> turned = new HashSet<>(); // shots on their way back

	private Phase phase = Phase.ARRIVING;
	private @Nullable FrozenSeal seal;
	private List<String> names = List.of(); // of those sealed in
	private int age, since, alone, free, closeAt, vanishAt, turnedAt;
	private int moves; // counts them, so that what belongs to an interrupted one stays out
	private @Nullable String move, aura;
	private int links; // skills still to come in this row
	private boolean striking, hidden, spending, waveHit, linked;

	private record Later(int at, Runnable run) {}

	/** A crescent on its way. */
	private static final class Wave {
		private final Location at;
		private final Vector way;
		private final boolean upright;
		private final @Nullable FrozenModel.Piece piece;
		private final Set<UUID> hit = new HashSet<>();
		private final int move;
		private double flown;

		private Wave(Location at, boolean upright, @Nullable FrozenModel.Piece piece, int move) {
			this.at = at;
			this.way = at.getDirection();
			this.upright = upright;
			this.piece = piece;
			this.move = move;
		}
	}

	private SwordsmanFight(FrozenBoss boss, Location home, Set<UUID> party, Zombie mob) {
		this.boss = boss;
		this.home = home;
		this.party = party;
		this.mob = mob;
		if (FrozenBoss.modelled()) FrozenModel.wear(mob, FrozenModel.SWORDSMAN, "arrive");
		move = "arrive";
		FrozenFight.sound(home, Sound.ITEM_TRIDENT_RETURN, 2, 0.5f);
	}

	/** @return null when another plugin refused him */
	static @Nullable SwordsmanFight begin(FrozenBoss boss, Location at, Set<UUID> party) {
		Location home = at.clone();
		home.setPitch(0);
		Zombie mob = FrozenFight.zombie(home, 2.6, z -> {
			z.getCollidableExemptions().addAll(party); // they do not push him around; setCollidable(false) would let their arrows through as well
			FrozenFight.set(z, Attribute.STEP_HEIGHT, 1.6);
			FrozenFight.set(z, Attribute.KNOCKBACK_RESISTANCE, 1);
			FrozenFight.set(z, Attribute.FOLLOW_RANGE, NEAR);
			FrozenFight.set(z, Attribute.MOVEMENT_SPEED, 0.31);
			FrozenFight.health(z, HEALTH);
			z.setAware(false);
			z.customName(ColorUtils.chat("&b서리 검객"));
		});
		return mob == null ? null : new SwordsmanFight(boss, home, party, mob);
	}

	// --- what others ask ---------------------------------------------------------------------------------------------------------------------------

	Location home() {
		return home;
	}

	Phase phase() {
		return phase;
	}

	Zombie mob() {
		return mob;
	}

	SwordEnergy energy() {
		return energy;
	}

	@Nullable String move() {
		return move;
	}

	boolean isBoss(Entity entity) {
		return mob.getUniqueId().equals(entity.getUniqueId());
	}

	/** @return false for the zombie's own bites: only the blows of the animations count */
	boolean isStriking() {
		return striking;
	}

	boolean canBeHurt() {
		return !hidden && (phase == Phase.FIRST || phase == Phase.SECOND);
	}

	List<String> names() {
		return names;
	}

	/** Everyone who hurt him enough and is still online. */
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
		}
		if (phase == Phase.OVER) return !later.isEmpty();
		if (!mob.isValid()) {
			end();
			return false;
		}
		if (seal != null) {
			seal.tick();
			if (seal.isLost()) {
				lose();
				return true;
			}
		} else if (phase != Phase.ARRIVING || since >= SEAL_AT) seal(); // before his first whirl: nobody else may stand in it
		if (!ring(mob.getLocation())) mob.teleport(inside(mob.getLocation()));
		if (age % 10 == 0 && !look()) return false;
		for (Wave w : List.copyOf(waves)) if (!fly(w)) stop(w);
		if (phase == Phase.FIRST && mob.getHealth() <= CHANGE_AT) change();
		switch (phase) {
			case ARRIVING -> arriving();
			case CHANGING -> changing();
			case FIRST, SECOND -> hunt();
			default -> {}
		}
		if (phase == Phase.SECOND && !hidden && age % 3 == 0) cold();
		return true;
	}

	private void go(Phase next) {
		phase = next;
		since = 0;
		closeAt = age;
		free = age + 10;
	}

	private void later(int ticks, Runnable run) {
		later.add(new Later(age + ticks, run));
	}

	/** Runs in the middle of a move, unless another one began since. */
	private void inMove(int ticks, Runnable run) {
		int now = moves;
		later(ticks, () -> { if (moves == now) run.run(); });
	}

	/** Holds whoever of the party is inside, as soon as there is somebody. */
	private void seal() {
		List<Player> inside = home.getWorld().getPlayers().stream().filter(p -> FrozenSeal.stands(p) && ring(p.getLocation())).toList();
		List<Player> seated = inside.stream().filter(this::fights).toList();
		if (seated.isEmpty()) return;
		seal = new FrozenSeal(home, seated); // puts everybody else out
		names = seated.stream().map(Player::getName).toList();
		seated.forEach(p -> p.sendActionBar(ColorUtils.chat("&b봉인되었습니다. 싸움이 끝날 때까지 나갈 수 없습니다.")));
		inside.stream().filter(p -> !seated.contains(p)).forEach(p -> p.sendMessage(ColorUtils.chat("&b서리 검객을 부른 사람의 파티가 아니어서 봉인 밖으로 밀려났습니다.")));
	}

	/** Who is here: the bar, and an end when everybody is gone. @return false when it ended */
	private boolean look() {
		alone = players(NEAR).isEmpty() ? alone + 10 : 0;
		if (alone >= GIVE_UP) {
			FrozenFight.burst(mob.getLocation(), 80, 2);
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

	/** Also names the colour: phones do not see the aura, and not everybody tells red from gold. */
	private void bar() {
		bar.setProgress((float) (mob.getHealth() / HEALTH));
		if (phase == Phase.FIRST || phase == Phase.ARRIVING && spending) bar.setTitle(ColorUtils.chat("&b&l서리 검객 &7- " + energy.hue().title + " &f" + energy.level() + "/3")).setColor(energy.hue().bar);
		else bar.setTitle(ColorUtils.chat(phase == Phase.SECOND ? "&b&l서리 검객 &7- &b&l서린 검기 &f" + energy.level() + "/3" : "&b&l서리 검객")).setColor(BossBar.Color.WHITE);
	}

	/** The light around him, over whatever he does. */
	private void shine() {
		String want = hidden || phase == Phase.OVER || phase == Phase.ARRIVING && !spending ? null
				: phase == Phase.SECOND || phase == Phase.CHANGING ? phase == Phase.SECOND || since >= CHANGE_AURA ? "aura_frost" : null
				: "aura_" + energy.hue().name().toLowerCase() + "_" + energy.level();
		if (want == null ? aura == null : want.equals(aura)) return;
		if (FrozenBoss.modelled()) {
			if (want != null) FrozenModel.aura(mob, FrozenModel.SWORDSMAN, want);
			if (aura != null) FrozenModel.endStance(mob, FrozenModel.SWORDSMAN, aura);
		}
		if (want != null && want.endsWith("_3")) sound(Sound.BLOCK_BEACON_POWER_SELECT, 2, 1.6f);
		aura = want;
		bar();
	}

	// --- arrival -------------------------------------------------------------------------------------------------------------------------------------

	/** His sword falls from the sky, he grows out of the hand on its hilt, pulls it out as he lands and whirls at once. */
	private void arriving() {
		Vector up = mob.getLocation().getDirection().setY(0).normalize().multiply(-0.29).setY(0.95); // the way the blade came
		if (since < SWORD_LANDS) home.getWorld().spawnParticle(Particle.SNOWFLAKE, home.clone().add(up.clone().multiply(1.65 * (SWORD_LANDS - since) + 3)), 12, 0.15, 0.8, 0.15, 0.02);
		if (since == SWORD_LANDS) {
			FrozenFight.burst(home, 80, 1);
			sound(Sound.ITEM_TRIDENT_HIT_GROUND, 2, 0.5f);
			sound(Sound.ENTITY_BREEZE_WIND_BURST, 2, 0.5f);
		}
		if (since >= 22 && since < ARRIVE_SHOWN) { // up from the hilt, where he is growing
			home.getWorld().spawnParticle(Particle.SNOWFLAKE, home.clone().add(up.clone().multiply(3.6 + (since - 22) * 0.07)), 4, 0.3, 0.3, 0.3, 0.02);
			if (since % 6 == 4) sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.6f, 0.5f + (since - 22) / 60f);
		}
		if (since == ARRIVE_AURA) {
			energy.fill(SwordEnergy.Hue.RED);
			spending = true;
			shine();
			sound(Sound.ITEM_TRIDENT_RETURN, 2, 0.5f);
		}
		if (since == ARRIVE_LANDS) sound(Sound.ENTITY_IRON_GOLEM_STEP, 2, 0.6f);
		if (since == ARRIVE_HIT - 30) sound(Sound.ENTITY_WARDEN_SONIC_CHARGE, 0.6f, 1); // swells for a second and a half
		if (since >= ARRIVE_HIT - WHIRL_HIT && since < ARRIVE_HIT && since % 2 == 0) danger();
		if (since == ARRIVE_HIT) {
			go(Phase.FIRST);
			free = age + ARRIVE - ARRIVE_HIT;
			whirled();
			return;
		}
		if (since >= SEAL_AT) return;
		if (since % 2 == 0) for (double a = since * 0.02; a < 2 * Math.PI + since * 0.02; a += 0.2) // where the wall will stand
			home.getWorld().spawnParticle(Particle.SNOWFLAKE, home.clone().add(Math.cos(a) * FrozenSeal.RADIUS, 0.3, Math.sin(a) * FrozenSeal.RADIUS), 1, 0, 0.4, 0, 0.01);
		if (since % 10 == 1) for (Player p : home.getWorld().getPlayers()) if (FrozenSeal.stands(p) && p.getLocation().distanceSquared(home) < NEAR * NEAR)
			p.sendActionBar(ColorUtils.chat(party.contains(p.getUniqueId()) ? "&b눈보라 고리 안이 곧 봉인됩니다. 안에 있어야 참가할 수 있습니다." : "&b곧 봉인됩니다. 부른 사람의 파티만 참가할 수 있습니다."));
	}

	// --- the hunt ------------------------------------------------------------------------------------------------------------------------------------

	private void hunt() {
		if (age < free) return;
		if (spending) { // the light stays until the skill is over
			spending = false;
			energy.spend();
			if (links == 0 && linked) { // out of breath
				linked = false;
				rest();
				free = age + WINDED;
				shine();
				return;
			}
		}
		Player target = nearest();
		if (links > 0 && target != null && !energy.isFull()) {
			links--;
			linked = true;
			energy.link(target.getLocation().distance(mob.getLocation()) <= WHIRL_FROM && level(target));
		}
		shine();
		if (target == null) return;
		if (!mob.isAware()) mob.setAware(true);
		if (age % 10 == 0) {
			mob.setTarget(target);
			if (mob.getVelocity().setY(0).lengthSquared() > 1e-4) sound(Sound.BLOCK_SNOW_STEP, 1.2f, 0.7f);
		}
		if (phase == Phase.SECOND && age >= vanishAt) {
			vanish();
			return;
		}
		double away = target.getLocation().distance(mob.getLocation());
		boolean level = level(target), seen = mob.hasLineOfSight(target);
		if (away <= REACH && level) closeAt = age;
		if (energy.isFull()) {
			boolean now = switch (energy.hue()) {
				case RED -> away <= WHIRL_FROM && level;
				case BLUE -> away <= WAVE_FROM && seen;
				case GOLD -> away <= DRAW_FROM && level && seen;
			};
			if (now) {
				switch (energy.hue()) {
					case RED -> whirl(target);
					case BLUE -> wave(target, 0, 1);
					case GOLD -> draw(target);
				}
				return;
			}
		} else if (away <= REACH && level) {
			cut(target);
			return;
		}
		if (age - closeAt >= IMPATIENT) comeTo(target, level && seen);
	}

	/** They keep away or stand where he cannot walk. */
	private void comeTo(Player target, boolean open) {
		closeAt = age;
		if (!open && beside(target, 4, false) instanceof Location to) {
			gust(to);
			free = age + 8;
			return;
		}
		boolean gold = open && ThreadLocalRandom.current().nextBoolean();
		energy.fill(gold ? SwordEnergy.Hue.GOLD : SwordEnergy.Hue.BLUE);
		shine();
		if (open && !gold) return; // the next tick sends it
		rest();
		free = age + TELL;
		later(TELL, () -> { if (age >= free && (phase == Phase.FIRST || phase == Phase.SECOND) && !hidden && fights(target) && open) draw(target); });
	}

	private void rest() {
		mob.setAware(false);
		mob.getPathfinder().stopPathfinding();
	}

	private int pause() {
		return phase == Phase.SECOND ? REST_SECOND : REST;
	}

	private void act(String animation, int lasts) {
		moves++;
		rest();
		free = age + lasts + pause();
		if (FrozenBoss.modelled() && move != null) FrozenModel.endStance(mob, FrozenModel.SWORDSMAN, move); // the end of the last one, cut short by a chain
		move = animation;
		if (FrozenBoss.modelled()) FrozenModel.play(mob, FrozenModel.SWORDSMAN, animation);
	}

	/** One of the moves that are drawn once more in the colour of the cold. */
	private void cutting(String animation, int lasts) {
		act(phase == Phase.SECOND ? animation + "_frost" : animation, lasts);
	}

	private void skill(String animation, int lasts) {
		cutting(animation, lasts);
		spending = true;
	}

	/** The first skill of a row weighs on everybody and settles how many follow: none or one, later one or two. */
	private void open() {
		if (linked) return;
		pressure();
		links = ThreadLocalRandom.current().nextInt(2) + (phase == Phase.SECOND ? 1 : 0);
	}

	private void follow(Player target, int until, float speed) {
		for (int i = 1; i <= until; i++) inMove(i, () -> { if (fights(target)) FrozenFight.face(mob, target.getLocation(), speed); });
	}

	private void cut(Player target) {
		cutting("attack_1", CUT_LASTS[0]);
		follow(target, CUT_HIT[0] - 3, 14);
		boolean[] landed = {false};
		inMove(CUT_HIT[0], () -> landed[0] = slash(CUT_REACH, 60, CUT, CHILL, true));
		inMove(CUT_LINK, () -> {
			if (!landed[0] && !(fights(target) && level(target) && target.getLocation().distance(mob.getLocation()) <= CUT_REACH)) return;
			cutting("attack_2", CUT_LASTS[1]);
			follow(target, CUT_HIT[1] - 3, 10);
			inMove(CUT_HIT[1], () -> slash(CUT_REACH, 60, CUT, CHILL, true));
		});
	}

	/** Everything in front of him. @return whether it got through to anybody */
	private boolean slash(double reach, double angle, double damage, int chill, boolean charges) {
		sound(Sound.ENTITY_PLAYER_ATTACK_SWEEP, 2, 0.6f);
		sound(Sound.ITEM_TRIDENT_THROW, 1.4f, 1.4f);
		Vector front = mob.getLocation().getDirection().setY(0).normalize();
		boolean landed = false;
		for (Player p : players(reach)) {
			Vector to = p.getLocation().toVector().subtract(mob.getLocation().toVector()).setY(0);
			if (!level(p) || to.lengthSquared() >= 1.5 && Math.toDegrees(to.angle(front)) > angle) continue;
			if (!hit(p, damage, chill)) continue;
			landed = true;
			if (charges) energy.given();
		}
		shine();
		return landed;
	}

	/** With each row of skills his sword weighs on everybody in the ring. */
	private void pressure() {
		boolean second = phase == Phase.SECOND;
		sound(Sound.ITEM_MACE_SMASH_AIR, 2, 0.5f);
		for (Player p : players(NEAR)) {
			take(p, second ? PRESSURE_SECOND : PRESSURE);
			if (second) boss.chill(p, CHILL);
		}
	}

	/** Past armour and shields, but it leaves them the last bit. */
	private void take(Player p, double share) {
		p.setHealth(after(p.getHealth(), max(p), share));
		p.playHurtAnimation(0);
		p.getWorld().playSound(p.getLocation(), Sound.ENTITY_PLAYER_HURT, 1, 0.7f);
	}

	static double after(double health, double max, double share) {
		return Math.max(Math.min(health, 1), health - max * share);
	}

	private static double max(Player p) {
		var max = p.getAttribute(Attribute.MAX_HEALTH);
		return max == null ? 20 : max.getValue();
	}

	/** Red: turns once on his way down to one knee, and stays there for a moment. */
	private void whirl(Player target) {
		skill("whirl", WHIRL_LASTS);
		open();
		follow(target, 12, 8);
		sound(Sound.ENTITY_WARDEN_SONIC_CHARGE, 0.6f, 1.25f); // swells until the blow
		for (int i = 0; i < WHIRL_HIT; i += 2) inMove(i + 1, this::danger);
		inMove(WHIRL_HIT, this::whirled);
	}

	/** How far the blade will reach. */
	private void danger() {
		var light = new Particle.DustOptions(phase == Phase.SECOND ? Color.fromRGB(120, 220, 255) : Color.fromRGB(255, 50, 40), 1.6f);
		for (double a = age * 0.05; a < 2 * Math.PI + age * 0.05; a += 0.16) circled(a, WHIRL_REACH, 0.2, Particle.DUST, light);
	}

	private <T> void circled(double a, double r, double up, Particle what, @Nullable T data) {
		mob.getWorld().spawnParticle(what, mob.getLocation().add(Math.cos(a) * r, up, Math.sin(a) * r), 1, 0.05, 0.05, 0.05, 0, data);
	}

	private void whirled() {
		boolean second = phase == Phase.SECOND;
		if (FrozenBoss.modelled()) FrozenModel.once(mob.getLocation(), second ? FrozenModel.RING_FROST : FrozenModel.RING, "burst", 1);
		Set<UUID> met = new HashSet<>(); // by the blade, hit or not: the shock starts beyond them
		for (Player p : players(WHIRL_REACH)) if (level(p)) met.add(p.getUniqueId());
		slash(WHIRL_REACH, 180, SKILL, SKILL_CHILL, false);
		sound(Sound.ENTITY_BREEZE_WIND_BURST, 3, 0.5f);
		sound(Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 2, 0.7f);
		sound(second ? Sound.BLOCK_GLASS_BREAK : Sound.ITEM_FIRECHARGE_USE, 2, 0.6f);
		for (double r = 3; r < WHIRL_REACH; r += 2.5) for (double a = 0; a < 2 * Math.PI; a += 1.6 / r) circled(a, r, 1.4, Particle.SWEEP_ATTACK, null);
		for (int i = 1; i <= SHOCK_TICKS; i++) {
			double r = WHIRL_REACH + (SHOCK_REACH - WHIRL_REACH) * i / SHOCK_TICKS;
			inMove(i, () -> shock(r, met));
		}
	}

	/** The shock is there now. It runs along the ground: whoever is in the air lets it pass. */
	private void shock(double r, Set<UUID> met) {
		for (double a = 0; a < 2 * Math.PI; a += 2 / r) circled(a, r, 0.3, Particle.CLOUD, null);
		for (Player p : players(r + 3)) {
			double away = Math.hypot(p.getX() - mob.getX(), p.getZ() - mob.getZ());
			if (Math.abs(away - r) > 0.8 || !level(p) || p.getLocation().subtract(0, 0.45, 0).getBlock().isPassable() || !met.add(p.getUniqueId())) continue;
			if (hit(p, WAVE, SKILL_CHILL)) push(p, 0.6, 0.35);
		}
	}

	/** Blue: one that hits brings another, cut the other way when it hits early enough for the sword to go on, else from the start again. */
	private void wave(Player target, int step, int cast) {
		skill("wave_" + (step + 1), WAVE_LASTS[step]);
		if (cast == 1) open();
		waveHit = false;
		if (step != 1) sound(Sound.ENTITY_BREEZE_INHALE, 2, 1.4f);
		follow(target, WAVE_LEAVES[step] - 3, step == 0 ? 14 : 9);
		inMove(WAVE_LEAVES[step], () -> {
			Location from = ahead(1.5, 2.3);
			if (fights(target) && target.getWorld() == from.getWorld()) {
				double flat = Math.hypot(target.getX() - from.getX(), target.getZ() - from.getZ());
				double fall = target.getY() + target.getHeight() * 0.55 - from.getY();
				from.setPitch((float) -Math.toDegrees(Math.atan2(fall, Math.max(1, flat))));
			}
			FrozenModel.Piece piece = FrozenBoss.modelled() ? FrozenModel.wave(from, phase == Phase.SECOND, step + 1) : null;
			waves.add(new Wave(from, step == 2, piece, moves));
			sound(Sound.ENTITY_BREEZE_SHOOT, 2, 0.8f);
			sound(Sound.ITEM_TRIDENT_RIPTIDE_1, 1.4f, 1.3f);
		});
		if (cast >= WAVES) return;
		if (step < 2) inMove(WAVE_LINK[step], () -> { if (waveHit) wave(target, step + 1, cast + 1); });
		inMove(WAVE_LASTS[step] + 4, () -> { if (waveHit) wave(target, 0, cast + 1); });
	}

	/** @return false when it is gone */
	private boolean fly(Wave w) {
		var wall = w.at.getWorld().rayTraceBlocks(w.at, w.way, WAVE_SPEED, FluidCollisionMode.NEVER, true);
		w.at.add(w.way.clone().multiply(WAVE_SPEED));
		w.flown += WAVE_SPEED;
		if (w.piece != null) w.piece.set(w.at);
		w.at.getWorld().spawnParticle(Particle.SNOWFLAKE, w.at, 2, 0.6, 0.3, 0.6, 0.02);
		for (Player p : playersAt(w.at, 6)) {
			Vector to = p.getLocation().toVector().add(new Vector(0, p.getHeight() * 0.5, 0)).subtract(w.at.toVector());
			if (w.hit.contains(p.getUniqueId()) || !cuts(w.way, to, w.upright)) continue;
			w.hit.add(p.getUniqueId());
			if (!hit(p, WAVE, SKILL_CHILL)) continue;
			boss.bleed(p, mob, BLEED);
			if (w.move == moves) waveHit = true;
		}
		if (wall == null && w.flown < WAVE_LENGTH && ring(w.at)) return true;
		FrozenFight.burst(w.at.clone().add(0, -1, 0), 12, 0.4);
		FrozenFight.sound(w.at, Sound.BLOCK_GLASS_BREAK, 1, 1.4f);
		return false;
	}

	/** @return whether somebody whose middle is there is in the crescent: wide and low, or narrow and high when it stands */
	static boolean cuts(Vector way, Vector to, boolean upright) {
		double along = to.dot(way), up = to.getY() - way.getY() * along;
		double side = Math.abs(way.getX() * to.getZ() - way.getZ() * to.getX()) / Math.max(0.01, Math.hypot(way.getX(), way.getZ()));
		return Math.abs(along) < 1.2 && side < (upright ? 1 : 2.6) && Math.abs(up) < (upright ? 3.2 : 1.5);
	}

	private void stop(Wave w) {
		waves.remove(w);
		if (w.piece != null) w.piece.close();
	}

	/** Gold: sheathes, kneels, and is through. */
	private void draw(Player target) {
		closeAt = age;
		skill("draw", DRAW_LASTS);
		open();
		follow(target, DRAW_FROM_TICK - DRAW_LOCK, 12);
		inMove(6, () -> sound(Sound.ITEM_ARMOR_EQUIP_CHAIN, 2, 0.6f));
		// a bell is twelve times as loud as other sounds
		inMove(DRAW_FROM_TICK - DRAW_LOCK, () -> sound(Sound.BLOCK_BELL_USE, 0.045f, 2));
		inMove(DRAW_FROM_TICK, () -> {
			sound(Sound.ENTITY_BREEZE_WIND_BURST, 2, 1.2f);
			sound(Sound.ITEM_TRIDENT_RIPTIDE_3, 1.6f, 1.3f);
		});
		Set<UUID> hit = new HashSet<>();
		for (int i = 0; i < DRAW_TICKS; i++) inMove(DRAW_FROM_TICK + i, () -> {
			Location to = mob.getLocation(), at = FrozenGround.near(ahead(DASH / DRAW_TICKS, 0), 2);
			if (at != null && ring(at) && Math.abs(at.getY() - to.getY()) <= 1.1 && at.clone().add(0, 3.5, 0).getBlock().isPassable()
					&& ahead(DASH / DRAW_TICKS + mob.getWidth() / 2, 1.2).getBlock().isPassable()) mob.teleport(at); // his front too: half in a wall he would slide on into it
			mob.getWorld().spawnParticle(Particle.SWEEP_ATTACK, ahead(1.5, 1.8), 1);
			for (Player p : players(2.4)) if (level(p) && hit.add(p.getUniqueId())) hit(p, SKILL, SKILL_CHILL);
		});
	}

	// --- the second phase ----------------------------------------------------------------------------------------------------------------------------

	private void change() {
		waves.forEach(w -> { if (w.piece != null) w.piece.close(); });
		waves.clear();
		mob.setHealth(CHANGE_AT);
		mob.setFireTicks(0);
		mob.setTarget(null);
		phase = Phase.CHANGING;
		since = 0;
		spending = linked = false;
		links = 0;
		act("change", CHANGE);
		shine();
		bar();
		sound(Sound.ITEM_TRIDENT_HIT_GROUND, 2, 0.5f);
		for (int i = 24; i < 100; i += 19) inMove(i, () -> { // out of breath
			sound(Sound.ENTITY_PLAYER_BREATH, 2, 0.6f);
			mob.getWorld().spawnParticle(Particle.CLOUD, ahead(0.8, 2.4), 6, 0.1, 0.1, 0.1, 0.03);
		});
	}

	private void changing() {
		if (since < CHANGE_DRAWN && since % 20 == 0) for (Player p : players(NEAR)) p.sendActionBar(ColorUtils.chat("&b한기가 모여듭니다. 터지기 전에 체력을 채우세요."));
		if (since == CHANGE_DRAWN) {
			sound(Sound.ENTITY_BREEZE_WIND_BURST, 3, 0.5f);
			sound(Sound.BLOCK_GLASS_BREAK, 2, 0.5f);
			FrozenFight.burst(mob.getLocation(), 200, 2);
			for (Player p : players(NEAR)) take(p, OUTBREAK);
			for (Player p : players(6)) push(p, 1.1, 0.45);
		}
		if (since == CHANGE_AURA) shine();
		if (since < CHANGE) return;
		FrozenFight.set(mob, Attribute.MOVEMENT_SPEED, 0.36);
		energy.spend();
		go(Phase.SECOND);
		vanishAt = age + VANISH_EVERY / 2;
		shine();
	}

	/** Only the scarf is left, and then he stands behind somebody. */
	private void vanish() {
		act("vanish", VANISH);
		hidden = true;
		shine();
		FrozenFight.burst(mob.getLocation(), 60, 1);
		sound(Sound.ENTITY_BREEZE_WIND_BURST, 2, 0.8f);
		sound(Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 2, 0.6f);
		inMove(VANISH, () -> {
			vanishAt = age + VANISH_EVERY;
			closeAt = age;
			List<Player> all = players(NEAR);
			Player prey = all.isEmpty() ? null : all.get(ThreadLocalRandom.current().nextInt(all.size()));
			Location to = prey == null ? null : beside(prey, 3, true);
			if (to != null) mob.teleport(to);
			hidden = false;
			act("ambush", AMBUSH);
			links = 1; // and goes straight on
			shine();
			FrozenFight.burst(mob.getLocation(), 40, 0.8);
			sound(Sound.ENTITY_ILLUSIONER_PREPARE_MIRROR, 2, 1.4f);
			if (prey != null) follow(prey, AMBUSH_HIT - 5, 10);
			inMove(AMBUSH_HIT, () -> slash(CUT_REACH, 60, CUT, SKILL_CHILL, true));
		});
	}

	/** @return a place to stand so far from them, facing them: behind them, or the next best */
	private @Nullable Location beside(Player p, double away, boolean behind) {
		double back = Math.toRadians(p.getYaw() - 90); // the angle of where they do not look
		if (!behind) back = ThreadLocalRandom.current().nextDouble(2 * Math.PI);
		for (int turn : new int[]{0, 45, -45, 90, -90, 135, -135, 180}) {
			double a = back + Math.toRadians(turn);
			Location at = FrozenGround.near(p.getLocation().add(Math.cos(a) * away, 0, Math.sin(a) * away), 3);
			if (at == null || !ring(at) || !at.clone().add(0, 3.5, 0).getBlock().isPassable()) continue;
			at.setDirection(p.getLocation().toVector().subtract(at.toVector()).setY(0));
			at.setPitch(0);
			return at;
		}
		return null;
	}

	private void gust(Location to) {
		FrozenFight.burst(mob.getLocation(), 80, 1.5);
		sound(Sound.ENTITY_BREEZE_WIND_BURST, 2, 0.6f);
		mob.teleport(to);
		FrozenFight.burst(to, 80, 1.5);
	}

	/** @return whether the shot must not hit him */
	boolean deflects(@NotNull Projectile shot) {
		if (hidden || turned.contains(shot.getUniqueId())) return true;
		if (phase != Phase.SECOND || !(shot.getShooter() instanceof Player by)) return false;
		turned.add(shot.getUniqueId());
		later(1, () -> { // the game still moves it on in this tick
			if (!shot.isValid()) return;
			Location at = middle();
			Vector way = by.getWorld() == at.getWorld() ? by.getEyeLocation().toVector().subtract(at.toVector()) : mob.getLocation().getDirection();
			double far = way.length(), speed = Math.clamp(shot.getVelocity().length(), 1.6, 3);
			way.multiply(1 / Math.max(0.01, far));
			shot.teleport(at.add(way.clone().multiply(Math.min(1.6, far / 2))));
			shot.setShooter(mob);
			shot.setVelocity(way.multiply(speed).setY(way.getY() + 0.025 * far / speed)); // it falls on its way
		});
		if (age - turnedAt < DEFLECT) return true;
		turnedAt = age;
		sound(Sound.ITEM_SHIELD_BLOCK, 1.6f, 1.6f);
		mob.getWorld().spawnParticle(Particle.CRIT, shot.getLocation(), 12, 0.2, 0.2, 0.2, 0.3);
		if (age >= free && FrozenBoss.modelled()) {
			FrozenModel.play(mob, FrozenModel.SWORDSMAN, "deflect");
			move = "deflect";
		}
		return true;
	}

	/** An arrow or trident came back: what it does depends on him, not on the bow it left. @return whether it was one of those */
	boolean returned(@NotNull Entity shot, @NotNull Player victim) {
		if (!(shot instanceof AbstractArrow) || !turned.contains(shot.getUniqueId())) return false;
		if (!(shot instanceof Trident)) shot.remove();
		if (phase != Phase.OVER && fights(victim)) hit(victim, REFLECTED, CHILL);
		return true;
	}

	// --- the end -------------------------------------------------------------------------------------------------------------------------------------

	/** @return the health to go on with, or null when he really dies */
	@Nullable Double die() {
		if (phase != Phase.SECOND) return CHANGE_AT; // the next tick changes him
		Location at = mob.getLocation(), blade = at.clone();
		blade.setYaw(mob.getBodyYaw());
		blade.setPitch(0);
		blade.add(blade.getDirection().multiply(1.3)).add(0, 1.8, 0);
		if (FrozenBoss.modelled()) FrozenModel.drag(mob);
		over();
		FrozenFight.sound(at, Sound.ITEM_TRIDENT_HIT_GROUND, 2, 0.5f);
		later(28, () -> FrozenFight.sound(at, Sound.BLOCK_BEACON_ACTIVATE, 2, 0.5f)); // the circle opens
		for (int t = 44; t < 60; t += 3) later(t, () -> { // the arms break out
			at.getWorld().spawnParticle(Particle.SNOWFLAKE, at.clone().add(0, 0.3, 0), 25, 1.6, 0.2, 1.6, 0.08);
			FrozenFight.sound(at, Sound.ENTITY_SKELETON_AMBIENT, 2, 0.5f);
		});
		later(62, () -> FrozenFight.sound(at, Sound.ENTITY_SKELETON_HURT, 2, 0.5f));
		later(82, () -> FrozenFight.sound(at, Sound.ENTITY_WITHER_SKELETON_HURT, 2, 0.5f)); // his left hand is torn off the blade
		later(103, () -> FrozenFight.sound(at, Sound.ENTITY_WITHER_SKELETON_DEATH, 2, 0.5f)); // and his right one
		for (int t = 108; t < 138; t += 5) later(t, () -> FrozenFight.sound(at, Sound.BLOCK_SOUL_SAND_BREAK, 2, 0.5f));
		later(140, () -> FrozenFight.sound(at, Sound.BLOCK_BEACON_DEACTIVATE, 2, 0.5f));
		later(DEATH, () -> { // the blade is left for a while, then falls to dust
			at.getWorld().spawnParticle(Particle.SNOWFLAKE, blade, 40, 0.15, 1, 0.15, 0.04);
			FrozenFight.sound(blade, Sound.BLOCK_AMETHYST_CLUSTER_BREAK, 2, 0.6f);
		});
		return null;
	}

	/** Everybody in the ring is dead or knocked out. Nobody gets anything for it. */
	private void lose() {
		for (Player p : home.getWorld().getPlayers()) if (FrozenSeal.plays(p) && p.getLocation().distanceSquared(home) < NEAR * NEAR)
			p.sendMessage(ColorUtils.chat("&b모두 쓰러져 봉인이 풀렸습니다. 서리 검객이 눈보라 속으로 사라집니다."));
		if (FrozenBoss.modelled()) FrozenModel.takeOff(mob, FrozenModel.SWORDSMAN);
		FrozenFight.burst(mob.getLocation(), 120, 1.5);
		sound(Sound.ENTITY_BREEZE_WIND_BURST, 2, 0.5f);
		over();
		mob.remove();
	}

	private void over() {
		phase = Phase.OVER;
		clear();
		if (seal == null) return;
		seal.open();
		later(FrozenSeal.MELT, seal::remove);
	}

	/** Without the death: nobody is left, or the server stops. */
	void end() {
		phase = Phase.OVER;
		clear();
		if (seal != null) seal.remove();
		mob.remove();
	}

	private void clear() {
		later.clear();
		waves.forEach(w -> { if (w.piece != null) w.piece.close(); });
		waves.clear();
		bar.removeAll();
	}

	void hurtBy(@Nullable Player by, double damage) {
		if (by != null && party.contains(by.getUniqueId())) {
			fighters.merge(by.getUniqueId(), damage, Double::sum);
			if (!spending) energy.taken(age);
			shine();
		}
		sound(Sound.ENTITY_STRAY_HURT, 1, 0.6f);
	}

	// --- small things --------------------------------------------------------------------------------------------------------------------------------

	/** @return whether it got through: not past a shield */
	private boolean hit(Player victim, double damage, int chill) {
		victim.setNoDamageTicks(0); // each of his blows counts, however soon after another
		striking = true;
		double before = victim.getHealth() + victim.getAbsorptionAmount();
		try {
			victim.damage(damage, DamageSource.builder(DamageType.MOB_ATTACK).withCausingEntity(mob).withDirectEntity(mob).build());
		} finally {
			striking = false;
		}
		boolean stands = !victim.isDead() && !KnockoutPlayer.isKnockedOut(victim);
		double lost = before - victim.getHealth() - victim.getAbsorptionAmount();
		if (stands && lost <= 0) return false;
		double least = damage >= SKILL ? LEAST_SKILL : LEAST;
		if (stands) victim.setHealth(after(victim.getHealth(), max(victim), Math.max(0, least - lost / max(victim))));
		if (phase == Phase.SECOND && !victim.isDead()) boss.chill(victim, chill);
		return true;
	}

	/** Whom he goes for. The knocked out are left to their friends. */
	private boolean fights(Player p) {
		return FrozenSeal.stands(p) && party.contains(p.getUniqueId()) && (seal == null || seal.has(p));
	}

	private boolean ring(Location at) {
		return FrozenSeal.isAround(home, at);
	}

	/** Just within the wall on the same side: he may be in the middle of a move. */
	private Location inside(Location at) {
		if (at.getWorld() != home.getWorld()) return home;
		Vector out = at.toVector().subtract(home.toVector()).setY(0).normalize().multiply(FrozenSeal.RADIUS - 1);
		Location to = home.clone().add(out);
		to.setY(at.getY());
		to.setYaw(at.getYaw());
		Location ground = FrozenGround.near(to, 12);
		return ground == null ? home : ground;
	}

	private boolean level(Player p) {
		return Math.abs(p.getLocation().getY() - mob.getLocation().getY()) <= LEVEL;
	}

	private List<Player> players(double within) {
		return playersAt(mob.getLocation(), within);
	}

	private List<Player> playersAt(Location at, double within) {
		return at.getWorld().getPlayers().stream().filter(p -> fights(p) && p.getLocation().distanceSquared(at) <= within * within).toList();
	}

	private @Nullable Player nearest() {
		Location at = mob.getLocation();
		return players(NEAR).stream().min(Comparator.comparingDouble(p -> p.getLocation().distanceSquared(at))).orElse(null);
	}

	private Location ahead(double far, double up) {
		Location at = mob.getLocation();
		at.setPitch(0);
		return at.add(at.getDirection().multiply(far)).add(0, up, 0);
	}

	private Location middle() {
		return mob.getLocation().add(0, 2.4, 0);
	}

	private void push(Player p, double away, double up) {
		Vector way = p.getLocation().toVector().subtract(mob.getLocation().toVector()).setY(0);
		if (way.lengthSquared() < 0.01) way = mob.getLocation().getDirection().setY(0);
		p.setVelocity(p.getVelocity().add(way.normalize().multiply(away).setY(up)));
	}

	private void cold() {
		mob.getWorld().spawnParticle(Particle.SNOWFLAKE, middle(), 3, 0.7, 1.4, 0.7, 0.01);
		mob.getWorld().spawnParticle(Particle.WHITE_ASH, mob.getLocation().add(0, 0.4, 0), 6, 1.2, 0.3, 1.2, 0);
	}

	private void sound(Sound sound, float volume, float pitch) {
		FrozenFight.sound(mob.getLocation(), sound, volume, pitch);
	}
}
