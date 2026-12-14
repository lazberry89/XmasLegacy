package org.lazberry.xmaslegacy.eula;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Commands;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.UserHandler;

/** /약관 opens the terms window again, also for players who already agreed. */
@Commands(command = "약관")
@Components.Exclude(type = ServerType.LOBBY)
public class EulaCommand implements CommandExecutor {
	private final UserManager um;

	@Inject
	public EulaCommand(@NotNull UserManager um) {
		this.um = um;
	}

	@Override
	public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		if (!(sender instanceof Player p)) return true;
		var user = um.getUser(p.getUniqueId());
		if (user == null) UserHandler.sendReloadNotice(p);
		else EulaDialog.open(p, user);
		return true;
	}
}
