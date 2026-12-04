package org.lazberry.xmaslegacy.prefix.commands;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.prefix.PrefixManager;
import org.lazberry.xmaslegacy.prefix.ServerPrefix;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.SubCommand;

/** /prefix equip &lt;player&gt; &lt;prefix&gt;: only a prefix the player owns. */
public record PrefixCommandEquip(PrefixManager prefixManager, ServerPrefix targetPrefix, Player targetPlayer) implements SubCommand {
	@Override
	public void execute(@NotNull Player player, @NotNull String @NotNull ... args) {
		if (prefixManager.equip(targetPlayer, targetPrefix))
			InfoUtils.info(player, "유저 &6{}&f에게 칭호 &6{}&f를 장착시켰습니다.", targetPlayer.getName(), targetPrefix.name());
		else InfoUtils.error(player, "&6{}&f은(는) 칭호 &6{}&f를 가지고 있지 않습니다.", targetPlayer.getName(), targetPrefix.name());
	}
}
