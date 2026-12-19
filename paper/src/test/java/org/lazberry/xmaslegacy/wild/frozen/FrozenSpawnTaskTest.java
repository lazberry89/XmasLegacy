package org.lazberry.xmaslegacy.wild.frozen;

import org.junit.jupiter.api.Test;

import java.util.OptionalInt;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FrozenSpawnTaskTest {
	/** Solid at the given heights, air elsewhere. */
	private static OptionalInt floor(int y, Integer... solid) {
		Set<Integer> blocks = Set.of(solid);
		return FrozenSpawnTask.floor(blocks::contains, h -> !blocks.contains(h), y, 12);
	}

	@Test
	void standsOnTheGroundBelow() {
		assertEquals(OptionalInt.of(64), floor(64, 63));
	}

	@Test
	void needsThreeFreeBlocks() {
		assertEquals(OptionalInt.of(67), floor(64, 63, 66));
		assertEquals(OptionalInt.empty(), FrozenSpawnTask.floor(h -> h == 63, h -> h == 64 || h == 65, 64, 12));
	}

	@Test
	void looksTwelveBlocksUpAndDown() {
		assertEquals(OptionalInt.of(52), floor(64, 51));
		assertEquals(OptionalInt.empty(), floor(64, 50));
	}

	@Test
	void takesTheNearest() {
		assertEquals(OptionalInt.of(66), floor(64, 65, 50));
	}
}
