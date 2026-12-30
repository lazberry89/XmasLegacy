package org.lazberry.xmaslegacy.wild.frozen;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Task;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.plugin.Tasks;

import java.util.concurrent.ThreadLocalRandom;

/** A snowstorm over the whole frozen mist now and then: many more of the ash flecks that always drift there, driven by a hard wind. */
@Task
@Components.Include(type = {ServerType.MAIN, ServerType.WILD})
public class FrozenStormTask implements Tasks {
	private static final int EVERY = 2;
	private static final int SOONEST = 20 * 60 * 10, LATEST = 20 * 60 * 20;
	private static final int LASTS = 20 * 60, SWELL = 20 * 5;
	private static final int FLECKS = 100; // per run and player, at full strength
	private static final int HOWL_EVERY = 160;
	private static final int ASH = 0xBAB1C2; // the colour of white ash, which itself ignores any speed it is given; a trail is the same fleck

	private @Nullable BukkitTask task;
	private int wait = nextWait(), left;
	private Vector wind = new Vector();

	@Override
	public void startTask(@NotNull XmasLegacy plugin) {
		if (task == null) task = Bukkit.getScheduler().runTaskTimer(plugin, this::run, EVERY, EVERY);
	}

	@Override
	public void stopTask() {
		if (task == null) return;
		task.cancel();
		task = null;
	}

	private static int nextWait() {
		return ThreadLocalRandom.current().nextInt(SOONEST, LATEST);
	}

	private void run() {
		if (left == 0) {
			if ((wait -= EVERY) <= 0) begin();
			return;
		}
		for (Player player : Bukkit.getOnlinePlayers())
			if (FrozenMist.isAt(player.getLocation())) blow(player);
		left -= EVERY;
		if (left == 0) Bukkit.getOnlinePlayers().forEach(p -> p.stopSound(Sound.ITEM_ELYTRA_FLYING, SoundCategory.WEATHER));
	}

	/** Starts one now, or starts the one that is blowing over. */
	void begin() {
		double angle = ThreadLocalRandom.current().nextDouble(2 * Math.PI);
		wind = new Vector(Math.cos(angle), -0.1, Math.sin(angle));
		left = LASTS;
		wait = nextWait();
	}

	/** Whether it blows on this player: a roof or a cave keeps it out. */
	public boolean hits(@NotNull Player player) {
		return left > 0 && FrozenMist.isAt(player.getLocation()) && underSky(player);
	}

	private static boolean underSky(Player player) {
		Location eye = player.getEyeLocation();
		return eye.getWorld().getHighestBlockYAt(eye, HeightMap.MOTION_BLOCKING) < eye.getY();
	}

	private void blow(Player player) {
		boolean outside = underSky(player);
		if (left % HOWL_EVERY == 0) player.playSound(player, Sound.ITEM_ELYTRA_FLYING, SoundCategory.WEATHER, outside ? 0.7f : 0.2f, 0.6f);
		if (outside) flecks(player, wind, strength(left));
	}

	/** What one run shows one player. */
	static void flecks(Player player, Vector wind, double strength) {
		var random = ThreadLocalRandom.current();
		Location eye = player.getEyeLocation();
		double light = 0.25 + 0.05 * eye.getBlock().getLightLevel(); // a trail shines by itself, ash does not
		Color colour = Color.fromRGB((int) ((ASH >> 16) * light), (int) ((ASH >> 8 & 0xFF) * light), (int) ((ASH & 0xFF) * light));
		for (int i = 0; i < FLECKS * strength; i++) {
			Vector half = wind.clone().add(new Vector(random.nextDouble(-0.25, 0.25), random.nextDouble(-0.2, 0.2), random.nextDouble(-0.25, 0.25)))
					.multiply(random.nextDouble(7, 13));
			Location middle = eye.clone().add(random.nextDouble(-12, 12), random.nextDouble(-3, 7), random.nextDouble(-12, 12));
			player.spawnParticle(Particle.TRAIL, middle.clone().subtract(half), 1, 0, 0, 0, 0,
					new Particle.Trail(middle.add(half), colour, random.nextInt(14, 22)), true);
		}
	}

	/** It swells in the first seconds and dies down in the last. */
	static double strength(int left) {
		return Math.min(1, Math.min(left, LASTS - left + EVERY) / (double) SWELL);
	}
}
