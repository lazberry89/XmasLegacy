package org.lazberry.xmaslegacy.wild.frozen;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.knockout.KnockoutPlayer;
import org.lazberry.xmaslegacy.utils.ColorUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The round wall of ice around a fight. Who is inside when it goes up stays inside, and nobody else gets in: to the bottom of the world and to its top.
 * What the players see is only a picture of a wall; {@link #tick} and {@link FrozenSealListener} do the holding.
 */
public final class FrozenSeal {
	static final double RADIUS = 24;
	static final int GROW = 30, MELT = 20; // as long as the wall's animations
	private static final int SEEN_WITHIN = 80;

	/** Empty on servers where he never wakes. Main thread only. */
	private static final List<FrozenSeal> UP = new ArrayList<>();

	private final Location home;
	private final Set<UUID> members = new HashSet<>();
	private final Map<UUID, Location> allowed = new HashMap<>(); // where each one last was on the right side
	private final FrozenModel.Wall wall;
	private int age;

	FrozenSeal(Location home, Collection<Player> inside) {
		this.home = home.clone();
		inside.forEach(p -> members.add(p.getUniqueId()));
		UP.add(this);
		wall = FrozenModel.wall(home, RADIUS);
		show();
		sound(Sound.BLOCK_BEACON_ACTIVATE, 0.6f);
		sound(Sound.ENTITY_ELDER_GUARDIAN_CURSE, 0.7f);
	}

	/** Whoever comes near sees it, however late. */
	private void show() {
		for (Player p : Bukkit.getOnlinePlayers())
			wall.show(p, !p.isDead() && p.getWorld() == home.getWorld() && p.getLocation().distanceSquared(home) < SEEN_WITHIN * SEEN_WITHIN);
	}

	// --- who and where -------------------------------------------------------------------------------------------------------------------------------

	/** @return whether a standing seal is between these two */
	public static boolean between(@NotNull Location a, @NotNull Location b) {
		for (FrozenSeal seal : UP) if (seal.isInside(a) != seal.isInside(b)) return true;
		return false;
	}

	/** @return the seal that forbids this player to be there, or null */
	static @Nullable FrozenSeal forbidding(Player p, Location there) {
		if (!plays(p)) return null;
		for (FrozenSeal seal : UP) if (seal.isInside(there) != seal.has(p)) return seal;
		return null;
	}

	/** Out for good, also when they come back alive. */
	static void leave(Player p) {
		for (FrozenSeal seal : UP) {
			seal.members.remove(p.getUniqueId());
			seal.wall.show(p, false); // their game forgets it when they come back
		}
	}

	boolean isInside(Location at) {
		return isAround(home, at);
	}

	static boolean isAround(Location home, Location at) {
		if (at.getWorld() != home.getWorld()) return false;
		double x = at.getX() - home.getX(), z = at.getZ() - home.getZ();
		return x * x + z * z < RADIUS * RADIUS;
	}

	boolean has(Player p) {
		return members.contains(p.getUniqueId());
	}

	/** Staff in creative and spectators go where they want. */
	static boolean plays(Player p) {
		return p.getGameMode() == GameMode.SURVIVAL || p.getGameMode() == GameMode.ADVENTURE;
	}

	/** @return whether they can still fight: alive, here and not knocked out */
	static boolean stands(Player p) {
		return p.isOnline() && !p.isDead() && plays(p) && !KnockoutPlayer.isKnockedOut(p);
	}

	boolean isLost() {
		return members.stream().map(Bukkit::getPlayer).noneMatch(p -> p != null && stands(p));
	}

	// --- holding -------------------------------------------------------------------------------------------------------------------------------------

	void tick() {
		if (++age % 10 == 0) show();
		for (UUID id : List.copyOf(members)) { // taken out of the world some way that asks nobody
			Player p = Bukkit.getPlayer(id);
			if (p != null && p.getWorld() != home.getWorld() && !p.isDead() && plays(p)) p.teleport(allowed.getOrDefault(id, home));
		}
		for (Player p : home.getWorld().getPlayers()) {
			if (p.isDead() || !plays(p)) continue;
			if (isInside(p.getLocation()) == has(p)) allowed.put(p.getUniqueId(), p.getLocation());
			else bringBack(p);
			double off = Math.abs(p.getLocation().toVector().subtract(home.toVector()).setY(0).length() - RADIUS);
			if (age % 8 == 0 && off < 8) glitter(p);
		}
		double r = RADIUS + 8;
		var box = BoundingBox.of(home, r, 0, r).expand(0, 320, 0);
		for (Entity e : home.getWorld().getNearbyEntities(box, e -> e instanceof Projectile || e instanceof Item)) {
			Player by = e instanceof Projectile p ? p.getShooter() instanceof Player s ? s : null
					: e.getTicksLived() < 100 && ((Item) e).getThrower() != null ? Bukkit.getPlayer(((Item) e).getThrower()) : null;
			if (by == null || !plays(by) || e instanceof AbstractArrow a && a.isInBlock()) continue;
			if (isInside(e.getLocation()) != has(by)) bounce(e, has(by));
		}
	}

	private void bringBack(Player p) {
		boolean in = has(p);
		Location to = allowed.get(p.getUniqueId());
		if (to == null || to.getWorld() != home.getWorld() || isInside(to) != in) to = in ? home : outside(p.getLocation()); // joined or came back to life in here
		to = to.clone();
		to.setYaw(p.getYaw());
		to.setPitch(p.getPitch());
		p.leaveVehicle();
		p.teleport(to);
		Vector way = away(p.getLocation()).multiply(in ? -0.4 : 0.4);
		p.setVelocity(way.setY(0.1));
		refuse(p);
	}

	void refuse(Player p) {
		p.sendActionBar(ColorUtils.chat(has(p) ? "&b봉인이 풀리기 전에는 나갈 수 없습니다." : "&b봉인된 전투에는 들어갈 수 없습니다."));
		p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_HIT, SoundCategory.HOSTILE, 1, 0.5f);
	}

	private Location outside(Location from) {
		Location at = home.clone().add(away(from).multiply(RADIUS + 2));
		Location ground = FrozenGround.near(at, 12);
		return ground != null ? ground : at.getWorld().getHighestBlockAt(at).getLocation().add(0.5, 1, 0.5);
	}

	private Vector away(Location at) {
		Vector way = at.toVector().subtract(home.toVector()).setY(0);
		return way.lengthSquared() < 0.01 ? new Vector(1, 0, 0) : way.normalize();
	}

	/** Back to its own side: nothing thrown is lost. */
	private void bounce(Entity e, boolean in) {
		Vector way = away(e.getLocation());
		Location at = home.clone().add(way.clone().multiply(RADIUS + (in ? -0.5 : 0.5)));
		at.setY(e.getLocation().getY());
		e.teleport(at);
		e.setVelocity(way.multiply(in ? -0.15 : 0.15));
		at.getWorld().spawnParticle(Particle.SNOWFLAKE, at, 8, 0.2, 0.2, 0.2, 0.05);
	}

	/** Also for Bedrock players, who do not see the wall. */
	private void glitter(Player p) {
		Vector way = away(p.getLocation());
		double angle = Math.atan2(way.getZ(), way.getX());
		for (double a = -0.3; a <= 0.3; a += 0.06)
			for (double y = 0.2; y < 4; y += 0.9)
				p.spawnParticle(Particle.SNOWFLAKE, new Location(home.getWorld(), home.getX() + Math.cos(angle + a) * RADIUS, p.getY() + y, home.getZ() + Math.sin(angle + a) * RADIUS), 1, 0.1, 0.2, 0.1, 0);
	}

	// --- end -----------------------------------------------------------------------------------------------------------------------------------------

	/** Everybody can pass from now on; the picture sinks into the ground and has to be {@link #remove removed} after {@link #MELT} ticks. */
	void open() {
		UP.remove(this);
		wall.fall();
		sound(Sound.BLOCK_BEACON_DEACTIVATE, 0.7f);
		sound(Sound.BLOCK_GLASS_BREAK, 0.5f);
	}

	void remove() {
		UP.remove(this);
		wall.close();
	}

	private void sound(Sound sound, float pitch) {
		home.getWorld().playSound(home, sound, SoundCategory.HOSTILE, 3, pitch);
	}
}
