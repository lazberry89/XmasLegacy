package org.lazberry.xmaslegacy.enchant.listener.enchantments;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MagicProtectionEnchantListenerTest {
	@Test
	void eightPercentPerLevelLikeFireProtection() {
		assertEquals(0.92, MagicProtectionEnchantListener.multiplier(0, 1), 1e-9);
		assertEquals(0.68, MagicProtectionEnchantListener.multiplier(0, 4), 1e-9);
	}

	@Test
	void sharesTheEightyPercentCapWithProtection() {
		// 16 magic levels alone = 32 points, capped at 20
		assertEquals(0.20, MagicProtectionEnchantListener.multiplier(0, 16), 1e-9);
		// with 8 Protection points vanilla keeps 0.68; ours brings the final total to exactly 0.20
		assertEquals(0.20, MagicProtectionEnchantListener.multiplier(8, 8) * (1 - 8 * 0.04), 1e-9);
	}
}
