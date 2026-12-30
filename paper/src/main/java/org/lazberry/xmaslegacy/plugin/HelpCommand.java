package org.lazberry.xmaslegacy.plugin;

import net.kyori.adventure.text.Component;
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

/** /도움말: the player commands, each clickable to put it in the chat box. Nothing else in game lists them. */
@Commands(command = "도움말", aliases = {"명령어", "메뉴"})
@Components.Include(type = ServerType.GLOBAL)
public class HelpCommand implements CommandExecutor {
	record Entry(String command, String description) {}

	static final List<Entry> ENTRIES = List.of(
			new Entry("/퀘스트", "필수 퀘스트와 매일 바뀌는 데일리 퀘스트, 보상 받기"),
			new Entry("/가방", "개인 저장공간 (인벤토리가 가득 차면 보상이 여기로)"),
			new Entry("/도감", "아이템을 도감에 등록하고 완성 보상 받기"),
			new Entry("/주식", "주식 시세 보기와 매매 (메인 서버)"),
			new Entry("/파티", "파티 생성, 초대, 나가기 (서버를 옮겨도 유지)"),
			new Entry("/거래 ", "같은 서버에 있는 유저와 물건 거래하기"),
			new Entry("/출금 ", "돈을 현금 아이템으로 바꾸기 (우클릭하면 다시 입금)"),
			new Entry("/tpa ", "다른 유저에게 텔레포트 요청 (다른 서버도 가능)"),
			new Entry("/귓 ", "귓속말 보내기"),
			new Entry("/rank", "내 순위 보기"),
			new Entry("/prefix inv", "보유한 칭호 장착하기"),
			new Entry("/미션칭호", "미션 칭호 목록과 획득 조건"),
			new Entry("/별칭설정 ", "채팅에 표시될 별칭 신청 (관리자 승인 후 적용)"),
			new Entry("/문의 ", "관리자에게 문의하기"),
			new Entry("/문의함", "문의 답변 확인하기"),
			new Entry("/웹상품", "웹에서 파는 후원 상품 보기"),
			new Entry("/약관", "이용 약관 다시 보기"));

	@Override
	public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		sender.sendMessage(ColorUtils.chat("&6&l[ 명령어 도움말 ] &7클릭하면 채팅창에 입력됩니다."));
		for (Entry e : ENTRIES) {
			Component line = ColorUtils.chat("&e" + e.command().trim() + " &8- &f" + e.description())
					.clickEvent(ClickEvent.suggestCommand(e.command()))
					.hoverEvent(HoverEvent.showText(ColorUtils.chat("&7클릭해서 &e" + e.command().trim() + "&7 입력")));
			sender.sendMessage(line);
		}
		return true;
	}
}
