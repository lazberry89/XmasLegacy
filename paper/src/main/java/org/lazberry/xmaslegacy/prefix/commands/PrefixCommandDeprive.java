package org.lazberry.xmaslegacy.prefix.commands;

import org.bukkit.Bukkit;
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
            if (targetPlayer == null) {
                InfoUtils.error(player, "현재 해당 유저를 찾을 수 없습니다.");
                return;
            }
            boolean result = prefixManager.remove(targetPlayer, targetPrefix);
        }
    }
}
