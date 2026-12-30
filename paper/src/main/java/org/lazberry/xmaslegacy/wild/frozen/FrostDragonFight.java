package org.lazberry.xmaslegacy.wild.frozen;

import lombok.extern.slf4j.Slf4j;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.DragonBattle;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.ComplexEntityPart;
import org.bukkit.entity.Display;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.advancement.Advancements;
import org.lazberry.xmaslegacy.utils.ColorUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.lazberry.xmaslegacy.wild.frozen.FrozenFight.burst;
import static org.lazberry.xmaslegacy.wild.frozen.FrozenFight.frost;
import static org.lazberry.xmaslegacy.wild.frozen.FrozenFight.shock;
import static org.lazberry.xmaslegacy.wild.frozen.FrozenFight.sound;

/**
 * One frost dragon while players are near it. The real dragon keeps health, boss bar, portal and experience, but has no will of its own and is seen by
 * nobody; it is put where this wants it every tick, and {@link FrostDragonModel} is what players see. When everybody leaves, the vanilla dragon is back.
 */
@Slf4j
final class FrostDragonFight {
	/** ORBIT to DIVE are in the air. FALL is a dead one looking for the ground. */
	enum Act { ORBIT, BOMB, AIM, DIVE, APPROACH, LAND, GROUND, TAKEOFF, FALL, DEAD }

	static final double HEALTH = 1000;
	private static final double RAGE = 0.3; // of its health
	// Players take half of these + 1 on easy, and 1.5 times on hard. The first three are frost curse: armour does not help, Protection does.
	private static final double ICICLE = 34, BREATH = 36, ZERO = 100, DIVE = 150, LANDING = 100, ROAR = 110, GUST = 50;
	private static final int CHILL = 8, CHILL_BREATH = 25, CHILL_ZERO = 30;
	private static final double DIVE_UP = 1.4, GUST_UP = 0.65, TOSS_UP = 1.9; // 11, 3 and 18 blocks high

	private static final double NEAR = 150; // from the middle of the island
	private static final int GIVE_UP = 20 * 30;
	private static final double RING = 72, HIGH = 32, OVER = 50; // its round outside the pillars, above the ground there and above the pillars
	private static final double LIFT = 8.75; // land starts and takeoff ends so far above the ground
	private static final double BODY = 7.4; // its chest above its feet in the air
	private static final double CLEAR = 9; // from the line of a dive to the middle of a pillar
	private static final int AIM_LOCK = 20, AIM_LASTS = 32;
	private static final double AFTER = 62; // of a dive, behind its target
	private static final double PILLAR = 21; // of ice, from the dragon
	private static final int REST = 18, REST_RAGE = 8, ZERO_EVERY = 20 * 45;

	// Lengths and moments in ticks of the animations written by design/mobs/frozen
	static final int LAND_LASTS = 76, TAKEOFF_LASTS = 52, ROAR_LASTS = 88, BREATH_LASTS = 112, GUST_LASTS = 80, ZERO_LASTS = 168, DEATH_LASTS = 164, DUST_LASTS = 220;
	private static final int LAND_HIND = 38, LAND_FRONT = 43, ROAR_CRY = 24, ROAR_HIT = 62, BREATH_FROM = 36, BREATH_TO = 80, GUST_1 = 27, GUST_2 = 53, ZERO_BURST = 115;
	/** Its body gives way to its pieces, in the pieces its heart bursts, and so long it snows after that. */
	private static final int SCATTER = 160, HEART = 200, SNOW = 120;

	private static boolean movable = true;

	private record Later(int at, Runnable run) {}

	/** A place that stays frozen for a while. */
	private record Frost(Location at, int until) {}

	private final XmasLegacy plugin;
	private final FrozenBoss frozen;
	private final World world;
	private final DragonBattle battle;
	private final EnderDragon dragon;
	private final FrostDragonModel model;
	private final double ground;
	private final List<Later> later = new ArrayList<>();
	private final List<Runnable> circles = new ArrayList<>();
	private final List<Frost> frosts = new ArrayList<>();
	private final List<Entity> ice = new ArrayList<>();
	private final Set<UUID> struck = new HashSet<>();
	private final Vector wind;
	private List<EnderCrystal> crystals;

	private Act act = Act.ORBIT;
	private Vector pos, vel = new Vector();
	private float yaw, pitch;
	private int age, since, alone, busy, icicles, moves, passes, zeros, zeroAt, told;
	private boolean raging, slain, diving; // over the island next, with the claws instead of icicles
	private String last = "";
	private Vector from = new Vector(), way = new Vector(1, 0, 0), target = new Vector();
	private double gone;
	private @Nullable Location spot;

	FrostDragonFight(XmasLegacy plugin, FrozenBoss frozen, DragonBattle battle, EnderDragon dragon) {
		this.plugin = plugin;
		this.frozen = frozen;
		this.battle = battle;
		this.dragon = dragon;
		world = dragon.getWorld();
		ground = floor(8, 8);
		double angle = ThreadLocalRandom.current().nextDouble(2 * Math.PI);
		wind = new Vector(Math.cos(angle), -0.1, Math.sin(angle));

		var most = dragon.getAttribute(Attribute.MAX_HEALTH);
		if (most != null && most.getBaseValue() != HEALTH) {
			double left = dragon.getHealth() / most.getValue();
			most.setBaseValue(HEALTH);
			dragon.setHealth(Math.max(1, HEALTH * left));
		}
		dragon.customName(ColorUtils.chat("&b서리 드래곤"));
		dragon.setAI(false);
		dragon.setPhase(EnderDragon.Phase.CIRCLING); // a sitting one would skip its death
		battle.getBossBar().setColor(BarColor.BLUE);
		battle.getBossBar().setTitle("§b서리 드래곤");

		Location at = dragon.getLocation();
		pos = at.toVector();
		yaw = at.getYaw() + 180; // a vanilla dragon looks the other way
		at.setYaw(yaw);
		crystals = crystals();
		crystals.forEach(FrozenModel::encase);
		hide();
		model = new FrostDragonModel(dragon, at, "fly");
		go(Act.ORBIT);
		icicles = 100;
	}

	// --- what others ask -------------------------------------------------------------------------------------------------------------------------------

	static boolean isNear(Player p) {
		Location at = p.getLocation();
		return at.getX() * at.getX() + at.getZ() * at.getZ() < NEAR * NEAR;
	}

	boolean isDragon(Entity entity) {
		return dragon.getUniqueId().equals(entity.getUniqueId());
	}

	boolean canBeHurt() {
		return crystals.isEmpty() && !slain;
	}

	boolean isCold() {
		return canBeHurt();
	}

	boolean isRaging() {
		return raging && !slain;
	}

	Act act() {
		return act;
	}

	Vector position() {
		return pos.clone();
	}

	void shielded(@NotNull Player by) {
		if (slain || age - told < 20) return;
		told = age;
		by.playSound(by.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_HIT, 1, 0.5f);
		by.sendActionBar(ColorUtils.chat("&b얼음 수정이 남아 있는 동안 서리 드래곤은 다치지 않습니다. &7(남은 수정 " + crystals.size() + "개)"));
	}

	void slain() {
		slain = true;
	}

	// --- time ------------------------------------------------------------------------------------------------------------------------------------------

	/** @return false once it is over */
	boolean tick() {
		age++;
		since++;
		if (act == Act.DEAD) {
			run();
			if (since < SCATTER + HEART + SNOW) return true;
			clear();
			model.close();
			return false;
		}
		if (!model.isValid() || !slain && (!dragon.isValid() || dragon.isDead())) {
			end();
			return false;
		}
		alone = world.getPlayers().stream().anyMatch(FrostDragonFight::isNear) ? 0 : alone + 1;
		if (alone >= GIVE_UP) {
			end();
			return false;
		}
		hide();
		battle.getBossBar().setProgress(slain ? 0 : Math.min(1, dragon.getHealth() / HEALTH)); // vanilla only does this for a dragon with a will of its own
		if (!crystals.isEmpty()) shatter();
		if (slain && act != Act.FALL) fall();
		run();
		if (act == Act.DEAD) return true;
		switch (act) {
			case ORBIT -> orbit();
			case BOMB -> bomb();
			case AIM -> aim();
			case DIVE -> dive();
			case APPROACH, FALL -> approach();
			case GROUND -> stand();
			case LAND, TAKEOFF -> pitch = turned(pitch, 0, 3);
			default -> {}
		}
		if (act == Act.DEAD) return true;
		place();
		cold();
		if (!slain && act.compareTo(Act.LAND) < 0 && age >= icicles) {
			icicles = age + (raging ? 90 : 150);
			for (Player p : players()) hunted(p, p.getLocation(), raging ? 3 : 2);
		}
		if (canBeHurt() && !raging && dragon.getHealth() <= HEALTH * RAGE) rage();
		if (raging && age % 2 == 0) for (Player p : world.getPlayers()) if (isNear(p)) FrozenStormTask.flecks(p, wind, 0.8);
		if (raging && age % 160 == 0) for (Player p : world.getPlayers()) if (isNear(p)) p.playSound(p, Sound.ITEM_ELYTRA_FLYING, org.bukkit.SoundCategory.WEATHER, 0.6f, 0.6f);
		return true;
	}

	private void run() {
		for (Later l : List.copyOf(later)) if (l.at <= age && later.remove(l)) l.run.run();
	}

	private void later(int ticks, Runnable run) {
		later.add(new Later(age + ticks, run));
	}

	/** Runs in the middle of a move, unless it has died or left the ground since. */
	private void inMove(int ticks, Runnable run) {
		later(ticks, () -> { if (!slain) run.run(); });
	}

	private void go(Act next) {
		if (next == Act.ORBIT) diving = ThreadLocalRandom.current().nextBoolean();
		act = next;
		since = 0;
		struck.clear();
	}

	/** The vanilla dragon takes over again: nobody is left, or the server stops. */
	void end() {
		clear();
		model.close();
		if (act == Act.DEAD) return;
		dragon.setAI(true);
		if (slain) dragon.setHealth(0);
		else for (Player p : world.getPlayers()) p.showEntity(plugin, dragon);
	}

	private void clear() {
		later.clear();
		circles.forEach(Runnable::run);
		circles.clear();
		ice.forEach(Entity::remove);
		ice.clear();
		frosts.clear();
	}

	private void hide() {
		for (Player p : world.getPlayers()) if (p.canSee(dragon)) p.hideEntity(plugin, dragon);
	}

	/** Those that came with the pillars; what players put down has no bottom. */
	private List<EnderCrystal> crystals() {
		return world.getEntitiesByClass(EnderCrystal.class).stream().filter(c -> c.isShowingBottom() && c.isValid() && c.getLocation().toVector().setY(0).length() < 60).toList();
	}

	private void shatter() {
		List<EnderCrystal> gone = crystals.stream().filter(c -> !c.isValid()).toList();
		if (gone.isEmpty() || !gone.stream().allMatch(c -> c.getLocation().isChunkLoaded() && c.getLocation().getChunk().isEntitiesLoaded())) return; // everybody left, and they with the island
		Set<UUID> whole = new HashSet<>();
		crystals = crystals();
		for (EnderCrystal c : crystals) {
			whole.add(c.getUniqueId());
			FrozenModel.encase(c);
		}
		List<EnderCrystal> broken = gone.stream().filter(c -> !whole.contains(c.getUniqueId())).toList();
		for (EnderCrystal c : broken) {
			Location at = c.getLocation();
			FrozenModel.once(at, FrozenModel.CRYSTAL, "shatter", 1);
			burst(at.clone().add(0, 2, 0), 60, 1.2);
			sound(at, Sound.BLOCK_GLASS_BREAK, 5, 0.5f);
			sound(at, Sound.BLOCK_AMETHYST_CLUSTER_BREAK, 5, 0.6f);
		}
		if (crystals.isEmpty()) hunt();
	}

	private void hunt() {
		for (Player p : world.getPlayers()) if (isNear(p)) p.sendMessage(ColorUtils.chat("&b얼음 수정이 모두 깨졌습니다. 이제 서리 드래곤이 다칩니다."));
		cry(1.2f);
		passes = 0;
	}

	private void rage() {
		raging = true;
		zeroAt = age;
		for (Player p : world.getPlayers()) if (isNear(p)) p.sendMessage(ColorUtils.chat("&b눈보라가 섬을 뒤덮습니다."));
		cry(0.7f);
	}

	/** Puts model, dragon and the parts of the dragon where it is now. */
	private void place() {
		model.move(new Location(world, pos.getX(), pos.getY(), pos.getZ(), yaw, pitch));
		dragon.teleport(new Location(world, pos.getX(), pos.getY(), pos.getZ(), yaw + 180, 0));
		Location chest = chest(); // without its will the parts would stay behind as targets nobody sees
		dragon.getParts().forEach(p -> put(p, chest.clone().subtract(0, p.getHeight() / 2, 0)));
	}

	/** Bukkit refuses to teleport a part of an entity, so this asks the server itself. */
	private static void put(ComplexEntityPart part, Location at) {
		if (!movable) return;
		try {
			Object handle = part.getClass().getMethod("getHandle").invoke(part);
			handle.getClass().getMethod("setPos", double.class, double.class, double.class).invoke(handle, at.getX(), at.getY(), at.getZ());
		} catch (ReflectiveOperationException e) {
			movable = false;
			log.error("[FrostDragon] The vanilla parts cannot be moved on this server version; arrows can hit them where the dragon was first seen.", e);
		}
	}

	// --- in the air ------------------------------------------------------------------------------------------------------------------------------------

	private void fly(Vector to, double speed, double agility) {
		Vector want = to.clone().subtract(pos);
		if (want.lengthSquared() > 0.01) want.normalize().multiply(speed);
		vel.multiply(1 - agility).add(want.multiply(agility));
		pos.add(vel);
		look(vel, 5);
	}

	private void look(Vector to, float most) {
		if (to.getX() * to.getX() + to.getZ() * to.getZ() > 1e-4) yaw = turned(yaw, yawOf(to), most);
		if (to.lengthSquared() > 1e-4) pitch = turned(pitch, (float) Math.clamp(-Math.toDegrees(Math.atan2(to.getY(), Math.hypot(to.getX(), to.getZ()))), -30, 45), 2.5f);
	}

	private static float yawOf(Vector to) {
		return (float) Math.toDegrees(Math.atan2(-to.getX(), to.getZ()));
	}

	static float turned(float from, float to, float most) {
		float off = ((to - from) % 360 + 540) % 360 - 180;
		return from + Math.clamp(off, -most, most);
	}

	/** Round the island, outside the pillars; out of their ring first climbs above them. */
	private void orbit() {
		double out = Math.hypot(pos.getX(), pos.getZ());
		if (out < 55 && pos.getY() < ground + OVER - 6) {
			Vector up = facing().multiply(10).setY(24);
			fly(pos.clone().add(up), 0.9, 0.07);
		} else {
			double angle = Math.atan2(pos.getZ(), pos.getX()) + 0.35;
			double high = out < 55 ? OVER : HIGH + 6 * Math.sin(age / 40.0);
			fly(new Vector(Math.cos(angle) * RING, ground + high, Math.sin(angle) * RING), raging ? 1.2 : 1, 0.06);
		}
		model.stance(since / 100 % 2 == 0 ? "fly" : "glide");
		if (since % 56 == 20) sound(at(), Sound.ENTITY_ENDER_DRAGON_FLAP, 5, 0.6f);
		if (since < (raging ? 60 : !crystals.isEmpty() ? 140 : 90) || out < 60) return;
		Player victim = anyone();
		if (canBeHurt() && (passes <= 0 || raging && age >= zeroAt)) approach(victim);
		else if (victim != null) {
			if (canBeHurt() && diving) {
				if (aimed(victim) || since > 220) startAim(victim);
			} else startBomb(victim);
		}
	}

	/** Icicles fall all along its way over the island. */
	private void startBomb(Player victim) {
		go(Act.BOMB);
		passes--;
		from = pos.clone();
		target = victim.getLocation().toVector();
		way = target.clone().subtract(from).setY(0).normalize();
		gone = 0;
		cry(1);
		model.stance("glide");
	}

	private void bomb() {
		Vector end = target.clone().add(way.clone().multiply(75)).setY(ground + OVER);
		Vector over = pos.clone().add(way.clone().multiply(20));
		double aside = end.clone().subtract(over).setY(0).dot(new Vector(-way.getZ(), 0, way.getX()));
		fly(over.add(new Vector(-way.getZ(), 0, way.getX()).multiply(aside)).setY(ground + OVER), raging ? 1.5 : 1.25, 0.08);
		var random = ThreadLocalRandom.current();
		if (since % 4 == 0 && Math.hypot(pos.getX(), pos.getZ()) < 60)
			for (int side = -1; side <= 1; side++) {
				Vector at = pos.clone().add(new Vector(-way.getZ(), 0, way.getX()).multiply(side * 4.5 + random.nextDouble(-1.2, 1.2)));
				icicle(at.getX(), at.getZ());
			}
		if (end.clone().subtract(pos).setY(0).dot(way) < 3 || since > 260) go(Act.ORBIT);
	}

	/** @return whether a dive from here through them passes between the pillars */
	private boolean aimed(Player victim) {
		return isFree(pos, victim.getLocation().toVector());
	}

	/** The pillars stand on the same places in every End. */
	static boolean isFree(Vector from, Vector through) {
		Vector way = through.clone().subtract(from).setY(0);
		if (way.lengthSquared() < 1) return false;
		way.normalize();
		for (int i = 0; i < 10; i++) {
			double a = 2 * (-Math.PI + Math.PI / 10 * i);
			Vector to = new Vector(42 * Math.cos(a), 0, 42 * Math.sin(a)).subtract(from).setY(0);
			if (Math.abs(to.getX() * way.getZ() - to.getZ() * way.getX()) < CLEAR) return false;
		}
		return true;
	}

	private void startAim(Player victim) {
		go(Act.AIM);
		passes--;
		target = victim.getLocation().toVector();
		cry(1.4f);
		model.stance("fly");
		struck.add(victim.getUniqueId()); // whom it follows until it has made up its mind
	}

	/** It turns to its victim, and a line of ice runs over the ground where it will come down. */
	private void aim() {
		vel.multiply(0.9);
		pos.add(vel);
		if (since < AIM_LOCK) for (Player p : players()) if (struck.contains(p.getUniqueId())) target = p.getLocation().toVector();
		way = target.clone().subtract(pos).setY(0).normalize();
		look(target.clone().subtract(pos), 7);
		if (since % 4 == 0) line(since >= AIM_LOCK);
		if (since == AIM_LOCK) sound(target.toLocation(world), Sound.BLOCK_GLASS_BREAK, 3, 0.5f);
		if (since < AIM_LASTS) return;
		from = pos.clone();
		gone = 0;
		go(Act.DIVE);
		model.stance("dive");
		sound(at(), Sound.ENTITY_BREEZE_WIND_BURST, 6, 0.5f);
		sound(target.toLocation(world), Sound.ENTITY_ENDER_DRAGON_GROWL, 4, 1.4f);
	}

	private void line(boolean sure) {
		Vector side = new Vector(-way.getZ(), 0, way.getX());
		var dust = new Particle.DustOptions(sure ? Color.fromRGB(0xF2FCFF) : Color.fromRGB(0x5FB8FF), 2.2f);
		for (double d = -34; d <= 34; d += 1.2)
			for (double s : new double[]{-4, 0, 4}) {
				Vector at = target.clone().add(way.clone().multiply(d)).add(side.clone().multiply(s));
				double y = floor(at.getX(), at.getZ());
				if (y > world.getMinHeight() + 2) world.spawnParticle(Particle.DUST, at.getX(), y + 0.2, at.getZ(), 1, 0.15, 0, 0.15, 0, dust, true);
			}
	}

	private void dive() {
		double before = target.clone().subtract(from).setY(0).length();
		gone += raging ? 2.5 : 2.1;
		Vector next = from.clone().add(way.clone().multiply(gone));
		next.setY(height(gone, before, from.getY(), target.getY() - BODY + 3.6));
		vel = next.clone().subtract(pos);
		pos = next;
		look(vel, 12);
		for (Player p : players()) {
			Vector to = p.getLocation().toVector().subtract(pos);
			double along = to.dot(way), aside = Math.abs(to.getX() * way.getZ() - to.getZ() * way.getX());
			if (along < -14 || along > 15 || aside > 4 || Math.abs(to.getY() + 1 - BODY) > 5.5 || !struck.add(p.getUniqueId())) continue;
			hit(p, DIVE, DamageType.MOB_ATTACK, CHILL);
			p.setVelocity(way.clone().multiply(1.5).setY(DIVE_UP));
		}
		if (Math.abs(gone - before) < 26 && since % 2 == 0) {
			double y = floor(pos.getX(), pos.getZ());
			if (y > world.getMinHeight() + 2) FrozenFight.ground(new Location(world, pos.getX(), y + 0.1, pos.getZ()), 40, 2.5);
		}
		if (gone < before + AFTER) return;
		// a raging one turns and comes again
		go(Act.ORBIT);
		if (raging && passes > 0) since = 40;
	}

	/** Its feet on a dive: down to the ground at its target and up again behind it. */
	static double height(double gone, double before, double high, double low) {
		double part = gone < before ? (before - gone) / before : (gone - before) / AFTER;
		return low + (gone < before ? high - low : HIGH + BODY) * part * part;
	}

	// --- between the air and the ground ------------------------------------------------------------------------------------------------------------------

	private void approach(@Nullable Player victim) {
		go(Act.APPROACH);
		spot = spot(victim);
		model.stance("glide");
	}

	/** Over the pillars to the middle of the island, and down there. */
	private void approach() {
		Vector over = spot.toVector().add(new Vector(0, LIFT, 0));
		double away = over.clone().subtract(pos).setY(0).length();
		double haste = slain ? 1.5 : 1;
		if (away > 26 && pos.getY() > ground + 18) {
			fly(over.clone().setY(ground + OVER), 1.2 * haste, 0.08);
			return;
		}
		double left = over.distance(pos);
		fly(over, Math.clamp(left * 0.07, 0.3, 1) * haste, 0.12);
		if (left < 9) model.stance("fly");
		if (left > 1.5 && since < 400) return;
		// The animation comes down by itself, from where it is now to the spot.
		pos = spot.toVector();
		vel = new Vector();
		go(Act.LAND);
		model.stance("idle");
		model.play("land");
		sound(at(), Sound.ENTITY_ENDER_DRAGON_FLAP, 5, 0.5f);
		later(20, () -> sound(at(), Sound.ENTITY_ENDER_DRAGON_FLAP, 5, 0.5f));
		Runnable close = FrozenModel.circle(spot, 3.4f);
		circles.add(close);
		later(LAND_HIND, () -> {
			if (circles.remove(close)) close.run();
			shock(at(), 6);
			if (!slain) crash(9, LANDING);
		});
		later(LAND_FRONT, () -> shock(ahead(3), 7));
		later(LAND_LASTS, () -> {
			if (slain) die();
			else {
				go(Act.GROUND);
				moves = raging ? 4 : 3;
				busy = 0;
			}
		});
	}

	/** Even ground near the middle, beside the portal and far enough from the pillars for its wings; its front to that player. */
	private Location spot(@Nullable Player victim) {
		var random = ThreadLocalRandom.current();
		Location best = null;
		double least = Double.MAX_VALUE;
		for (int i = 0; i < 24; i++) {
			double a = random.nextDouble(2 * Math.PI), d = random.nextDouble(9, 15), low = Double.MAX_VALUE, high = -Double.MAX_VALUE;
			double x = Math.cos(a) * d, z = Math.sin(a) * d;
			for (int k = 0; k < 8; k++) {
				double y = floor(x + Math.cos(k * Math.PI / 4) * 4, z + Math.sin(k * Math.PI / 4) * 4);
				low = Math.min(low, y);
				high = Math.max(high, y);
			}
			if (high - low >= least) continue;
			least = high - low;
			best = new Location(world, x, Math.max(low, high - 1), z);
		}
		if (victim != null) best.setDirection(victim.getLocation().toVector().subtract(best.toVector()).setY(0));
		return best;
	}

	private void takeOff() {
		go(Act.TAKEOFF);
		model.stance("fly");
		model.play("takeoff");
		later(15, () -> {
			sound(at(), Sound.ENTITY_ENDER_DRAGON_FLAP, 5, 0.5f);
			burst(at(), 80, 3);
		});
		later(TAKEOFF_LASTS, () -> {
			if (slain) return;
			pos.add(new Vector(0, LIFT, 0));
			vel = facing().multiply(0.3).setY(0.4);
			passes = raging ? 2 : ThreadLocalRandom.current().nextInt(1, 3);
			go(Act.ORBIT);
		});
	}

	// --- on the ground -----------------------------------------------------------------------------------------------------------------------------------

	private void stand() {
		pitch = turned(pitch, 0, 3);
		if (since < busy) return;
		Player victim = players().stream().min(Comparator.comparingDouble(p -> p.getLocation().toVector().distanceSquared(pos))).orElse(null);
		if (victim != null) look(victim.getLocation().toVector().subtract(pos).setY(0), raging ? 4 : 3);
		if (since < busy + (raging ? REST_RAGE : REST)) return;
		if (raging && age >= zeroAt) {
			zero();
			return;
		}
		if (moves <= 0 || victim == null) {
			takeOff();
			return;
		}
		Vector to = victim.getLocation().toVector().subtract(pos);
		boolean close = to.length() < 10;
		if (!close && Math.abs(turned(yaw, yawOf(to), 180) - yaw) > 40 && since < busy + 80) return; // still turning
		moves--;
		String next = close ? last.equals("gust") ? "roar" : "gust" : last.equals("breath") ? "roar" : "breath";
		last = next;
		switch (next) {
			case "gust" -> gust();
			case "roar" -> roar();
			default -> breath();
		}
		for (Player p : players()) if (p.getLocation().toVector().distance(pos) > 26) hunted(p, p.getLocation(), 3); // shooting from afar is not safe either
	}

	private void act(String animation, int lasts) {
		model.play(animation);
		since = 0;
		busy = lasts;
	}

	/** Sweeps the ground from its left to its right, and what it touched stays frozen. */
	private void breath() {
		act("breath", BREATH_LASTS);
		sound(at(), Sound.ENTITY_BREEZE_INHALE, 5, 0.5f);
		inMove(BREATH_FROM - 2, () -> sound(at(), Sound.ENTITY_ENDER_DRAGON_SHOOT, 5, 0.5f));
		struck.clear();
		for (int t = BREATH_FROM; t <= BREATH_TO; t++) {
			float off = sweep(t);
			boolean even = t % 2 == 0, fourth = t % 4 == 0;
			inMove(t, () -> {
				Vector out = direction(yaw + off);
				Location foot = pos.clone().add(out.clone().multiply(17)).toLocation(world);
				if (even) for (double d = 0; d < 15; d += 1.5) {
					Vector at = pos.clone().add(out.clone().multiply(16 + d));
					Vector side = new Vector(-out.getZ(), 0, out.getX()).multiply(ThreadLocalRandom.current().nextDouble(-2, 2));
					world.spawnParticle(Particle.SNOWFLAKE, at.getX() + side.getX(), pos.getY() + 0.5, at.getZ() + side.getZ(), 0, out.getX(), 0.15, out.getZ(), 0.5, null, true);
				}
				if (fourth) {
					sound(foot, Sound.BLOCK_POWDER_SNOW_BREAK, 3, 0.6f);
					for (double d = 14; d <= 30; d += 4) freeze(pos.clone().add(out.clone().multiply(d)));
				}
				for (Player p : players()) {
					Vector to = p.getLocation().toVector().subtract(pos);
					if (inBreath(to, yaw + off) && struck.add(p.getUniqueId())) {
						hit(p, BREATH, frost(), CHILL_BREATH);
						p.setVelocity(p.getVelocity().add(out.clone().multiply(0.6).setY(0.25)));
					}
				}
			});
		}
	}

	/** Degrees to its right at that tick of the breath. */
	static float sweep(int tick) {
		return -30 + 63f * (tick - BREATH_FROM) / (BREATH_TO - BREATH_FROM);
	}

	static boolean inBreath(Vector to, float yaw) {
		double far = Math.hypot(to.getX(), to.getZ());
		if (far < 10 || far > 31 || to.getY() < -4 || to.getY() > 4) return false;
		return Math.abs(turned(yaw, yawOf(to), 180) - yaw) < 8;
	}

	private void freeze(Vector at) {
		double y = floor(at.getX(), at.getZ());
		if (Math.abs(y - pos.getY()) < 8) frosts.add(new Frost(new Location(world, at.getX(), y, at.getZ()), age + 120));
	}

	/** Both wings, twice, and now and then the second one throws high into the air. Who stands behind something solid keeps standing. */
	private void gust() {
		act("gust", GUST_LASTS);
		boolean high = ThreadLocalRandom.current().nextInt(raging ? 2 : 3) == 0;
		sound(at(), Sound.ENTITY_BREEZE_CHARGE, 5, high ? 1.2f : 0.5f); // to be told apart by ear
		for (int t : new int[]{GUST_1, GUST_2}) inMove(t, () -> {
			sound(at(), Sound.ENTITY_BREEZE_WIND_BURST, 6, 0.5f);
			sound(at(), Sound.ENTITY_ENDER_DRAGON_FLAP, 6, 0.5f);
			for (int i = 0; i < 48; i++) {
				Vector out = direction(i * 7.5f);
				world.spawnParticle(Particle.CLOUD, pos.getX() + out.getX() * 4, pos.getY() + 1, pos.getZ() + out.getZ() * 4, 0, out.getX(), 0.05, out.getZ(), 1.4, null, true);
			}
			Location chest = chest();
			boolean toss = high && t == GUST_2;
			Map<Player, Vector> thrown = new HashMap<>();
			for (Player p : players()) {
				Vector to = p.getEyeLocation().toVector().subtract(chest.toVector());
				if (to.length() > 28 || world.rayTraceBlocks(chest, to, to.length(), FluidCollisionMode.NEVER, true) != null) continue;
				p.setNoDamageTicks(0);
				hit(p, GUST, DamageType.MOB_ATTACK, 0);
				thrown.put(p, to.setY(0).normalize().multiply(toss ? 1.2 : 2.1).setY(toss ? TOSS_UP : GUST_UP));
			}
			if (t == GUST_2) {
				shock(ahead(3), 6);
				crash(8, LANDING);
			}
			thrown.forEach(Player::setVelocity); // last, or the crash holds them down
		});
	}

	/** Icicles for everybody while it cries, and its front legs come down at the end. */
	private void roar() {
		act("roar", ROAR_LASTS);
		inMove(ROAR_CRY, () -> {
			cry(0.8f);
			for (Player p : players()) hunted(p, p.getLocation(), raging ? 5 : 4);
		});
		inMove(ROAR_HIT, () -> {
			shock(ahead(3), 9);
			crash(10, ROAR);
		});
	}

	/** The whole island freezes. Only the shadow of an ice pillar saves, and each time there is one less. */
	private void zero() {
		act("zero", ZERO_LASTS);
		zeroAt = age + ZERO_LASTS + ZERO_EVERY;
		last = "zero";
		List<Location> pillars = new ArrayList<>();
		int count = Math.max(1, 4 - zeros++);
		double turn = ThreadLocalRandom.current().nextDouble(2 * Math.PI);
		for (int i = 0; i < 12 && pillars.size() < count; i++) {
			double a = turn + 2 * Math.PI * (pillars.size() + i / 12.0) / count;
			double x = pos.getX() + Math.cos(a) * PILLAR, z = pos.getZ() + Math.sin(a) * PILLAR, y = floor(x, z);
			if (Math.abs(y - pos.getY()) < 7 || i == 11 && pillars.isEmpty()) pillars.add(new Location(world, x, y, z));
		}
		pillars.forEach(this::raise);
		for (Player p : players()) p.sendActionBar(ColorUtils.chat("&b&l절대영도! &f얼음 기둥 뒤로 숨으세요."));
		sound(at(), Sound.BLOCK_BEACON_ACTIVATE, 6, 0.5f);
		for (int t = 10; t < ZERO_BURST; t += 5) {
			int now = t;
			inMove(t, () -> {
				if (now % 10 == 0) sound(at(), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 6, 0.5f + now / (float) ZERO_BURST);
				for (int i = 0; i < 24; i++) {
					Vector in = direction(ThreadLocalRandom.current().nextFloat() * 360).multiply(18);
					world.spawnParticle(Particle.SNOWFLAKE, pos.getX() + in.getX(), pos.getY() + ThreadLocalRandom.current().nextDouble(8), pos.getZ() + in.getZ(), 0, -in.getX(), 0, -in.getZ(), 0.06, null, true);
				}
				for (Location pillar : pillars) { // where it is safe
					Vector out = pillar.toVector().subtract(pos).setY(0).normalize();
					for (double d = 2; d < 7; d += 1) world.spawnParticle(Particle.SOUL_FIRE_FLAME, pillar.clone().add(out.clone().multiply(d)).add(0, 0.2, 0), 1, 0.5, 0, 0.5, 0);
				}
			});
		}
		inMove(ZERO_BURST, () -> {
			cry(0.6f);
			sound(at(), Sound.ENTITY_WARDEN_SONIC_BOOM, 8, 0.5f);
			sound(at(), Sound.ENTITY_GENERIC_EXPLODE, 8, 0.5f);
			for (int i = 0; i < 90; i++) {
				Vector out = direction(i * 4);
				for (double y : new double[]{0.5, 3}) world.spawnParticle(Particle.SNOWFLAKE, pos.getX() + out.getX() * 6, pos.getY() + y, pos.getZ() + out.getZ() * 6, 0, out.getX(), 0, out.getZ(), 2.2, null, true);
			}
			for (Player p : players()) {
				if (pillars.stream().anyMatch(c -> isCovered(pos, p.getLocation().toVector(), c.toVector()))) {
					p.playSound(p.getLocation(), Sound.BLOCK_GLASS_BREAK, 1, 0.6f);
					continue;
				}
				p.setNoDamageTicks(0);
				hit(p, ZERO, frost(), CHILL_ZERO);
				p.setFreezeTicks(Math.max(p.getFreezeTicks(), 200));
			}
		});
		later(ZERO_BURST + 6, () -> {
			pillars.forEach(c -> {
				burst(c.clone().add(0, 2, 0), 120, 1.6);
				sound(c, Sound.BLOCK_GLASS_BREAK, 3, 0.5f);
			});
			ice.forEach(Entity::remove);
			ice.clear();
		});
	}

	/** @return whether that pillar stands between the two, close enough in front of the player to throw its shadow on them */
	static boolean isCovered(Vector from, Vector player, Vector pillar) {
		Vector way = player.clone().subtract(from).setY(0), to = pillar.clone().subtract(from).setY(0);
		double far = way.length();
		if (far < 1) return false;
		way.multiply(1 / far);
		double along = to.dot(way);
		return along < far && far - along < 8 && Math.abs(to.getX() * way.getZ() - to.getZ() * way.getX()) < 2.2;
	}

	/** A picture without a block: three crystals of ice that grow out of the ground. */
	private void raise(Location at) {
		sound(at, Sound.BLOCK_GLASS_BREAK, 3, 0.5f);
		FrozenFight.ground(at.clone().add(0, 0.1, 0), 80, 1.5);
		float[][] shards = {{3.2f, 7.5f, 0, 0}, {2, 5, 0.22f, 1.1f}, {1.8f, 4, -0.25f, -1.2f}}; // width, height, lean, aside
		for (float[] s : shards) ice.add(world.spawn(at, BlockDisplay.class, d -> {
			d.setPersistent(false);
			d.setBlock(Material.PACKED_ICE.createBlockData());
			d.setBrightness(new Display.Brightness(15, 15));
			d.setViewRange(3);
			d.setTransformation(shard(s, 0.01f));
			later(2, () -> { // the client has to know it small before it grows
				d.setInterpolationDelay(0);
				d.setInterpolationDuration(14);
				d.setTransformation(shard(s, 1));
			});
		}));
	}

	private static Transformation shard(float[] s, float grown) {
		var turn = new Quaternionf().rotateZ(s[2]).rotateY(0.6f + s[3]);
		var corner = turn.transform(new Vector3f(-s[0] / 2, -0.5f, -s[0] / 2)).add(s[3], 0, 0);
		return new Transformation(corner, turn, new Vector3f(s[0], s[1] * grown, s[0]), new Quaternionf());
	}

	// --- the end -----------------------------------------------------------------------------------------------------------------------------------------

	private void fall() {
		if (act == Act.LAND) return; // it dies when it is down
		boolean landed = act == Act.GROUND || act == Act.TAKEOFF && since < 15;
		later.clear();
		circles.forEach(Runnable::run);
		circles.clear();
		ice.forEach(Entity::remove);
		ice.clear();
		frosts.clear();
		if (landed) {
			die();
			return;
		}
		if (act == Act.TAKEOFF) pos.add(new Vector(0, LIFT * since / TAKEOFF_LASTS, 0)); // as high as the animation has come
		cry(0.6f);
		spot = spot(null);
		spot.setYaw(yaw);
		go(Act.FALL);
		model.stance("glide");
	}

	/** Its own way of dying next to the vanilla one, which opens the portal and lets go of the experience. */
	private void die() {
		go(Act.DEAD);
		clear();
		model.die();
		world.getPlayers().forEach(p -> p.stopSound(Sound.ITEM_ELYTRA_FLYING));
		sound(at(), Sound.ENTITY_ENDER_DRAGON_GROWL, 8, 0.5f);
		for (int t : new int[]{47, 62, 135}) later(t, () -> shock(at(), 5));
		for (int t : new int[]{84, 108, 140}) later(t, () -> sound(heart(1), Sound.ENTITY_WARDEN_HEARTBEAT, 5, 0.5f));
		later(104, () -> sound(at(), Sound.ENTITY_ENDER_DRAGON_AMBIENT, 6, 0.5f)); // it looks up once more
		later(SCATTER, () -> FrostDragonModel.scatter(at()));
		later(SCATTER + 2, model::close); // the pieces are there by now
		for (int t : new int[]{20, 52, 84, 112, 136, 152, 164}) later(SCATTER + t, () -> sound(heart(1), Sound.ENTITY_WARDEN_HEARTBEAT, 5, 0.7f));
		for (int t = 10; t < HEART; t += 2) blow(t);
		later(SCATTER + HEART, this::goOut);
		dragon.setAI(true);
		dragon.setHealth(0);
		List<Player> slayers = world.getPlayers().stream().filter(p -> isNear(p) && FrozenSeal.plays(p)).toList(); // whoever broke the crystals counts too
		slayers.forEach(p -> Advancements.grant(p, "frost_dragon_kill"));
		FrozenBoss.proclaim("서리 드래곤", slayers.stream().map(Player::getName).toList());
	}

	/** Where its heart is while it lies there, and above that while it rises. */
	private Location heart(double high) {
		return at().add(at().getDirection().multiply(5)).add(0, high, 0);
	}

	/** The wind that takes it: snow in two arms around the heart, narrower and higher all the time. */
	private void blow(int t) {
		double part = t / (double) HEART;
		later(SCATTER + t, () -> {
			for (int arm = 0; arm < 2; arm++) for (int i = 0; i < 6; i++) {
				double q = t * 0.09 + arm * Math.PI + i * 0.12, wide = 17 * (1 - part) + 2 + i * 0.5, high = 1 + i * (1.2 + 2 * part);
				world.spawnParticle(i % 3 == 0 ? Particle.END_ROD : Particle.SNOWFLAKE, heart(high).add(Math.cos(q) * wide, 0, Math.sin(q) * wide), 2, 0.6, 0.5, 0.6, 0.02, null, true);
			}
			if (t % 10 == 0) sound(at(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 4, 0.5f + (float) part);
			if (t % 40 == 10) sound(at(), Sound.ENTITY_BREEZE_IDLE_AIR, 5, 0.5f);
		});
	}

	/** Its heart bursts, and then there is nothing left but snow. */
	private void goOut() {
		Location heart = heart(7), sky = at().add(0, 34, 0);
		burst(heart, 300, 1);
		world.spawnParticle(Particle.END_ROD, heart, 400, 0.2, 0.2, 0.2, 0.7, null, true);
		shock(at(), 8);
		sound(heart, Sound.ENTITY_GENERIC_EXPLODE, 10, 0.5f);
		sound(heart, Sound.BLOCK_GLASS_BREAK, 10, 0.5f);
		sound(heart, Sound.BLOCK_BELL_RESONATE, 10, 0.5f);
		circles.add(FrozenModel.circle(sky, 14)); // closed by clear()
		for (int t = 0; t < SNOW; t += 2) later(t, () -> {
			for (Player p : world.getPlayers()) if (isNear(p)) p.spawnParticle(Particle.SNOWFLAKE, p.getLocation().add(0, 7, 0), 14, 12, 4, 12, 0);
		});
	}

	// --- small things ------------------------------------------------------------------------------------------------------------------------------------

	private void hunted(Player p, Location before, int waves) {
		icicle(p.getLocation().getX(), p.getLocation().getZ());
		chase(p, before, waves - 1);
	}

	private void chase(Player p, Location before, int waves) {
		if (waves > 0) inMove(FrozenFight.WAVE, () -> {
			Location now = p.getLocation();
			if (now.getWorld() != world || !FrozenSeal.stands(p)) return;
			Vector to = now.toVector().add(FrozenFight.ahead(before.toVector(), now.toVector()));
			icicle(to.getX(), to.getZ());
			chase(p, now, waves - 1);
		});
	}

	/** The same as the king's, on the highest ground there. */
	private void icicle(double x, double z) {
		double y = floor(x, z);
		if (y <= world.getMinHeight() + 2) return; // nothing but the void
		Location at = new Location(world, x, y, z, ThreadLocalRandom.current().nextFloat() * 360, 0);
		Runnable close = FrozenModel.circle(at, 0.9f);
		circles.add(close);
		sound(at, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, 0.6f);
		later(FrozenFight.WARN, () -> FrozenModel.once(at, FrozenModel.ICICLE, "fall", 1));
		later(FrozenFight.WARN + FrozenFight.FALL, () -> {
			if (circles.remove(close)) close.run();
			burst(at, 25, 0.8);
			sound(at, Sound.BLOCK_GLASS_BREAK, 1.6f, 0.5f);
			if (slain) return;
			for (Player p : players()) if (p.getLocation().distanceSquared(at) <= 1.9 * 1.9) hit(p, ICICLE, frost(), CHILL);
		});
	}

	/** Everybody who stands so near its feet, unless they jump. */
	private void crash(double within, double damage) {
		for (Player p : players()) {
			Vector to = p.getLocation().toVector().subtract(pos);
			if (Math.hypot(to.getX(), to.getZ()) > within || to.getY() > 1.2 && !p.isOnGround() || Math.abs(to.getY()) > 5) continue;
			hit(p, damage, DamageType.MOB_ATTACK, 0);
			p.setVelocity(p.getVelocity().add(to.setY(0).normalize().multiply(0.9).setY(0.6)));
		}
	}

	private void hit(Player victim, double damage, DamageType type, int chill) {
		double before = victim.getHealth() + victim.getAbsorptionAmount();
		victim.damage(damage, DamageSource.builder(type).withCausingEntity(dragon).withDirectEntity(dragon).build());
		if (chill > 0 && victim.getHealth() + victim.getAbsorptionAmount() < before) frozen.chill(victim, chill); // not through a shield
	}

	private void cold() {
		if (age % 3 == 0) world.spawnParticle(Particle.SNOWFLAKE, chest(), 6, 3, 2, 3, 0.02, null, true);
		frosts.removeIf(f -> f.until < age);
		if (age % 5 == 0) for (Frost f : frosts) world.spawnParticle(Particle.SNOWFLAKE, f.at.clone().add(0, 0.2, 0), 4, 1.4, 0.1, 1.4, 0.01);
		if (age % 20 != 0 || slain) return;
		for (Player p : players()) if (frosts.stream().anyMatch(f -> f.at.distanceSquared(p.getLocation()) < 2.4 * 2.4)) {
			frozen.chill(p, 4);
			p.setFreezeTicks(Math.max(p.getFreezeTicks(), 60));
		}
	}

	private void cry(float pitch) {
		sound(at(), Sound.ENTITY_ENDER_DRAGON_GROWL, 8, pitch * 0.8f);
		sound(at(), Sound.ENTITY_WARDEN_ROAR, 5, pitch * 0.7f);
	}

	private Location at() {
		return pos.toLocation(world);
	}

	private Location ahead(double far) {
		return at().add(facing().multiply(far)).add(0, 0.1, 0);
	}

	private Location chest() {
		return at().add(facing().multiply(2)).add(0, act.compareTo(Act.LAND) < 0 || act == Act.FALL ? BODY : 5, 0);
	}

	private Vector facing() {
		return direction(yaw);
	}

	private static Vector direction(float yaw) {
		return new Vector(-Math.sin(Math.toRadians(yaw)), 0, Math.cos(Math.toRadians(yaw)));
	}

	/** Where somebody could stand on the highest block there. */
	private double floor(double x, double z) {
		return world.getHighestBlockYAt((int) Math.floor(x), (int) Math.floor(z), HeightMap.MOTION_BLOCKING) + 1;
	}

	/** Whom it goes for. */
	private List<Player> players() {
		return world.getPlayers().stream().filter(p -> isNear(p) && FrozenSeal.stands(p)).toList();
	}

	private @Nullable Player anyone() {
		List<Player> here = players();
		return here.isEmpty() ? null : here.get(ThreadLocalRandom.current().nextInt(here.size()));
	}
}
