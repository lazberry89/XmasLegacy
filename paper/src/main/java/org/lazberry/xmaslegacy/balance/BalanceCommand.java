package org.lazberry.xmaslegacy.balance;

import lombok.extern.slf4j.Slf4j;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.InvalidConfigurationException;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.DependencyContainer;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Commands;
import org.lazberry.xmaslegacy.deathbox.DeathBoxManager;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.mining.MineConfig;
import org.lazberry.xmaslegacy.role.general.RoleConfig;
import org.lazberry.xmaslegacy.stock.StockConfig;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.Perms;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** /밸런스 리로드: every file with numbers to tune, read again on this server. */
@Slf4j
@Commands(command = "밸런스")
@Components.Exclude(type = ServerType.LOBBY)
public class BalanceCommand implements CommandExecutor, TabCompleter {
	private final BalanceConfig balance;
	private final RoleConfig roles;
	private final DeathBoxManager deathBoxes;

	@Inject
	public BalanceCommand(BalanceConfig balance, RoleConfig roles, DeathBoxManager deathBoxes) {
		this.balance = balance;
		this.roles = roles;
		this.deathBoxes = deathBoxes;
	}

	@Override
	public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		if (!Perms.admin(sender, "balance")) {
			sender.sendMessage(ColorUtils.chat("&c권한이 없습니다."));
			return true;
		}
		if (args.length != 1 || !args[0].equals("리로드")) {
			sender.sendMessage(ColorUtils.chat("&7사용법: &f/밸런스 리로드"));
			return true;
		}
		try {
			List<String> bad = balance.load();
			if (!bad.isEmpty()) sender.sendMessage(ColorUtils.chat("&e0 이상의 숫자가 아니라서 기본값을 쓰는 항목: &f" + String.join(", ", bad)));
		} catch (IOException | InvalidConfigurationException e) {
			log.error("Failed to reload balance.yml", e);
			sender.sendMessage(ColorUtils.chat("&cbalance.yml을 읽지 못해 아무것도 바꾸지 않았습니다. 파일 문법을 확인해주세요."));
			sender.sendMessage(ColorUtils.chat("&7" + String.valueOf(e.getMessage()).replace("\r", "")));
			return true;
		}
		roles.loadSync();
		deathBoxes.reloadSettings();
		// Main only.
		List<CompletableFuture<Void>> rest = new ArrayList<>();
		var mine = DependencyContainer.getBean(MineConfig.class);
		if (mine != null) rest.add(mine.loadAll());
		var stock = DependencyContainer.getBean(StockConfig.class);
		if (stock != null) rest.add(stock.reloadConfig());
		CompletableFuture.allOf(rest.toArray(CompletableFuture[]::new)).whenComplete((v, e) -> {
			if (e != null) log.error("Failed to reload the mine or stock settings", e);
			sender.sendMessage(ColorUtils.chat(e == null ? "&a이 서버의 밸런스 수치를 다시 읽었습니다." : "&c광산 또는 주식 설정을 다시 읽지 못했습니다. 로그를 확인해주세요."));
		});
		return true;
	}

	@Override
	public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		return args.length == 1 && Perms.admin(sender, "balance") ? List.of("리로드") : List.of();
	}
}
