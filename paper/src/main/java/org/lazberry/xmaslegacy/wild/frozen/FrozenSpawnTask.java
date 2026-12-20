package org.lazberry.xmaslegacy.wild.frozen;

import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Task;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.plugin.Tasks;

import java.util.OptionalInt;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntPredicate;

/**
 * The only thing that lives in the frozen mist: Frozen, by day and by night. The biome's own spawn list is empty,
 * and a biome cannot change how dark the game thinks it is, so this looks for places itself.
 */
@Task
@Components.Include(type = ServerType.WILD)
public class FrozenSpawnTask implements Tasks {
	private static final int EVERY = 100;
	private static final int MOST = 3, COUNTED_WITHIN = 64;
	private static final int NEAREST = 30, FARTHEST = 50, UP_AND_DOWN = 12;

	private final FrozenMob frozen;
	private @Nullable BukkitTask task;

	@Inject
	public FrozenSpawnTask(FrozenMob frozen) {
		this.frozen = frozen;
	}

	@Override
	public void startTask(@NotNull XmasLegacy plugin) {
		if (task == null) task = Bukkit.getScheduler().runTaskTimer(plugin, () -> Bukkit.getOnlinePlayers().forEach(this::spawnNear), EVERY, EVERY);
	}

	@Override
	public void stopTask() {
		if (task == null) return;
		task.cancel();
		task = null;
	}

	private void spawnNear(Player player) {
		Location from = player.getLocation();
		World world = from.getWorld();
		if (player.isDead() || player.getGameMode() != GameMode.SURVIVAL && player.getGameMode() != GameMode.ADVENTURE) return;
		if (world.getDifficulty() == Difficulty.PEACEFUL || !FrozenMist.isAt(from)) return;
		if (world.getNearbyEntitiesByType(Zombie.class, from, COUNTED_WITHIN, frozen::isFrozen).size() >= MOST) return;
		var random = ThreadLocalRandom.current();
		Location spot = spot(from, random.nextDouble(2 * Math.PI), random.nextDouble(NEAREST, FARTHEST));
		if (spot != null) frozen.spawn(spot, false);
	}

	/** @return the ground that way, or null when a Frozen cannot stand there */
	static @Nullable Location spot(Location from, double angle, double distance) {
		World world = from.getWorld();
		int x = from.getBlockX() + (int) Math.round(Math.cos(angle) * distance), z = from.getBlockZ() + (int) Math.round(Math.sin(angle) * distance);
		if (!world.isChunkLoaded(x >> 4, z >> 4)) return null;
		OptionalInt y = floor(h -> isGround(world.getBlockAt(x, h, z).getType()), h -> isFree(world.getBlockAt(x, h, z).getType()), from.getBlockY(), UP_AND_DOWN);
		if (y.isEmpty()) return null;
		Location at = new Location(world, x + 0.5, y.getAsInt(), z + 0.5, ThreadLocalRandom.current().nextFloat() * 360, 0);
		return FrozenMist.isAt(at) && at.getBlock().getLightFromBlocks() == 0 ? at : null;
	}

	/** What the land is made of, so it does not appear on roofs and floors players built. */
	private static boolean isGround(Material type) {
		return type == Material.SNOW_BLOCK || type == Material.GRAVEL || Tag.DIRT.isTagged(type) || Tag.BASE_STONE_OVERWORLD.isTagged(type);
	}

	private static boolean isFree(Material type) {
		return type.isAir() || type == Material.SNOW;
	}

	/** @return the height nearest to {@code y} where a Frozen, three blocks tall, can stand */
	static OptionalInt floor(IntPredicate ground, IntPredicate free, int y, int range) {
		for (int d = 0; d <= range; d++)
			for (int h : new int[]{y + d, y - d})
				if (ground.test(h - 1) && free.test(h) && free.test(h + 1) && free.test(h + 2)) return OptionalInt.of(h);
		return OptionalInt.empty();
	}
}
