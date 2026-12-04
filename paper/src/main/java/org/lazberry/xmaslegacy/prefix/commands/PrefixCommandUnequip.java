package org.lazberry.xmaslegacy.prefix.commands;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.prefix.PrefixManager;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.SubCommand;

/** /prefix unequip &lt;player&gt; */
public record PrefixCommandUnequip(PrefixManager prefixManager, Player targetPlayer) implements SubCommand {
	@Override
	public void execute(@NotNull Player player, @NotNull String @NotNull ... args) {
		if (prefixManager.unequip(targetPlayer)) InfoUtils.info(player, "유저 &6{}&f의 칭호를 해제했습니다.", targetPlayer.getName());
		else InfoUtils.error(player, "&6{}&f은(는) 장착한 칭호가 없습니다.", targetPlayer.getName());
	}
}
