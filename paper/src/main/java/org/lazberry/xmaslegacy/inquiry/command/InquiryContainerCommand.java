package org.lazberry.xmaslegacy.inquiry.command;

import org.lazberry.xmaslegacy.utils.Perms;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Commands;
import org.lazberry.xmaslegacy.inquiry.InquiryAdminDialog;
import org.lazberry.xmaslegacy.inquiry.InquiryManager;
import org.lazberry.xmaslegacy.inquiry.ServerInquiryManager;
import org.lazberry.xmaslegacy.utils.FloodgateUtils;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.utils.InfoUtils;

import java.util.List;

@Commands(command = "문의함")
@Components.Include(type = ServerType.GLOBAL)
public class InquiryContainerCommand implements CommandExecutor, TabCompleter {
	private final InquiryManager inquiryManager;
	private final ServerInquiryManager serverInquiryManager;

	@Inject
	public InquiryContainerCommand(InquiryManager inquiryManager, ServerInquiryManager serverInquiryManager) {
		this.inquiryManager = inquiryManager;
		this.serverInquiryManager = serverInquiryManager;
	}

	@Override
	public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		if (!(sender instanceof Player p)) return true;

		var uuid = p.getUniqueId();
		if (!Perms.admin(p, "inquiry")) {
			p.sendMessage(inquiryManager.getInquiryHistoryText(uuid));
			inquiryManager.clearAllUnreadInquiries(uuid);
			return true;
		} else {
			if (args.length == 0 && !FloodgateUtils.isFloodgate(p)) {
				InquiryAdminDialog.open(p, inquiryManager, serverInquiryManager);
			} else if (args.length == 0) {
				inquiryManager.getInquiries().forEach(inquiry ->
					p.sendMessage(inquiryManager.inquiryStateText(inquiry)));
			} else {
				String name = args[0];
				OfflinePlayer target = Bukkit.getOfflinePlayerIfCached(name);
				if (target != null) {
					p.sendMessage(inquiryManager.getInquiryHistoryText(target.getUniqueId()));
					return true;
				} else InfoUtils.error(p, "유효하지 않은 플레이어입니다.");
			}
		}
		return true;
	}

	@Override
	public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		if (args.length == 1 && Perms.admin(sender, "inquiry")) return null;
		return List.of();
	}
}
