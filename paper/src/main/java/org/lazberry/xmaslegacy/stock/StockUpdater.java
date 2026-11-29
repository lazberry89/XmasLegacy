package org.lazberry.xmaslegacy.stock;

import lombok.NoArgsConstructor;

import java.util.Collection;
import java.util.concurrent.ThreadLocalRandom;

@NoArgsConstructor
public class StockUpdater {
	// Per update and per stock. A 12000-tick day at the default interval is 600 updates.
	private static final double CRASH_CHANCE = 1.0 / 900;
	private static final double SPIKE_CHANCE = 1.0 / 6000;
	/** Share of the gap to the listing price closed per update. Higher makes buying the floor pay more. */
	private static final double PULL = 0.003;

	public void tickPrices(Collection<Stock> stocks, double totalSpread) {
		var random = ThreadLocalRandom.current();
		for (Stock stock : stocks) {
			double event = random.nextDouble();
			// Both happen in a single update, so nobody can trade on one already under way.
			if (event < CRASH_CHANCE) {
				stock.applyFluctuation(-1.0); // clamped to the floor
				continue;
			}
			if (event < CRASH_CHANCE + SPIKE_CHANCE) {
				stock.applyFluctuation(random.nextDouble(1.5, 5.0));
				continue;
			}

			double noise = Math.pow(random.nextDouble(-1.0, 1.0), 3) * totalSpread / 8;
			double pull = PULL * (1 - stock.getCurrentPrice() / stock.getInitPrice());
			stock.applyFluctuation(noise + pull);
		}
	}
}
