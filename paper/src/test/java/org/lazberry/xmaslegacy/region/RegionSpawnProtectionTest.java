package org.lazberry.xmaslegacy.region;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegionSpawnProtectionTest {
	// Wild spawn: block (-388, 288)
	private static boolean nearWildSpawn(int x, int z) {
		return RegionManager.isNearSpawn(x >> 4, z >> 4, -388 >> 4, 288 >> 4);
	}

	@Test
	void hallAndYardCannotBeClaimed() {
		assertTrue(nearWildSpawn(-388, 288));
		for (int x : new int[]{-420, -356}) for (int z : new int[]{242, 334}) assertTrue(nearWildSpawn(x, z));
	}

	@Test
	void landBeyondIsFree() {
		assertFalse(nearWildSpawn(-336, 288));
		assertFalse(nearWildSpawn(-449, 288));
		assertFalse(nearWildSpawn(-388, 239));
		assertFalse(nearWildSpawn(-388, 352));
	}
}
