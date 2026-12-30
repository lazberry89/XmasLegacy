package org.lazberry.xmaslegacy.stock;

import org.lazberry.xmaslegacy.advancement.Advancements;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.intellij.lang.annotations.Flow;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.stock.news.StockNewsQueue;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.quest.Quests;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.InventoryHelper;
import org.lazberry.xmaslegacy.utils.KeyUtils;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.ServerType;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Data
@Slf4j
@Components.Include(type = ServerType.MAIN)
public class StockManager {
	/** One inventory's worth of certificates (36 x 64). */
	public static final int MAX_BUY = 2304;

	private final Map<String, Stock> stocks = new ConcurrentHashMap<>();
	private final StockUpdater updater = new StockUpdater();
	private final StockNewsQueue news = new StockNewsQueue();
	private final UserManager um;
	private final XmasLegacy plugin;

	private @Nullable StockItemBuilder builder = null;
	private double feeRate = 0.03;
	private Component icon = ColorUtils.chat("&#FF4545[&#F86E31주&#F1971D식&#EAC009]");
	private Material certificateItem;
	private World world = Bukkit.getWorld("port");
	private double fluctuation = 0.05;
	private boolean open = false;

	@Inject
	public StockManager(UserManager um, XmasLegacy plugin) {
        this.um = um;
        this.plugin = plugin;
    }

	public StockItemBuilder getBuilder() {
		if (builder == null) return new StockItemBuilder(plugin, certificateItem);
		return builder;
	}

	public void setWorld(String name) {
		var world = Bukkit.getWorld(name);
		this.world = world == null ? Bukkit.getWorld("port") : world;
	}

	public boolean exists(String name) {
	    return getStock(name).isPresent();
	}

	public boolean isStockCertificate(@Nullable ItemStack item) {
		if (item == null) return false;
		if (builder == null) builder = new StockItemBuilder(plugin, certificateItem);
		return builder.isStockItem(item);
	}

	public Optional<Stock> parseStockFromCertificate(@NotNull ItemStack item) {
		if (!isStockCertificate(item)) return Optional.empty();

		if (builder == null) builder = new StockItemBuilder(plugin, certificateItem);
		var value = KeyUtils.get(item, builder.getKeyStockId(), PersistentDataType.STRING);
		if (value == null || value.trim().isEmpty()) return Optional.empty();

		return getStock(value);
	}

	public Component icon() {
		return icon;
	}

	public Optional<Stock> getStock(@NotNull String name) {
		Stock exact = stocks.get(name);
		if (exact != null) return Optional.of(exact);
		// Commands lower-case what is typed, registration does not.
		return stocks.values().stream().filter(s -> s.getName().equalsIgnoreCase(name)).findFirst();
	}

	public Collection<Stock> getStocks() {
		return Collections.unmodifiableCollection(stocks.values());
	}

	@Contract("_, _, _, _ -> new")
	public Stock createStock(@NotNull String name, double initPrice, double maxPrice, double minPrice) {
		return registerStock(new Stock(name, initPrice, maxPrice, minPrice));
	}

	@Contract("_, _ -> new")
	public Stock createStock(@NotNull String name, double initPrice) {
		return registerStock(new Stock(name, initPrice));
	}

	public Stock registerStock(Stock stock) {
		stocks.put(stock.getName(), stock);
		return stock;
	}

	public <C extends Collection<Stock>> void registerAll(C values) {
		values.forEach(this::registerStock);
	}

	public double getChangeRate(Stock stock) {
		return stock.getChangeRate();
	}

	public @NotNull String getFormatStringMessage(@NotNull Stock stock) {
		return stock.getFormatStringMessage();
	}

	public @NotNull Component getFormatComponentMessage(@NotNull Stock stock) {
		return stock.getFormatComponentMessage();
	}

	@Contract(mutates = "this")
	@Flow(source = "this.stocks", targetIsContainer = true)
	public boolean removeStock(Stock stock) {
		return stocks.remove(stock.getName(), stock);
	}

	@Contract(mutates = "this")
	@Flow(source = "this.stocks", targetIsContainer = true)
	public @Nullable Stock removeStock(String name) {
	    Stock stock = getStock(name).orElse(null);
	    return stock == null ? null : stocks.remove(stock.getName());
	}

	public Response buyStock(@NotNull Player buyer, @NotNull Stock stock, int amount) {
		if (!isOpen()) return Response.TIMEOUT;
		var user = um.getUser(buyer.getUniqueId());
		if (user == null || amount <= 0 || amount > MAX_BUY) return Response.NOT_APPROPRIATE;

		double currentPrice = stock.getCurrentPrice();
		double totalCost = (currentPrice * amount) * (1 + feeRate);
		long finalCost = (long) Math.ceil(totalCost); // an int stops at 2.1 billion: anything beyond was nearly free

		if (user.getDollars() < finalCost) return Response.NOT_ENOUGH;
		user.addDollars(-finalCost);

		if (builder == null) builder = new StockItemBuilder(plugin, certificateItem);
		ItemStack cert = builder.createStockCertificate(stock, amount, currentPrice);
		InventoryHelper.giveItemOrDrop(buyer, cert);
		Advancements.grant(buyer, "buy_stock");
		return Response.SUCCESS;
	}

	public Response sellStock(Player owner, ItemStack certItem) {
		if (!isOpen()) return Response.TIMEOUT;
		if (builder == null) builder = new StockItemBuilder(plugin, certificateItem);

		var user = um.getUser(owner.getUniqueId());
		if (user == null || !builder.isStockItem(certItem)) return Response.NOT_APPROPRIATE;

		String stockId = KeyUtils.get(certItem, builder.getKeyStockId(), PersistentDataType.STRING);

		Stock stock = stocks.get(stockId);
		if (stock == null) return Response.NOT_EXIST;

		int amount = certItem.getAmount();
		double currentPrice = stock.getCurrentPrice();

		double totalRevenue = (currentPrice * amount) * (1 - feeRate);
		long finalRevenue = (long) Math.floor(totalRevenue);

		user.addDollars(finalRevenue);
		Advancements.grant(owner, "earn_money");
		Double bought = KeyUtils.get(certItem, builder.getKeyBuyPrice(), PersistentDataType.DOUBLE);
		if (bought != null && bought != currentPrice) Quests.progress(owner, "stock", outcome(bought, currentPrice), 1);
		certItem.setAmount(0);

		return Response.SUCCESS;
	}

	static String outcome(double bought, double sold) {
		if (sold >= bought * 2) return "DOUBLE";
		if (sold <= bought / 2) return "HALF";
		return sold > bought ? "PROFIT" : "LOSS";
	}

	public void updateAllPrices() {
		updater.tickPrices(stocks.values(), fluctuation);
	}

	/** @see StockNewsQueue#apply */
	public boolean applyNews(double chance) {
		return news.apply(chance, this::getStock);
	}
}
