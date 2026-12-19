package org.lazberry.xmaslegacy.wild.frozen;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Biome;
import org.bukkit.util.noise.SimplexOctaveGenerator;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Where the frozen mist lies. The biome itself is a data pack inside XmasEnchants. Changing these numbers leaves seams in land already made. */
public final class FrozenMist {
	public static final NamespacedKey KEY = new NamespacedKey("xmaslegacy", "frozen_mist");

	private static final double SCALE = 1 / 2400.0;
	/** The noise is above this on about 45% of the map, which leaves the mist 40% of the dry land: the kept biomes take the rest. */
	private static final double THRESHOLD = 0.05;
	private static final int NONE_WITHIN = 1000, FULL_FROM = 3000;
	/** Seas, shores, mountains and the deep dark stay vanilla. Rivers and other caves do not: ordinary monsters would come out of them. */
	private static final Set<String> KEPT = Set.of(
			"ocean", "deep_ocean", "cold_ocean", "deep_cold_ocean", "frozen_ocean", "deep_frozen_ocean",
			"lukewarm_ocean", "deep_lukewarm_ocean", "warm_ocean",
			"beach", "snowy_beach", "stony_shore", "mushroom_fields",
			"deep_dark",
			"jagged_peaks", "frozen_peaks", "stony_peaks", "snowy_slopes", "grove", "cherry_grove", "meadow",
			"windswept_hills", "windswept_gravelly_hills", "windswept_forest", "windswept_savanna");

	/** Chunks are made on several threads; a generator is only read once it is in here. */
	private static final Map<Long, SimplexOctaveGenerator> NOISE = new ConcurrentHashMap<>();

	private FrozenMist() {}

	public static @Nullable Biome biome() {
		return RegistryAccess.registryAccess().getRegistry(RegistryKey.BIOME).get(KEY);
	}

	public static boolean isAt(@NotNull Location at) {
		return at.getBlock().getBiome().getKey().equals(KEY);
	}

	static boolean covers(long seed, int x, int z) {
		double distance = Math.hypot(x, z);
		if (distance <= NONE_WITHIN) return false;
		double near = Math.max(0, (FULL_FROM - distance) / (FULL_FROM - NONE_WITHIN)); // 1 at the inner edge, 0 from the outer one
		return noise(seed, x, z) > THRESHOLD + near * (1 - THRESHOLD);
	}

	static double noise(long seed, int x, int z) {
		return NOISE.computeIfAbsent(seed, s -> {
			var made = new SimplexOctaveGenerator(s, 3);
			made.setScale(SCALE);
			return made;
		}).noise(x, z, 2, 0.35, true);
	}

	static boolean replaceable(@NotNull String vanillaKey) {
		return !KEPT.contains(vanillaKey);
	}
}
