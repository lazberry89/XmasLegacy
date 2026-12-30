package org.lazberry.xmaslegacy.wild.frozen;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.OptionalInt;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntPredicate;

/** Finds places to stand in the frozen mist. */
final class FrozenGround {
	private static final int UP_AND_DOWN = 12;
	static final int CLEAR = 4, HEADROOM = 7; // what the boss needs around and above him

	private FrozenGround() {}

	/** @return natural ground in the mist that way, or null when nothing can stand there */
	static @Nullable Location spot(Location from, double angle, double distance) {
		World world = from.getWorld();
		int x = from.getBlockX() + (int) Math.round(Math.cos(angle) * distance), z = from.getBlockZ() + (int) Math.round(Math.sin(angle) * distance);
		if (!world.isChunkLoaded(x >> 4, z >> 4)) return null;
		OptionalInt y = floor(h -> isGround(world.getBlockAt(x, h, z).getType()), h -> isFree(world.getBlockAt(x, h, z).getType()), from.getBlockY(), UP_AND_DOWN);
		if (y.isEmpty()) return null;
		Location at = new Location(world, x + 0.5, y.getAsInt(), z + 0.5, ThreadLocalRandom.current().nextFloat() * 360, 0);
		return FrozenMist.isAt(at) && at.getBlock().getLightFromBlocks() == 0 ? at : null;
	}

	/** @return the same place on the nearest ground of any kind, or null */
	static @Nullable Location near(Location at, int range) {
		World world = at.getWorld();
		int x = at.getBlockX(), z = at.getBlockZ();
		if (!world.isChunkLoaded(x >> 4, z >> 4)) return null;
		OptionalInt y = floor(h -> world.getBlockAt(x, h, z).isSolid(), h -> world.getBlockAt(x, h, z).isPassable(), at.getBlockY(), range);
		if (y.isEmpty()) return null;
		Location found = at.clone();
		found.setY(top(world.getBlockAt(x, y.getAsInt(), z)));
		return found;
	}

	/** Snow layers and carpets lift what stands on them. */
	private static double top(Block block) {
		var box = block.getBoundingBox();
		return block.getY() + (block.getType() == Material.SNOW ? Math.min(0.9, box.getHeight()) : 0);
	}

	/** Even enough all around, and open to the sky far enough for him to stand up. */
	static boolean fits(Location at) {
		for (int r = 2; r <= CLEAR; r += 2)
			for (int i = 0; i < 8; i++)
				if (near(at.clone().add(Math.cos(i * Math.PI / 4) * r, 0, Math.sin(i * Math.PI / 4) * r), 2) == null) return false;
		for (int x = -1; x <= 1; x++)
			for (int z = -1; z <= 1; z++)
				for (int y = 1; y < HEADROOM; y++) if (!at.clone().add(x, y, z).getBlock().isPassable()) return false;
		return true;
	}

	/** What the land is made of, so nothing appears on roofs and floors players built. */
	private static boolean isGround(Material type) {
		return type == Material.SNOW_BLOCK || type == Material.GRAVEL || Tag.DIRT.isTagged(type) || Tag.BASE_STONE_OVERWORLD.isTagged(type);
	}

	private static boolean isFree(Material type) {
		return type.isAir() || type == Material.SNOW;
	}

	/** @return the height nearest to {@code y} with ground below and three free blocks */
	static OptionalInt floor(IntPredicate ground, IntPredicate free, int y, int range) {
		for (int d = 0; d <= range; d++)
			for (int h : new int[]{y + d, y - d})
				if (ground.test(h - 1) && free.test(h) && free.test(h + 1) && free.test(h + 2)) return OptionalInt.of(h);
		return OptionalInt.empty();
	}
}
