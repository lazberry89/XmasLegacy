package org.lazberry.xmaslegacy.stock.news;

import org.lazberry.xmaslegacy.framework.annotation.ConsumableClass;
import org.lazberry.xmaslegacy.stock.Stock;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;

/** News that was announced but has not moved its price yet. Saved from another thread, hence the list type. */
@ConsumableClass
public class StockNewsQueue {
	private final List<StockNews> pending = new CopyOnWriteArrayList<>();

	/** Applied at the next update while open, not at a random moment. Not saved: after a restart they wait like any news. */
	private final Set<StockNews> urgent = ConcurrentHashMap.newKeySet();

	public void add(StockNews news) {
		pending.add(news);
	}

	/** {@code /주식 관리 뉴스}: moves its price at the next update. */
	public void addUrgent(StockNews news) {
		urgent.add(news);
		pending.add(news);
	}

	public List<StockNews> getPending() {
		return List.copyOf(pending);
	}

	/** Moves prices for each waiting news with this chance; 1 for all of them. */
	public boolean apply(double chance, Function<String, Optional<Stock>> stocks) {
		boolean applied = false;
		for (StockNews news : pending) {
			if (!urgent.remove(news) && ThreadLocalRandom.current().nextDouble() >= chance) continue;
			pending.remove(news);
			stocks.apply(news.stock()).ifPresent(stock -> stock.applyNews(news.rate()));
			applied = true;
		}
		return applied;
	}
}
