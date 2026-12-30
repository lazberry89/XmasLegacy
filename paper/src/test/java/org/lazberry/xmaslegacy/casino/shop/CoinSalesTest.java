package org.lazberry.xmaslegacy.casino.shop;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class CoinSalesTest {
	@Test
	void theFeeIsTakenFromThePurchasePrice() {
		assertEquals(12_805, CoinSales.worth(1));
		assertEquals(1_267_695, CoinSales.worth(99));
	}

	@Test
	void closingAddsWhatWaitsToWhatIsStillUnpaid() {
		var yml = new YamlConfiguration();
		yml.set("waiting.a", 100L);
		yml.set("waiting.b", 5L);
		yml.set("due.a", 20L);
		CoinSales.settle(yml);
		assertEquals(120, yml.getLong("due.a"));
		assertEquals(5, yml.getLong("due.b"));
		assertFalse(CoinSales.settle(yml)); // nothing is counted twice
		assertEquals(120, yml.getLong("due.a"));
	}
}
