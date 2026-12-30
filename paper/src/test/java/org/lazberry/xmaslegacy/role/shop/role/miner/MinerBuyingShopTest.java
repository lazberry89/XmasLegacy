package org.lazberry.xmaslegacy.role.shop.role.miner;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MinerBuyingShopTest {
	@Test
	void costsWhatTheFileSays() {
		assertEquals(195, MinerBuyingShop.price(130, 195));
		assertEquals(300_000, MinerBuyingShop.price(85_000, 300_000));
	}

	@Test
	void neverCheaperThanAMasterMinerSells() {
		assertEquals(5525, MinerBuyingShop.price(4250, 0)); // +30%
	}

	@Test
	void rawMetalIsNotForSale() {
		assertTrue(MinerBuyingShop.sells(Material.IRON_INGOT));
		assertFalse(MinerBuyingShop.sells(Material.RAW_IRON));
		assertFalse(MinerBuyingShop.sells(Material.RAW_GOLD));
	}
}
