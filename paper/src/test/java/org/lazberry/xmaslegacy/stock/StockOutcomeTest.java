package org.lazberry.xmaslegacy.stock;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StockOutcomeTest {
	@Test
	void saleIsNamedByHowFarThePriceMoved() {
		assertEquals("DOUBLE", StockManager.outcome(100, 200));
		assertEquals("PROFIT", StockManager.outcome(100, 199));
		assertEquals("LOSS", StockManager.outcome(100, 51));
		assertEquals("HALF", StockManager.outcome(100, 50));
	}
}
