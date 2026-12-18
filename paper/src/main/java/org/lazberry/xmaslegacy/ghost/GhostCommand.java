package org.lazberry.xmaslegacy.ghost;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Commands;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.Perms;

@Commands(command = "vanish")
public class GhostCommand implements CommandExecutor {
    private final @NotNull GhostModeManager gmm;

	@Inject
    public GhostCommand(@NotNull GhostModeManager gmm) {
		this.gmm = gmm;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        if (!(commandSender instanceof Player p)) return true;
        if (!Perms.admin(p, "vanish")) {
            InfoUtils.error(p, "관리자용 명령어에요!");
            return true;
        }
        gmm.toggle(p);
        return true;
    }
}
