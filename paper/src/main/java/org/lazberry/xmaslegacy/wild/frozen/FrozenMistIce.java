package org.lazberry.xmaslegacy.wild.frozen;

import org.bukkit.HeightMap;
import org.bukkit.Material;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;
import org.bukkit.util.BlockVector;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

/** Ice adrift in the air and shards on the ground, placed once as the frozen mist is made. Packed and blue ice never melt. */
public class FrozenMistIce extends BlockPopulator {
	private static final Set<Material> GROUND = Set.of(Material.GRASS_BLOCK, Material.DIRT, Material.STONE, Material.SNOW_BLOCK);

	@Override
	public void populate(@NotNull WorldInfo world, @NotNull Random random, int chunkX, int chunkZ, @NotNull LimitedRegion region) {
		for (int i = random.nextInt(4); i > 0; i--) shards(world, random, (chunkX << 4) + random.nextInt(16), (chunkZ << 4) + random.nextInt(16), region);
		if (random.nextInt(5) == 0) drift(world, random, (chunkX << 4) + random.nextInt(16), (chunkZ << 4) + random.nextInt(16), region);
	}

	private void drift(WorldInfo world, Random random, int x, int z, LimitedRegion region) {
		int y = region.getHighestBlockYAt(x, z, HeightMap.OCEAN_FLOOR) + 12 + random.nextInt(19);
		int radius = 2 + random.nextInt(4);
		if (y + radius >= world.getMaxHeight() || !inMist(x, y, z, region)) return;
		for (BlockVector v : chunkShape(random, radius)) {
			int bx = x + v.getBlockX(), by = y + v.getBlockY(), bz = z + v.getBlockZ();
			if (region.isInRegion(bx, by, bz) && region.getType(bx, by, bz).isAir())
				region.setType(bx, by, bz, random.nextInt(5) == 0 ? Material.BLUE_ICE : Material.PACKED_ICE);
		}
	}

	/** A squashed ball with a bitten surface, around 0, 0, 0. */
	static Set<BlockVector> chunkShape(Random random, int radius) {
		Set<BlockVector> shape = new HashSet<>();
		double flat = 0.55 + random.nextDouble() * 0.35;
		for (int x = -radius; x <= radius; x++)
			for (int y = -radius; y <= radius; y++)
				for (int z = -radius; z <= radius; z++) {
					double d = Math.sqrt(x * x + y * y / (flat * flat) + z * z) / radius;
					if (d < 0.7 || d < 1 && random.nextInt(3) > 0) shape.add(new BlockVector(x, y, z));
				}
		return shape;
	}

	private void shards(WorldInfo world, Random random, int x, int z, LimitedRegion region) {
		pillar(world, x, z, 1 + random.nextInt(3), Material.PACKED_ICE, region);
		for (int i = 1 + random.nextInt(4); i > 0; i--)
			pillar(world, x + random.nextInt(5) - 2, z + random.nextInt(5) - 2, 1, random.nextInt(3) == 0 ? Material.PACKED_ICE : Material.LIGHT_BLUE_STAINED_GLASS_PANE, region);
	}

	/** On open natural ground only: not on water, trees or other ice. */
	private void pillar(WorldInfo world, int x, int z, int height, Material material, LimitedRegion region) {
		int y = region.getHighestBlockYAt(x, z, HeightMap.WORLD_SURFACE);
		if (!region.isInRegion(x, y, z)) return;
		while (y > world.getMinHeight() && region.getType(x, y, z).isAir()) y--; // the region's height is the first free block, not the highest one
		if (region.getType(x, y, z) == Material.SNOW) y--; // stands in the snow, not on it
		if (!GROUND.contains(region.getType(x, y, z)) || !inMist(x, y, z, region)) return;
		for (int i = 1; i <= height; i++) region.setType(x, y + i, z, material);
	}

	private static boolean inMist(int x, int y, int z, LimitedRegion region) {
		return region.getBiome(x, y, z).getKey().equals(FrozenMist.KEY);
	}
}
