package org.lazberry.xmaslegacy.api.donate;

import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Commands;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.utils.ColorUtils;

import java.util.List;

/** /웹상품: what the web store sells; clicking any line opens the store. */
@Commands(command = "웹상품")
@Components.Include(type = ServerType.GLOBAL)
public class WebProductCommand implements CommandExecutor {
	private static final String URL = "https://xmaslegacy.xyz/donate";

	/** Keep in step with the rewards in {@link ProductActionManager}. */
	private static final List<String> LINES = List.of(
			"&6&l[ 웹 상품 ] &7클릭하면 후원 페이지가 열립니다.",
			"&e스타터 팩 &8- &f해바라기 빵 64개, 화폐 297개",
			"&e서포터 &8- &fSUPER RICH 칭호",
			"&e가챠 상자 묶음 &8- &f크로마틱 히든 꾸러미 10개 &8(확률형 아이템)",
			"&e고급 가챠 세트 &8- &f크로마틱 히든 꾸러미 5개, 고급 크로마틱 상자 5개 &8(확률형 아이템)",
			"&e장비 스킨 상자 &8- &f장비 스킨 상자 1개 &8(확률형 아이템)",
			"&b&n" + URL); // written out too: Bedrock chat cannot be clicked

	@Override
	public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		for (String line : LINES)
			sender.sendMessage(ColorUtils.chat(line)
					.clickEvent(ClickEvent.openUrl(URL))
					.hoverEvent(HoverEvent.showText(ColorUtils.chat("&7클릭해서 &e후원 페이지&7 열기"))));
		return true;
	}
}
