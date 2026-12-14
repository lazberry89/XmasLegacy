package org.lazberry.xmaslegacy.shop.goods;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GoodsStockTest {
	private static Goods goods(int stock) {
		Goods g = new Goods("id", null, 100); // the item is only touched when the name is applied to it
		g.setStock(stock);
		return g;
	}

	@Test
	void newGoodsAreUnlimited() {
		Goods g = new Goods("id", null, 100);
		assertTrue(g.isUnlimited());
		assertTrue(g.canSell(10_000));
		g.consume(5);
		assertEquals(Goods.UNLIMITED, g.getStock());
	}

	@Test
	void zeroStopsSale() {
		Goods g = goods(0);
		assertFalse(g.isOnSale());
		assertFalse(g.canSell(1));
	}

	@Test
	void countedStockRunsOut() {
		Goods g = goods(3);
		assertTrue(g.canSell(3));
		assertFalse(g.canSell(4));
		g.consume(2);
		assertEquals(1, g.getStock());
		g.consume(1);
		assertFalse(g.isOnSale());
	}
}
