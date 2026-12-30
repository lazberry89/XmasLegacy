package org.lazberry.xmaslegacy.wild.frozen;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FrozenWraithsTest {
	@Test
	void lootingAddsToTheShardsChance() {
		assertEquals(0.2, FrozenWraiths.shardChance(0), 1e-9);
		assertEquals(0.35, FrozenWraiths.shardChance(3), 1e-9);
	}
}
