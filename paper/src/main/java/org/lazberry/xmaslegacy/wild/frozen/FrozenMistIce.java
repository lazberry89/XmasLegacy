package org.lazberry.xmaslegacy.wild.frozen;

import org.bukkit.HeightMap;
import org.bukkit.Material;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;
import org.jetbrains.annotations.NotNull;

import java.util.Random;
import java.util.Set;

/** Ice splinters adrift in the air and icicles rising from the ground, placed once as the frozen mist is made. Packed and blue ice never melt. */
public class FrozenMistIce extends BlockPopulator {
	private static final Set<Material> GROUND = Set.of(Material.GRASS_BLOCK, Material.DIRT, Material.COARSE_DIRT, Material.STONE, Material.GRAVEL);
	/** On a slope an icicle reaches down this far; over a steeper drop that part is left out. */
	private static final int SLOPE = 4;

	/** Loads the shard's classes now. The world keeps this object when the plugin is reloaded, and loading them after that crashed the server. */
	public FrozenMistIce() {
		new IceShard(new Random(), 1, 6, 0, 1);
	}

	@Override
	public void populate(@NotNull WorldInfo world, @NotNull Random random, int chunkX, int chunkZ, @NotNull LimitedRegion region) {
		int x = chunkX << 4, z = chunkZ << 4;
		if (random.nextInt(3) == 0) icicles(world, random, x + random.nextInt(16), z + random.nextInt(16), region);
		if (random.nextInt(8) == 0) crystal(world, random, x + random.nextInt(16), z + random.nextInt(16), region);
	}

	/** One long cracked splinter with a few small ones broken off around it. */
	private void crystal(WorldInfo world, Random random, int x, int z, LimitedRegion region) {
		var shard = new IceShard(random, 2.2 + random.nextDouble(1.6), 30 + random.nextInt(15), random.nextDouble(0.35), 1 + random.nextInt(2));
		int y = surface(world, x, z, region) + shard.reach() + 6 + random.nextInt(13);
		if (y + shard.reach() >= world.getMaxHeight() || !inMist(x, y, z, region)) return;
		place(random, shard, x, y, z, region);
		for (int i = 2 + random.nextInt(4); i > 0; i--) {
			double angle = random.nextDouble() * 2 * Math.PI, away = 6 + random.nextInt(4);
			place(random, new IceShard(random, 1 + random.nextDouble(0.8), 6 + random.nextInt(8), random.nextDouble(0.6), 0),
					x + (int) Math.round(Math.cos(angle) * away), y + random.nextInt(-12, 9), z + (int) Math.round(Math.sin(angle) * away), region);
		}
	}

	private static void place(Random random, IceShard shard, int x, int y, int z, LimitedRegion region) {
		int reach = shard.reach(), side = Math.min(reach, 16); // a chunk may write no further than 16 blocks beyond itself
		for (int dx = -side; dx <= side; dx++)
			for (int dz = -side; dz <= side; dz++)
				for (int dy = -reach; dy <= reach; dy++)
					if (shard.has(dx, dy, dz)) ice(random, x + dx, y + dy, z + dz, region);
	}

	/** One tall icicle with smaller ones at its foot. */
	private void icicles(WorldInfo world, Random random, int x, int z, LimitedRegion region) {
		int radius = 1 + random.nextInt(3);
		icicle(world, random, x, z, radius, radius * 3 + 1 + random.nextInt(3), region);
		for (int i = 2 + random.nextInt(4); i > 0; i--) {
			double angle = random.nextDouble() * 2 * Math.PI, away = radius + 1 + random.nextInt(3);
			icicle(world, random, x + (int) Math.round(Math.cos(angle) * away), z + (int) Math.round(Math.sin(angle) * away), 1, 2 + random.nextInt(3), region);
		}
	}

	/** On open natural ground only: not on water, trees or other ice. */
	private void icicle(WorldInfo world, Random random, int x, int z, int radius, int height, LimitedRegion region) {
		int foot = surface(world, x, z, region);
		if (!GROUND.contains(region.getType(x, foot, z)) || !inMist(x, foot, z, region)) return;
		for (int dx = -radius; dx <= radius; dx++)
			for (int dz = -radius; dz <= radius; dz++) {
				int top = foot + 1 + coneHeight(dx, dz, radius, height - 1);
				if (top <= foot) continue;
				int ground = surface(world, x + dx, z + dz, region);
				if (foot - ground > SLOPE || !GROUND.contains(region.getType(x + dx, ground, z + dz))) continue;
				for (int y = ground + 1; y <= top; y++) ice(random, x + dx, y, z + dz, region);
			}
	}

	/** @return how far a cone with its point over 0, 0 rises above its base layer at this column, or a negative number below -1 outside it */
	static int coneHeight(int dx, int dz, int radius, int height) {
		double out = Math.hypot(dx, dz) / (radius + 0.5);
		return out >= 1 ? -2 : (int) Math.round(height * (1 - out));
	}

	private static void ice(Random random, int x, int y, int z, LimitedRegion region) {
		if (region.isInRegion(x, y, z) && region.getType(x, y, z).isAir())
			region.setType(x, y, z, random.nextInt(5) == 0 ? Material.BLUE_ICE : Material.PACKED_ICE);
	}

	/** The region's own height is the first free block, not the highest one. */
	private static int surface(WorldInfo world, int x, int z, LimitedRegion region) {
		int y = region.getHighestBlockYAt(x, z, HeightMap.WORLD_SURFACE);
		while (y > world.getMinHeight() && region.getType(x, y, z).isAir()) y--;
		return y;
	}

	private static boolean inMist(int x, int y, int z, LimitedRegion region) {
		return region.getBiome(x, y, z).getKey().equals(FrozenMist.KEY);
	}
}
