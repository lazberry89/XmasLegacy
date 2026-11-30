package org.lazberry.xmaslegacy.stock;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.stock.news.StockNews;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ParseEnum;
import org.lazberry.xmaslegacy.utils.ConfigBuilder;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;

import javax.annotation.Nullable;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Components.Include(type = ServerType.MAIN)
public class StockConfig implements Initiator {
	private final StockManager sm;
	private final File dataFolder;
	private volatile @Getter YamlConfiguration config;
	private File file;

	@Inject
	public StockConfig(XmasLegacy plugin, StockManager sm) {
		this.dataFolder = plugin.getDataFolder();
		this.sm = sm;
	}

	@Override
	public void init() {
		file = new File(dataFolder, "stock_settings.yml");

		if (!dataFolder.exists() && !dataFolder.mkdirs()) {
			log.error("Failed to create directories for stock settings.");
			return;
		}

		this.config = ConfigBuilder.of(file)
				.setDefault("settings.icon", "&#FF4545[&#F86E31주&#F1971D식&#EAC009]")
				.setDefault("settings.certificate-item", "FLOW_BANNER_PATTERN")
				.setDefault("settings.target-world", "port")
				.setDefault("settings.fluctuation", 0.02)
				.setDefault("settings.fee-rate", 0.03)
				.setDefault("settings.scheduler-interval", 20)
				.setDefault("settings.start-time.min", 0)
				.setDefault("settings.start-time.max", 12_000)
				.setDefault("news.api-key", "")
				.setDefault("news.model", "claude-opus-5-5")
				.setDefault("news.interval-minutes.min", 30)
				.setDefault("news.interval-minutes.max", 60)
				.save(file)
				.build();

		applySettingsToManager();
		loadStocks().join();
		for (Map<?, ?> n : config.getMapList("pending-news")) {
			if (n.get("stock") instanceof String stock && n.get("rate") instanceof Number rate)
				sm.getNews().add(new StockNews(stock, rate.doubleValue(), String.valueOf(n.get("headline"))));
		}
		log.info("Successfully loaded all stock settings.");
	}

	@Override
	public void close() {
	    if (config == null || file == null) return;
	    synchronized (this) {
	        writeStocks();
	    }
	}

	/** Cleared first, so a removed stock does not come back. */
	private void writeStocks() {
	    // Settings edited in the file (API key...) must survive the next save.
	    YamlConfiguration onDisk = new YamlConfiguration();
	    try {
	        onDisk.load(file);
	        config = onDisk;
	    } catch (IOException | InvalidConfigurationException e) {
	        log.warn("Could not reread {} before saving.", file, e);
	    }
	    config.set("stocks", null);
	    sm.getStocks().forEach(this::setInfo);
	    config.set("pending-news", sm.getNews().getPending().stream()
	            .map(n -> Map.of("stock", n.stock(), "rate", n.rate(), "headline", n.headline())).toList());
	    saveConfig();
	}

	public CompletableFuture<Void> reloadConfig() {
		return CompletableFuture.runAsync(() -> {
			synchronized (this) {
				if (file != null) {
					config = YamlConfiguration.loadConfiguration(file);
					applySettingsToManager();
				}
			}
		});
	}

	private void applySettingsToManager() {
		sm.setFeeRate(getFeeRate());
		sm.setIcon(ColorUtils.chat(getIcon()));
		sm.setCertificateItem(getCertificateMaterial());
		sm.setFluctuation(getFluctuation());
		sm.setWorld(getTargetWorldName());
	}

	public CompletableFuture<Void> saveSettings() {
		if (config == null || file == null) return CompletableFuture.completedFuture(null);

		return CompletableFuture.runAsync(() -> {
			synchronized (this) {
				saveConfig();
				applySettingsToManager();
			}
		});
	}

	public CompletableFuture<Collection<Stock>> loadStocks() {
		ConfigurationSection stocksSection = config.getConfigurationSection("stocks");
		if (stocksSection == null) return CompletableFuture.completedFuture(null);

		return CompletableFuture.supplyAsync(() -> {
			synchronized (this) {
				List<Stock> stocks = new ArrayList<>();
				for (String stockName : stocksSection.getKeys(false)) {
					String path = "stocks." + stockName + ".";
					double maxPrice = config.getDouble(path + "max-price", 91_000);
					double minPrice = config.getDouble(path + "min-price", 49_000);
					double initPrice = config.getDouble(path + "init-price", 70_000);
					double currentPrice = config.getDouble(path + "current-price", 70_000);
					double previousPrice = config.getDouble(path + "previous-price", 70_000);

					Stock stock = new Stock(stockName, initPrice, maxPrice, minPrice);
					stock.setCurrentPrice(currentPrice);
					stock.setPreviousPrice(previousPrice);
					stock.setBasePrice(config.getDouble(path + "base-price", currentPrice));
					stocks.add(stock);
					log.info("Loaded stock: {} (Current: {})", stockName, currentPrice);
				}
				sm.registerAll(stocks);
				return stocks;
			}
		});
	}

	public CompletableFuture<Void> saveStocks() {
		if (config == null || file == null) return CompletableFuture.completedFuture(null);
		return CompletableFuture.runAsync(() -> {
			synchronized (this) {
				        writeStocks();
				    }
				});
	}

	public CompletableFuture<Stock> saveStock(@Nullable Stock stock) {
		if (config == null || file == null || stock == null) return CompletableFuture.completedFuture(null);
		return CompletableFuture.supplyAsync(() -> {
			synchronized (this) {
				setInfo(stock);
				saveConfig();
				return stock;
			}
		});
	}

	public void setInfo(@NotNull Stock stock) {
		String path = "stocks." + stock.getName() + ".";
		ConfigBuilder.of(config)
				.set(path + "max-price", stock.getMaxPrice())
				.set(path + "min-price", stock.getMinPrice())
				.set(path + "init-price", stock.getInitPrice())
				.set(path + "current-price", stock.getCurrentPrice())
				.set(path + "base-price", stock.getBasePrice())
				.set(path + "previous-price", stock.getPreviousPrice());
	}

	private void saveConfig() {
		try {
			config.save(file);
		} catch (IOException e) {
			log.error("Could not save stock config to {}", file, e);
		}
	}

	public String formatMinecraftTime(long ticks) {
		long hours = (ticks / 1000 + 6) % 24;
		long minutes = (ticks % 1000) * 60 / 1000;
		return String.format("%02d:%02d", hours, minutes);
	}

	public String getOperatingHoursFormatted() {
		String start = formatMinecraftTime(getMinimumStartTime());
		String end = formatMinecraftTime(getMaximumStartTime());
		return start + " ~ " + end;
	}

	public String getTargetWorldName() {
		return config.getString("settings.target-world", "world");
	}

	public double getFeeRate() {
		return config.getDouble("settings.fee-rate", 0.03);
	}

	public double getFluctuation() {
		return config.getDouble("settings.fluctuation", 0.02);
	}

	public @NotNull String getNewsApiKey() {
		return config.getString("news.api-key", "");
	}

	public @NotNull String getNewsModel() {
		return config.getString("news.model", "claude-opus-5-5");
	}

	/** Random wait until the next news. */
	public int nextNewsMinutes() {
		int min = Math.max(1, config.getInt("news.interval-minutes.min", 30));
		int max = Math.max(min, config.getInt("news.interval-minutes.max", 60));
		return ThreadLocalRandom.current().nextInt(min, max + 1);
	}

	public @NotNull Material getCertificateMaterial() {
		return ParseEnum.of(Material.class).parseOrDefault(config.getString("settings.certificate-item", "FLOW_BANNER_PATTERN"), Material.FLOW_BANNER_PATTERN);
	}

	public String getIcon() {
		return config.getString("settings.icon", "&#FF4545[&#F86E31주&#F1971D식&#EAC009]");
	}

	public long getSchedulerInterval() {
		return config.getLong("settings.scheduler-interval", 20L);
	}

	public int getMinimumStartTime() {
		return config.getInt("settings.start-time.min", 0);
	}

	public int getMaximumStartTime() {
		return config.getInt("settings.start-time.max", 12_000);
	}
}
