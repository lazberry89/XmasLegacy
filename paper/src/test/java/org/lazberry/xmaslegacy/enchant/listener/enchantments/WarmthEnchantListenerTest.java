package org.lazberry.xmaslegacy.enchant.listener.enchantments;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WarmthEnchantListenerTest {
	@Test
	void levelsAddUpLikeProtection() {
		// 3 levels cut a loss of 1 to 0.7: it still drops when the roll is under 0.7
		assertEquals(1, WarmthEnchantListener.reducedLoss(1, 3, 0.69));
		assertEquals(0, WarmthEnchantListener.reducedLoss(1, 3, 0.71));
	}

	@Test
	void capsAtEightyPercent() {
		// a full set at level 2 (8 levels) and anything above both keep 20%
		assertEquals(2, WarmthEnchantListener.reducedLoss(10, 8, 0.99));
		assertEquals(2, WarmthEnchantListener.reducedLoss(10, 12, 0.99));
	}

	@Test
	void averagesToTheReducedLoss() {
		int sum = 0;
		for (int i = 0; i < 1000; i++) sum += WarmthEnchantListener.reducedLoss(1, 5, (i + 0.5) / 1000);
		assertEquals(500, sum); // 50% off: half the drops are skipped
	}
}
