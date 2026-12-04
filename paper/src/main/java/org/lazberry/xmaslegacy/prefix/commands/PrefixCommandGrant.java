package org.lazberry.xmaslegacy.prefix.commands;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.prefix.MissionPrefix;
import org.lazberry.xmaslegacy.prefix.PrefixHandler;
import org.lazberry.xmaslegacy.prefix.PrefixManager;
import org.lazberry.xmaslegacy.prefix.ServerPrefix;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.SubCommand;

/** /prefix grant &lt;player&gt; &lt;prefix&gt; */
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
		if (prefixManager.has(targetPlayer, targetPrefix)) {
			InfoUtils.error(player, "&6{}&f은(는) 이미 칭호 &6{}&f를 가지고 있습니다.", targetPlayer.getName(), targetPrefix.name());
			return;
		}
		// One-owner mission prefixes go through the owner table, so a second player can never get them.
		if (targetPrefix instanceof MissionPrefix mission && !mission.isReusable()) {
			PrefixHandler.grant(targetPlayer, mission).whenComplete((granted, error) -> {
				if (error != null) InfoUtils.error(player, "내부 에러가 발생했습니다. 서버 로그를 확인하세요.");
				else if (granted) done(player);
				else InfoUtils.error(player, "칭호 &6{}&f는 한 명만 가질 수 있는데, 이미 다른 유저가 가지고 있습니다.", targetPrefix.name());
			});
			return;
		}
		if (!prefixManager.add(targetPlayer, targetPrefix)) {
			InfoUtils.error(player, "칭호를 지급할 수 없습니다. 유저 정보가 아직 불러와지지 않았습니다.");
			return;
		}
		PrefixHandler.sendAlertEffect(targetPlayer, targetPrefix);
		done(player);
	}

	private void done(Player player) {
		InfoUtils.info(player, "유저 &6{}&f에게 칭호 &6{}&f를 지급했습니다.", targetPlayer.getName(), targetPrefix.name());
	}
}
