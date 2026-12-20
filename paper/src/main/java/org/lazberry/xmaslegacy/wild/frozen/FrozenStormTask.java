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

/** A snowstorm over the whole frozen mist now and then. A biome cannot thicken its fog for a while, so the white wall is particles. */
@Task
@Components.Include(type = ServerType.WILD)
public class FrozenStormTask implements Tasks {
	private static final int EVERY = 2;
	private static final int SOONEST = 20 * 60 * 10, LATEST = 20 * 60 * 20;
	private static final int LASTS = 20 * 60, SWELL = 20 * 5;
	private static final int PUFFS = 8, FLAKES = 14; // per run and player, at full strength
	private static final int HOWL_EVERY = 160;
	private static final Particle.DustOptions PUFF = new Particle.DustOptions(Color.fromRGB(0xC6CED2), 4); // the fog's colour, lighter because dust darkens it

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
		wind = new Vector(Math.cos(angle), -0.12, Math.sin(angle));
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
		if (!outside) return;
		var random = ThreadLocalRandom.current();
		Location eye = player.getEyeLocation();
		double strength = strength(left);
		for (int i = 0; i < PUFFS * strength; i++) {
			double angle = random.nextDouble(2 * Math.PI), distance = random.nextDouble(9, 16);
			player.spawnParticle(Particle.DUST, eye.clone().add(Math.cos(angle) * distance, random.nextDouble(-1, 7), Math.sin(angle) * distance),
					6, 1.5, 1.2, 1.5, 0, PUFF, true);
		}
		for (int i = 0; i < FLAKES * strength; i++) // count 0: the offset is the direction it flies in
			player.spawnParticle(Particle.SNOWFLAKE, eye.clone().add(random.nextDouble(-9, 9), random.nextDouble(-1, 6), random.nextDouble(-9, 9)).subtract(wind.clone().multiply(5)),
					0, wind.getX(), wind.getY(), wind.getZ(), 0.7, null, true);
	}

	/** It swells in the first seconds and dies down in the last. */
	static double strength(int left) {
		return Math.min(1, Math.min(left, LASTS - left + EVERY) / (double) SWELL);
	}
}
