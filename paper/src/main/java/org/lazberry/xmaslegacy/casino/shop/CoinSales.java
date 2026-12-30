package org.lazberry.xmaslegacy.casino.shop;

import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.balance.Balance;
import org.lazberry.xmaslegacy.casino.Casino;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.user.UserManager;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

/**
 * Money for sold casino coins. A sale waits until the stock market closes; then it is due, and paid once the seller
 * is on this server. Kept in casino_sales.yml: the coins are already gone.
 */
@Slf4j
@Components.Include(type = ServerType.MAIN)
public class CoinSales implements Initiator {
	private static final String WAITING = "waiting.", DUE = "due.";

	private final File file;
	private final UserManager um;
	private YamlConfiguration yml = new YamlConfiguration();

	@Inject
	public CoinSales(XmasLegacy plugin, UserManager um) {
		this.file = new File(plugin.getDataFolder(), "casino_sales.yml");
		this.um = um;
	}

	@Override
	public void init() {
		yml = YamlConfiguration.loadConfiguration(file);
	}

	/** What the seller gets for this many coins, after the fee. */
	public static long worth(int coins) {
		double fee = Math.min(1, Balance.CASINO_COIN_SELL_FEE.getAsDouble());
		return Math.round((double) coins * Balance.CASINO_COIN.getAsInt() * (1 - fee));
	}

	/** @return false if it could not be written down; take no coins then. */
	public boolean add(UUID seller, long money) {
		long before = yml.getLong(WAITING + seller);
		yml.set(WAITING + seller, before + money);
		if (save()) return true;
		yml.set(WAITING + seller, before == 0 ? null : before);
		return false;
	}

	/** The market closed: everything sold until now is due. */
	public void settle() {
		if (settle(yml)) save();
	}

	static boolean settle(YamlConfiguration yml) {
		var waiting = yml.getConfigurationSection("waiting");
		if (waiting == null) return false;
		for (String seller : waiting.getKeys(false))
			yml.set(DUE + seller, yml.getLong(DUE + seller) + waiting.getLong(seller));
		yml.set("waiting", null);
		return true;
	}

	/** Sellers who are away are paid when they come back. */
	public void payOut() {
		var due = yml.getConfigurationSection("due");
		if (due == null) return;
		boolean paid = false;
		for (String seller : due.getKeys(false)) {
			var player = Bukkit.getPlayer(UUID.fromString(seller));
			long money = due.getLong(seller);
			if (player == null || !um.deposit(player.getUniqueId(), money)) continue;
			due.set(seller, null);
			paid = true;
			Casino.sendIconAlert(player, "코인 판매 대금 &a" + String.format("%,d", money) + "원&f이 입금되었습니다.");
		}
		if (paid) save();
	}

	private boolean save() {
		try {
			yml.save(file);
			return true;
		} catch (IOException e) {
			log.error("Casino: failed to save {}.", file, e);
			return false;
		}
	}
}
