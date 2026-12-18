package org.lazberry.xmaslegacy.noticeroom;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Commands;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.Perms;

import java.util.List;

/** Admin: /공지방 방생성 | 자리 | npc | 미리보기. 방생성 builds a small room around the admin and places everything. Each spot is where the admin stands; the mannequin faces the admin's way. */
@Commands(command = "공지방")
@Components.Include(type = ServerType.MAIN)
public class NoticeRoomCommand implements CommandExecutor, TabCompleter {
	private static final List<String> SUBS = List.of("방생성", "자리", "npc", "미리보기");

	private final NoticeRoomManager room;

	@Inject
	public NoticeRoomCommand(NoticeRoomManager room) {
		this.room = room;
	}

	@Override
	public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		if (!(sender instanceof Player p)) return true;
		if (!Perms.admin(p, "notice")) {
			InfoUtils.error(p, "권한이 없습니다!");
			return true;
		}
		switch (args.length == 0 ? "" : args[0]) {
			case "방생성" -> {
				room.buildRoom(p.getLocation());
				InfoUtils.info(p, "지금 위치를 바닥 가운데로 방을 짓고 자리와 NPC를 배치했습니다.");
			}
			case "자리" -> {
				room.setSeat(p.getLocation());
				InfoUtils.info(p, "유저가 설 자리를 지금 위치로 정했습니다.");
			}
			case "npc" -> {
				room.setNpc(p.getLocation());
				InfoUtils.info(p, "안내 NPC를 지금 위치에 세웠습니다. 바라보던 방향을 봅니다.");
			}
			case "미리보기" -> {
				if (!room.isReady()) InfoUtils.error(p, "먼저 /공지방 자리 와 /공지방 npc 로 방을 정해 주세요.");
				else if (!room.preview(p)) InfoUtils.error(p, "이미 안내를 듣는 중입니다.");
			}
			default -> InfoUtils.error(p, "/공지방 <방생성|자리|npc|미리보기>");
		}
		return true;
	}

	@Override
	public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		if (args.length != 1 || !Perms.admin(sender, "notice")) return List.of();
		return SUBS.stream().filter(s -> s.startsWith(args[0])).toList();
	}
}
