package org.lazberry.xmaslegacy.casino.games.SlotMachine;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SlotAnimationControllerTest {
	@Test
	void theColumnHasNoGapWhileItMoves() {
		for (int step = 0; step <= 3000; step++) {
			double at = step / 100.0;
			double[] offsets = new double[4];
			for (int i = 0; i < 4; i++) {
				double offset = SlotAnimationController.symbolIndex(i, at) - at;
				assertTrue(offset > -2 && offset <= 2, i + " at " + at + " is at " + offset);
				offsets[i] = Math.clamp(offset, -1, 1);
			}
			Arrays.sort(offsets);
			assertEquals(1, offsets[3], 1e-9);
			assertTrue(offsets[0] < -0.98, "bottom at " + at);
			for (int i = 1; i < 4; i++) assertTrue(offsets[i] - offsets[i - 1] <= 1 + 1e-9, "gap at " + at);
		}
	}
}
