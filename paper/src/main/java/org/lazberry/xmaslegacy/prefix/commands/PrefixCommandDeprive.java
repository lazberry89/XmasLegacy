package org.lazberry.xmaslegacy.prefix.commands;

import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.prefix.MissionPrefix;
import org.lazberry.xmaslegacy.prefix.PrefixHandler;
import org.lazberry.xmaslegacy.prefix.PrefixManager;
import org.lazberry.xmaslegacy.prefix.ServerPrefix;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.SubCommand;

/** /prefix deprive &lt;player&gt; &lt;prefix&gt;: also takes it off, and frees a one-owner prefix for someone else. */
@Slf4j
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
		if (!prefixManager.remove(targetPlayer, targetPrefix)) {
			InfoUtils.error(player, "&6{}&f은(는) 칭호 &6{}&f를 가지고 있지 않습니다.", targetPlayer.getName(), targetPrefix.name());
			return;
		}
		if (targetPrefix instanceof MissionPrefix mission && !mission.isReusable())
			PrefixHandler.release(targetPlayer.getUniqueId(), mission).exceptionally(e -> {
				log.error("Failed to free prefix {} taken from {}", mission, targetPlayer.getName(), e);
				InfoUtils.error(player, "칭호는 뺐지만, 다른 유저가 다시 받을 수 있게 푸는 데 실패했습니다. 서버 로그를 확인하세요.");
				return null;
			});
		InfoUtils.info(player, "유저 &6{}&f에게서 칭호 &6{}&f를 제거했습니다.", targetPlayer.getName(), targetPrefix.name());
	}
}
