package org.lazberry.xmaslegacy.shop.command;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.shop.showcase.ShowCaseManager;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.SubCommand;

public record GoodsCommandSetRemove(ShowCaseManager showCaseManager) implements SubCommand {

	@Override
	public void execute(@NotNull Player player, @NotNull String @NotNull ... args) {
		if (args.length < 2) {
			InfoUtils.error(player, "/goods setremove <세트이름>");
			return;
		}
		if (showCaseManager.removeSet(args[1])) InfoUtils.info(player, "세트를 삭제했습니다. 안에 있던 상품은 남아 있습니다.");
		else InfoUtils.error(player, "존재하지 않는 세트입니다.");
	}
}
