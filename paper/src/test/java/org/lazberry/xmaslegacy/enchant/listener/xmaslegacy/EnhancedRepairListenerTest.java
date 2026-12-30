package org.lazberry.xmaslegacy.enchant.listener.xmaslegacy;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;
import org.lazberry.xmaslegacy.balance.Balance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnhancedRepairListenerTest {
	@Test
	void repairsSixtyPercentOfAnAnvil() {
		assertEquals(1000 - 234, EnhancedRepairListener.damageAfter(1000, 1561, Balance.CLICK_REPAIR)); // diamond: the anvil gives 390
		assertEquals(0, EnhancedRepairListener.damageAfter(100, 1561, Balance.CLICK_REPAIR));
		assertEquals(4, EnhancedRepairListener.damageAfter(5, 5, Balance.CLICK_REPAIR));
	}

	@Test
	void diamondRepairsNetheriteForThirtyPercentOfAnAnvil() {
		assertTrue(EnhancedRepairListener.isNetheriteByDiamond(Material.NETHERITE_SWORD, Material.DIAMOND));
		assertFalse(EnhancedRepairListener.isNetheriteByDiamond(Material.NETHERITE_SWORD, Material.NETHERITE_INGOT));
		assertFalse(EnhancedRepairListener.isNetheriteByDiamond(Material.DIAMOND_SWORD, Material.DIAMOND));
		assertEquals(1000 - 152, EnhancedRepairListener.damageAfter(1000, 2031, Balance.CLICK_REPAIR_NETHERITE_DIAMOND)); // the anvil gives 507
	}
}
