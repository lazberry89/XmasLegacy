package org.lazberry.xmaslegacy.enchant.listener.enchantments;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VitalityEnchantListenerTest {
	@Test
	void fullSetAtMaxLevelIsSixtyHealth() {
		assertEquals(60, 20 + 4 * VitalityEnchantListener.bonus(3));
	}

	@Test
	void levelsOutsideTheRangeAreClamped() {
		assertEquals(0, VitalityEnchantListener.bonus(0));
		assertEquals(10, VitalityEnchantListener.bonus(5)); // e.g. an admin-given level above 3
	}
}
