package org.lazberry.xmaslegacy.wild.frozen;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Task;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.plugin.Tasks;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** A Frozen that is not there: one player sees it standing at the edge of the mist, and it blows away when they come near. */
@Task
@Components.Include(type = ServerType.WILD)
public class FrozenIllusionTask implements Tasks {
	private static final int EVERY = 5;
	private static final int ONE_IN = 1200; // each player in the mist sees one about every 5 minutes
	private static final int NEAREST = 24, FARTHEST = 34, GONE_WITHIN = 13;
	private static final double ASIDE = Math.toRadians(35);
	private static final int LASTS = 240;
	private static final int TRIES = 8;

	private record Illusion(Location at, Runnable close, int until) {}

	private final Map<UUID, Illusion> seen = new HashMap<>();
	private @Nullable BukkitTask task;

	@Override
	public void startTask(@NotNull XmasLegacy plugin) {
		if (task == null) task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
			seen.entrySet().removeIf(e -> fade(Bukkit.getPlayer(e.getKey()), e.getValue()));
			for (Player player : Bukkit.getOnlinePlayers())
				if (ThreadLocalRandom.current().nextInt(ONE_IN) == 0 && FrozenMist.isAt(player.getLocation())) appear(player);
		}, EVERY, EVERY);
	}

	@Override
	public void stopTask() {
		if (task == null) return;
		task.cancel();
		task = null;
		seen.values().forEach(i -> i.close.run());
		seen.clear();
	}

	/** @return false when there is no place for it in front of the player, or one is there already */
	boolean appear(Player player) {
		if (seen.containsKey(player.getUniqueId()) || !FrozenMob.modelled()) return false;
		var random = ThreadLocalRandom.current();
		Location from = player.getLocation();
		for (int i = 0; i < TRIES; i++) {
			double angle = Math.toRadians(from.getYaw() + 90) + random.nextDouble(-ASIDE, ASIDE); // yaw 0 looks along +z
			Location at = FrozenSpawnTask.spot(from, angle, random.nextDouble(NEAREST, FARTHEST));
			if (at == null) continue;
			at.setDirection(from.toVector().subtract(at.toVector()).setY(0));
			seen.put(player.getUniqueId(), new Illusion(at, FrozenModel.show(player, at), Bukkit.getCurrentTick() + LASTS));
			return true;
		}
		return false;
	}

	/** @return true once it is gone */
	private static boolean fade(@Nullable Player player, Illusion illusion) {
		Location at = illusion.at;
		boolean here = player != null && player.getWorld() == at.getWorld();
		if (here && Bukkit.getCurrentTick() < illusion.until && player.getLocation().distanceSquared(at) > GONE_WITHIN * GONE_WITHIN) return false;
		illusion.close.run();
		if (here) {
			Location middle = at.clone().add(0, 1.4, 0);
			player.spawnParticle(Particle.WHITE_SMOKE, middle, 50, 0.35, 0.8, 0.35, 0.02);
			player.spawnParticle(Particle.SNOWFLAKE, middle, 40, 0.35, 0.8, 0.35, 0.05);
			player.playSound(at, Sound.ENTITY_PLAYER_BREATH, SoundCategory.AMBIENT, 2, 0.5f);
		}
		return true;
	}
}
