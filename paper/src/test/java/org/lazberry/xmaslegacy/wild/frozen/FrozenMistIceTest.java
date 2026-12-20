package org.lazberry.xmaslegacy.wild.frozen;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FrozenMistIceTest {
	@Test
	void coneEndsInOnePointAndStaysInsideItsRadius() {
		for (int radius = 1; radius <= 5; radius++)
			for (int height = radius * 2; height <= radius * 3 + 3; height++) {
				assertEquals(height, FrozenMistIce.coneHeight(0, 0, radius, height));
				for (int d = 1; d <= radius; d++) {
					int here = FrozenMistIce.coneHeight(d, 0, radius, height);
					assertTrue(here >= 0 && here < FrozenMistIce.coneHeight(d - 1, 0, radius, height));
					assertEquals(here, FrozenMistIce.coneHeight(0, -d, radius, height));
				}
				assertTrue(FrozenMistIce.coneHeight(radius + 1, 0, radius, height) < -1);
			}
	}
}
