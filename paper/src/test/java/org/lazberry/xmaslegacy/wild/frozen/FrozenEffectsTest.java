package org.lazberry.xmaslegacy.wild.frozen;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FrozenEffectsTest {
	@Test
	void breathesFasterTheColder() {
		assertEquals(5, FrozenBreathTask.secondsBetween(100));
		assertEquals(2, FrozenBreathTask.secondsBetween(40));
		assertEquals(1, FrozenBreathTask.secondsBetween(0));
	}

	@Test
	void stormSwellsAndDiesDown() {
		assertEquals(0.02, FrozenStormTask.strength(1200), 1e-9);
		assertEquals(1, FrozenStormTask.strength(600));
		assertEquals(0.5, FrozenStormTask.strength(50));
	}
}
