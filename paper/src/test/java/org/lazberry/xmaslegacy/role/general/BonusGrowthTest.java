package org.lazberry.xmaslegacy.role.general;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BonusGrowthTest {
	@Test
	void neverGrowsPastRipe() {
		var farmer = new RoleManager.Farmer();
		farmer.setBonusGrowthChance(1);
		farmer.setInstantMaxGrowthChance(0);
		for (int i = 0; i < 100; i++) {
			assertEquals(1, farmer.rollBonusGrowth(1));
			int steps = farmer.rollBonusGrowth(7);
			assertTrue(steps == 1 || steps == 2);
		}
		farmer.setInstantMaxGrowthChance(1);
		assertEquals(7, farmer.rollBonusGrowth(7));
		farmer.setBonusGrowthChance(0);
		assertEquals(0, farmer.rollBonusGrowth(7));
	}
}
