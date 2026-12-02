package org.lazberry.xmaslegacy.prefix.commands;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.prefix.MissionPrefix;
import org.lazberry.xmaslegacy.prefix.PrefixHandler;
import org.lazberry.xmaslegacy.prefix.PrefixManager;
import org.lazberry.xmaslegacy.prefix.ServerPrefix;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.SubCommand;

public class PrefixCommandGrant implements SubCommand {
    private final PrefixManager prefixManager;
    private final ServerPrefix targetPrefix;
    private final Player targetPlayer;

    public PrefixCommandGrant(PrefixManager prefixManager, ServerPrefix targetPrefix, Player targetPlayer) {
        this.prefixManager = prefixManager;
        this.targetPrefix = targetPrefix;
        this.targetPlayer = targetPlayer;
    }

    @Override
    public void execute(@NotNull Player player, @NotNull String @NotNull ... args) {
        if (args.length >= 3) {
			if (targetPrefix instanceof MissionPrefix mission) {
				PrefixHandler.grant(targetPlayer, mission).whenComplete((granted, error) -> {
					if (error != null) {
						InfoUtils.error(player, "내부 에러가 발생했습니다.", error);
						return;
					}
					if (granted) InfoUtils.info(player, "유저 &6{}&f에게 칭호 &6'{}'를 지급하였습니다.", targetPlayer.getName(), targetPrefix.name());
					else InfoUtils.error(player, "칭호를 지급할 수 없습니다.");
				});
			} else {
				boolean result = prefixManager.add(targetPlayer, targetPrefix);
				if (result)
					InfoUtils.info(player, "유저 &6{}&f에게 칭호 &6'{}'를 지급하였습니다.", targetPlayer.getName(), targetPrefix.name());
				else InfoUtils.error(player, "칭호를 지급할 수 없습니다.");
			}
        } else InfoUtils.error(player, "올바르지 않는 명령어입니다.");
    }
}
