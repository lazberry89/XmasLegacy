package org.lazberry.xmaslegacy.grant;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Commands;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.Perms;

/** /특수지급: an admin puts items in a window, picks players from the whole network and gives them all the same. */
@Commands(command = "특수지급")
@Components.Exclude(type = ServerType.LOBBY)
public class GrantCommand implements CommandExecutor {
	@Override
	public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		if (!(sender instanceof Player p)) return true;
		if (Perms.admin(p, "grant")) p.openInventory(new GrantItemsGui(p).getInventory());
		else p.sendMessage(ColorUtils.chat("&c권한이 없습니다."));
		return true;
	}
}
