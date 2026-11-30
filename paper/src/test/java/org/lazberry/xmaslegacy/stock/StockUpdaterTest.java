package org.lazberry.xmaslegacy.stock;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

class StockUpdaterTest {
	@Test
	void staysCloseToTheBasePrice() {
		List<Stock> stocks = Stream.generate(() -> new Stock("s", 1000)).limit(300).toList();
		for (int i = 0; i < 3000; i++) {
			new StockUpdater().tickPrices(stocks, 0.02);
			for (Stock s : stocks)
				assertTrue(s.getCurrentPrice() > 850 && s.getCurrentPrice() < 1150, "price " + s.getCurrentPrice());
		}
	}

	@Test
	void newsLastsAndFadesSlowly() {
		for (double rate : new double[]{0.5, -0.5}) {
			Stock stock = new Stock("s", 1000);
			stock.applyNews(rate);
			double at = stock.getBasePrice(), last = at;
			for (int i = 0; i < 600; i++) {
				new StockUpdater().tickPrices(List.of(stock), 0.02);
				double base = stock.getBasePrice();
				assertTrue(rate > 0 ? base < last && base > 1000 : base > last && base < 1000);
				last = base;
			}
			assertTrue(Math.abs(last / at - 1) < 0.12, at + " -> " + last); // one trading day
		}
	}
}
