package org.lazberry.xmaslegacy.trade;

import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.bags.BagMailbox;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Commands;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.join.PlayerDataReadyBridge;
import org.lazberry.xmaslegacy.knockout.KnockoutPlayer;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.wild.frozen.FrozenSeal;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** /거래 (이름) asks a player on this server to trade; the same command the other way round accepts. */
@Commands(command = "거래")
@Components.Exclude(type = ServerType.LOBBY)
public class TradeCommand implements CommandExecutor {
	private static final long ASKED_MS = 60_000;

	private record Request(UUID from, UUID to) {}

	private final BagMailbox mailbox;
	private final PlayerDataReadyBridge ready;
	private final Map<Request, Long> requests = new HashMap<>();

	@Inject
	public TradeCommand(BagMailbox mailbox, PlayerDataReadyBridge ready) {
		this.mailbox = mailbox;
		this.ready = ready;
	}

	@Override
	public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		if (!(sender instanceof Player p)) return true;
		if (args.length != 1) {
			InfoUtils.error(p, "사용법: /거래 <닉네임>");
			return true;
		}
		Player with = Bukkit.getPlayerExact(args[0]);
		if (with == null || !p.canSee(with)) {
			InfoUtils.error(p, "같은 서버에 있는 유저의 닉네임을 입력해주세요. (별칭은 안 됩니다)");
			return true;
		}
		if (with.equals(p)) {
			InfoUtils.error(p, "자기 자신과는 거래할 수 없습니다.");
			return true;
		}
		if (!canTrade(p) || !canTrade(with) || FrozenSeal.between(p.getLocation(), with.getLocation())) {
			InfoUtils.error(p, "지금은 거래할 수 없는 상태입니다.");
			return true;
		}
		long now = System.currentTimeMillis();
		requests.values().removeIf(until -> until < now);
		if (requests.remove(new Request(with.getUniqueId(), p.getUniqueId())) != null) {
			TradeGui.open(p, with, mailbox);
			return true;
		}
		if (requests.putIfAbsent(new Request(p.getUniqueId(), with.getUniqueId()), now + ASKED_MS) != null) {
			InfoUtils.error(p, "이미 거래를 요청했습니다. 상대의 수락을 기다려주세요.");
			return true;
		}
		InfoUtils.info(p, "&6{}&f님에게 거래를 요청했습니다. (60초간 유효)", with.getName());
		InfoUtils.info(with, "&6{}&f님이 거래를 요청했습니다. &6/거래 {}&f 로 수락하세요.", p.getName(), p.getName());
		with.sendMessage(ColorUtils.chat("&a&l[거래 수락]").clickEvent(ClickEvent.runCommand("/거래 " + p.getName()))
				.hoverEvent(HoverEvent.showText(ColorUtils.chat("&7클릭하면 거래창이 열립니다."))));
		return true;
	}

	private boolean canTrade(Player p) {
		return !p.isDead() && !KnockoutPlayer.isKnockedOut(p) && ready.isReady(p.getUniqueId())
				&& !(p.getOpenInventory().getTopInventory().getHolder() instanceof TradeGui);
	}
}
