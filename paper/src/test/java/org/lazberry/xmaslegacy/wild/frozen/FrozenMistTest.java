package org.lazberry.xmaslegacy.wild.frozen;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FrozenMistTest {
	@Test
	void nothingNearSpawn() {
		for (long seed = 1; seed <= 20; seed++)
			for (int x = -1000; x <= 1000; x += 50)
				for (int z = -1000; z <= 1000; z += 50)
					if (Math.hypot(x, z) <= 1000) assertFalse(FrozenMist.covers(seed, x, z));
	}

	@Test
	void coversAboutFortyFivePercent() {
		long in = 0, all = 0;
		for (long seed = 1; seed <= 20; seed++)
			for (int x = -60_000; x <= 60_000; x += 500)
				for (int z = -60_000; z <= 60_000; z += 500) {
					if (Math.hypot(x, z) < 3000) continue;
					all++;
					if (FrozenMist.covers(seed, x, z)) in++;
				}
		double share = (double) in / all;
		assertTrue(share > 0.40 && share < 0.50, "share " + share);
	}

	/** How far one walks through a patch along a straight line. */
	@Test
	void patchesAreWide() {
		long in = 0, entered = 0;
		for (long seed = 1; seed <= 20; seed++)
			for (int z = 5000; z <= 60_000; z += 5000)
				for (int x = -60_000; x < 60_000; x += 50)
					if (FrozenMist.covers(seed, x, z)) {
						in += 50;
						if (!FrozenMist.covers(seed, x - 50, z)) entered++;
					}
		double width = (double) in / entered;
		assertTrue(width > 1000 && width < 3000, "width " + width);
	}

	@Test
	void sameSeedSameResult() {
		List<Boolean> once = sample(), again = sample();
		assertEquals(once, again);
	}

	private static List<Boolean> sample() {
		return IntStream.range(0, 20_000).parallel().mapToObj(i -> FrozenMist.covers(987654321L + i % 3, i * 37 - 300_000, i * 91 % 70_000)).toList();
	}

	@Test
	void keepsSeasMountainsAndTheDeepDark() {
		for (String kept : List.of("ocean", "deep_frozen_ocean", "snowy_beach", "stony_shore", "mushroom_fields",
				"deep_dark", "jagged_peaks", "frozen_peaks", "stony_peaks", "snowy_slopes", "grove", "windswept_hills")) assertFalse(FrozenMist.replaceable(kept), kept);
		for (String replaced : List.of("plains", "forest", "desert", "snowy_plains", "taiga", "river", "frozen_river", "lush_caves", "dripstone_caves")) assertTrue(FrozenMist.replaceable(replaced), replaced);
	}
}
