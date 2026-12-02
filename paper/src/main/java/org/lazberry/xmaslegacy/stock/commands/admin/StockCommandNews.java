package org.lazberry.xmaslegacy.stock.commands.admin;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.stock.news.StockNewsTask;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.SubCommand;

/** /주식 관리 뉴스: the AI writes one stock news now. */
public record StockCommandNews(StockNewsTask news) implements SubCommand {

	@Override
	public void execute(@NotNull Player player, @NotNull String @NotNull ... args) {
		String notSent = news.writeNow(player);
		if (notSent != null) InfoUtils.error(player, notSent);
		else InfoUtils.info(player, "AI에게 뉴스를 요청했습니다. 잠시 후 발표됩니다.");
	}
}
