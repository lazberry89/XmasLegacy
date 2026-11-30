package org.lazberry.xmaslegacy.stock;

import lombok.NoArgsConstructor;

import java.util.Collection;
import java.util.concurrent.ThreadLocalRandom;

@NoArgsConstructor
public class StockUpdater {
	/** Share of the gap to the base price closed per update: keeps the price close to it. */
	private static final double PULL = 0.05;
	/** The same from the base to the listing price. Higher makes buying after bad news pay more. */
	private static final double RETURN = 0.0003;

	/** @param fluctuation most a price moves at random in one update, e.g. 0.02 for 2% */
	public void tickPrices(Collection<Stock> stocks, double fluctuation) {
		for (Stock stock : stocks) {
			double base = stock.getBasePrice();
			base *= 1 + RETURN * (1 - base / stock.getInitPrice());
			stock.setBasePrice(base);

			double noise = Math.pow(ThreadLocalRandom.current().nextDouble(-1.0, 1.0), 3) * fluctuation;
			stock.applyFluctuation(noise + PULL * (base / stock.getCurrentPrice() - 1));
		}
	}
}
