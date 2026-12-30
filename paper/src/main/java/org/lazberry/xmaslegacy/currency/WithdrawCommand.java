package org.lazberry.xmaslegacy.currency;

import lombok.extern.slf4j.Slf4j;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.EconomyManager;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Commands;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.join.PlayerDataReadyBridge;
import org.lazberry.xmaslegacy.utils.InfoUtils;

/** /출금 (금액): turns money of the account into one cash note, to trade or keep. A right click pays it back in. */
@Slf4j
@Commands(command = "출금")
@Components.Exclude(type = ServerType.LOBBY)
public class WithdrawCommand implements CommandExecutor {
	private static final int LEAST = 100;

	private final XmasLegacy plugin;
	private final EconomyManager economy;
	private final PlayerDataReadyBridge ready;

	@Inject
	public WithdrawCommand(XmasLegacy plugin, EconomyManager economy, PlayerDataReadyBridge ready) {
		this.plugin = plugin;
		this.economy = economy;
		this.ready = ready;
	}

	@Override
	public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		if (!(sender instanceof Player p)) return true;
		int amount = args.length == 1 ? parse(args[0]) : 0;
		if (amount < LEAST) {
			InfoUtils.error(p, "사용법: /출금 <금액> ({}원부터, 한 번에 {}원까지)", LEAST, String.format("%,d", Integer.MAX_VALUE));
			return true;
		}
		// Before the inventory is synced, and while dead, what is given is lost.
		if (p.isDead() || !ready.isReady(p.getUniqueId())) {
			InfoUtils.error(p, "지금은 출금할 수 없습니다. 잠시 후 다시 시도해주세요.");
			return true;
		}
		if (p.getInventory().firstEmpty() < 0) {
			InfoUtils.error(p, "인벤토리에 빈 칸이 없습니다.");
			return true;
		}
		if (!economy.withdraw(p.getUniqueId(), amount)) {
			InfoUtils.error(p, "잔액이 부족합니다. (보유: {}원)", String.format("%,d", economy.checkBalance(p.getUniqueId())));
			return true;
		}
		p.getInventory().addItem(CurrencyManager.currency(plugin, amount));
		log.info("[Withdraw] {} took {} out", p.getName(), amount);
		InfoUtils.info(p, "&6{}원&f을 현금으로 출금했습니다. 우클릭하면 다시 입금됩니다.", String.format("%,d", amount));
		return true;
	}

	/** @return 0 if it is no amount we can pay out */
	static int parse(@NotNull String text) {
		try {
			return Math.max(0, Integer.parseInt(text.replace(",", "")));
		} catch (NumberFormatException e) {
			return 0;
		}
	}
}
