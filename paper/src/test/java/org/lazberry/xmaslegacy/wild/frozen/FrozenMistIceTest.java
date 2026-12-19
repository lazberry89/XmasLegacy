package org.lazberry.xmaslegacy.wild.frozen;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FrozenMistIceTest {
	@Test
	void shapeStaysInsideRadius() {
		for (int seed = 1; seed <= 200; seed++)
			for (int radius = 2; radius <= 5; radius++) {
				var shape = FrozenMistIce.chunkShape(new Random(seed), radius);
				assertFalse(shape.isEmpty());
				for (var v : shape) assertTrue(Math.max(Math.abs(v.getBlockX()), Math.max(Math.abs(v.getBlockY()), Math.abs(v.getBlockZ()))) <= radius);
			}
	}
}
