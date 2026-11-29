package org.lazberry.xmaslegacy.stock;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StockUpdaterTest {
	@Test
	void mostlyCalmWithSomeCrashesAndRareSpikes() {
		int crashes = 0, spikes = 0, calm = 0, updates = 1_500_000;
		var updater = new StockUpdater();
		// Placed back at the listing price each time, so every jump is measured from the same point.
		List<Stock> stocks = Stream.generate(() -> new Stock("s", 1000)).limit(500).toList();
		for (int i = 0; i < updates / 500; i++) {
			stocks.forEach(s -> s.setCurrentPrice(1000));
			updater.tickPrices(stocks, 0.45);
			for (Stock s : stocks) {
				if (s.getCurrentPrice() == s.getMinPrice()) crashes++;
				else if (s.getCurrentPrice() >= 2500) spikes++;
				else if (Math.abs(s.getChangeRate()) < 6) calm++;
			}
		}
		assertEquals(updates, crashes + spikes + calm);
		assertTrue(crashes > 1400 && crashes < 1950, "crashes " + crashes); // 1667 expected
		assertTrue(spikes > 170 && spikes < 330, "spikes " + spikes); // 250 expected
	}

	@Test
	void slowlyReturnsToTheListingPrice() {
		List<Stock> stocks = Stream.generate(() -> new Stock("s", 1000)).limit(2000).toList();
		for (double start : new double[]{300, 3000}) {
			stocks.forEach(s -> s.setCurrentPrice(start));
			for (int i = 0; i < 200; i++) new StockUpdater().tickPrices(stocks, 0.45);
			double median = stocks.stream().mapToDouble(Stock::getCurrentPrice).sorted().skip(1000).findFirst().orElseThrow();
			assertTrue(start < 1000 ? median > 330 && median < 700 : median < 2500 && median > 1100, start + " -> " + median);
		}
	}
}
