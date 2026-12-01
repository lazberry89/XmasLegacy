package org.lazberry.xmaslegacy.stock.news;

import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Task;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.ConfigValue;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.plugin.Tasks;
import org.lazberry.xmaslegacy.stock.Stock;
import org.lazberry.xmaslegacy.stock.StockConfig;
import org.lazberry.xmaslegacy.stock.StockManager;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * Now and then, open or closed, lets an AI pick a stock and announces its news. The price only moves later,
 * see {@link org.lazberry.xmaslegacy.stock.StockMarketTask}.
 */
@Task
@Slf4j
@Components.Include(type = ServerType.MAIN)
public class StockNewsTask implements Tasks {
	private static final String CLAUDE = "https://api.anthropic.com/v1/messages";
	private static final String CLAUDE_MODEL = "claude-opus-5-5";
	private static final int RECENT = 6;
	/** Nothing is applied while the market stays closed, so a world without day and night would pile up news. */
	private static final int MAX_PENDING = 10;

	private final StockManager sm;
	private final StockConfig sc;
	private final String apiKey;
	private final String url;
	private final String model;
	private final Deque<String> recent = new ArrayDeque<>();

	private @Nullable BukkitTask task;
	private @Nullable HttpClient client;
	private int minutesLeft;

	@Inject
	public StockNewsTask(StockManager sm, StockConfig sc, @ConfigValue(path = "ai.api_key") String apiKey,
			@ConfigValue(path = "ai.url") String url, @ConfigValue(path = "ai.model") String model) {
		this.sm = sm;
		this.sc = sc;
		this.apiKey = apiKey == null ? "" : apiKey.strip();
		this.url = url == null || url.isBlank() ? CLAUDE : url.strip();
		this.model = model == null || model.isBlank() ? CLAUDE_MODEL : model.strip();
	}

	@Override
	public void startTask(@NotNull XmasLegacy plugin) {
		if (apiKey.isEmpty()) {
			log.info("Stock news is off: ai.api_key in config.yml is empty.");
			return;
		}
		client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
		minutesLeft = sc.nextNewsMinutes();
		task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
			if (--minutesLeft > 0) return;
			minutesLeft = sc.nextNewsMinutes();
			write(plugin);
		}, 20L * 60, 20L * 60);
	}

	@Override
	public void stopTask() {
		if (task != null) task.cancel();
		if (client != null) client.shutdownNow();
		task = null;
		client = null;
	}

	private void write(XmasLegacy plugin) {
		List<Stock> stocks = List.copyOf(sm.getStocks());
		// Every request costs money, so none is made for an empty server.
		if (stocks.isEmpty() || Bukkit.getOnlinePlayers().isEmpty()
				|| sm.getNews().getPending().size() >= MAX_PENDING || client == null) return;

		HttpRequest request;
		try {
			var builder = HttpRequest.newBuilder(URI.create(url))
					.header("content-type", "application/json")
					.timeout(Duration.ofSeconds(120))
					.POST(HttpRequest.BodyPublishers.ofString(StockNewsWriter.request(url, model, stocks, List.copyOf(recent))));
			if (StockNewsWriter.isClaude(url)) builder.header("x-api-key", apiKey).header("anthropic-version", "2026-10-21");
			else builder.header("Authorization", "Bearer " + apiKey);
			request = builder.build();
		} catch (IllegalArgumentException e) {
			log.error("Stock news: ai.url or ai.api_key in config.yml is malformed."); // not logged itself: it names the key
			return;
		}

		client.sendAsync(request, HttpResponse.BodyHandlers.ofString()).thenAccept(response -> {
			if (response.statusCode() != 200)
				throw new IllegalStateException("HTTP " + response.statusCode() + ": " + response.body());

			StockNews news = StockNewsWriter.parse(response.body());
			if (sm.getStock(news.stock()).isEmpty()) throw new IllegalStateException("unknown stock: " + news.stock());

			// Announced first: the price must never move before its news is out.
			StockNewsChannel.announce(news.headline());
			Bukkit.getScheduler().runTask(plugin, () -> {
				sm.getNews().add(news);
				sc.saveStocks();
				recent.addLast(news.stock() + (news.rate() > 0 ? " up: " : " down: ") + news.headline());
				if (recent.size() > RECENT) recent.removeFirst();
			});
		}).exceptionally(e -> {
			if (plugin.isEnabled()) log.error("Failed to write stock news.", e);
			return null;
		});
	}
}
