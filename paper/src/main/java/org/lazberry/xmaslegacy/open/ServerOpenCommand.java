package org.lazberry.xmaslegacy.open;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.JedisService;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Commands;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.api.ServerApiManager;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.utils.ColorUtils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/** OP or console: /서버오픈 상태 | 열기 | 닫기. Opening normally happens by itself when the web reveals the address. */
@Commands(command = "서버오픈")
@Components.Include(type = ServerType.MAIN)
public class ServerOpenCommand implements CommandExecutor, TabCompleter {
	private static final List<String> SUBS = List.of("상태", "열기", "닫기");

	private final XmasLegacy plugin;
	private final ServerStateManager state;
	private final ServerApiManager api;

	@Inject
	public ServerOpenCommand(XmasLegacy plugin, ServerStateManager state, ServerApiManager api) {
		this.plugin = plugin;
		this.state = state;
		this.api = api;
	}

	@Override
	public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		if (!sender.isOp()) {
			sender.sendMessage(ColorUtils.chat("&cOP만 쓸 수 있습니다."));
			return true;
		}
		switch (args.length == 0 ? "상태" : args[0]) {
			case "상태" -> status(sender);
			case "열기" -> Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> sender.sendMessage(ColorUtils.chat(
					state.open("관리자 " + sender.getName()) ? "&a서버를 열었습니다. 화이트리스트가 풀리고 대기열이 움직입니다." : "&e이미 열려 있습니다.")));
			case "닫기" -> Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
				state.close("관리자 " + sender.getName());
				sender.sendMessage(ColorUtils.chat("&e서버를 닫았습니다. 화이트리스트가 켜지고 대기열이 멈춥니다. 웹 확인을 다시 시작합니다."));
			});
			default -> sender.sendMessage(ColorUtils.chat("&c/서버오픈 <상태|열기|닫기>"));
		}
		return true;
	}

	private void status(CommandSender sender) {
		Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
			String openedAt = JedisService.getFromJedis(ServerState.OPEN);
			long pending = JedisService.scard(ServerState.RESET_PENDING);
			String state = openedAt == null ? "&c닫힘" : "&a열림 &7(" + new SimpleDateFormat("MM-dd HH:mm:ss").format(new Date(Long.parseLong(openedAt))) + ")";
			sender.sendMessage(ColorUtils.chat("&f서버 상태: " + state + " &7| 화이트리스트: " + (Bukkit.hasWhitelist() ? "켜짐" : "꺼짐")));
			if (pending > 0) sender.sendMessage(ColorUtils.chat("&c초기화를 기다리는 서버가 " + pending + "개 있습니다. 해당 서버를 켜야 접속이 열립니다."));
			api.isServerOpened().thenAccept(web -> sender.sendMessage(ColorUtils.chat("&f웹 주소 공개: " + (web ? "&a예" : "&c아니오"))));
		});
	}

	@Override
	public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		if (args.length != 1 || !sender.isOp()) return List.of();
		return SUBS.stream().filter(s -> s.startsWith(args[0])).toList();
	}
}
