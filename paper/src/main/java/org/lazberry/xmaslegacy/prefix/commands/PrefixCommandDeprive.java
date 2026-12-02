package org.lazberry.xmaslegacy.prefix.commands;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.prefix.PrefixManager;
import org.lazberry.xmaslegacy.prefix.ServerPrefix;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.SubCommand;

public class PrefixCommandDeprive implements SubCommand {
    private final PrefixManager prefixManager;
    private final ServerPrefix targetPrefix;
    private final Player targetPlayer;

    public PrefixCommandDeprive(PrefixManager prefixManager, ServerPrefix targetPrefix, Player targetPlayer) {
        this.prefixManager = prefixManager;
        this.targetPrefix = targetPrefix;
        this.targetPlayer = targetPlayer;
    }

    @Override
    public void execute(@NotNull Player player, @NotNull String @NotNull ... args) {
        if (args.length >= 3) {
            boolean result = prefixManager.remove(targetPlayer, targetPrefix);
			if (result) InfoUtils.info(player, "유저 &6{}&f에게서 칭호 &6{}&f를 제거했습니다.",
					targetPlayer.getName(), targetPrefix.name());
			else InfoUtils.error(player, "칭호를 제거할 수 없습니다.");
        } else InfoUtils.error(player, "올바르지 않는 명령어입니다.");
    }
}
