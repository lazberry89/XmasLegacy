package org.lazberry.xmaslegacy.noticeroom;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Commands;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.Perms;

import java.text.SimpleDateFormat;
import java.util.List;

/** Admin: /공지 등록 (문장, 문장, ...) | 목록 | 삭제 (번호). Players hear new notices in the notice room on their next join. */
@Commands(command = "공지")
@Components.Include(type = ServerType.MAIN)
public class NoticeCommand implements CommandExecutor, TabCompleter {
	private static final List<String> SUBS = List.of("등록", "목록", "삭제");

	private final XmasLegacy plugin;
	private final NoticeRoomManager room;
	private final SqlNoticeRepository repo;

	@Inject
	public NoticeCommand(XmasLegacy plugin, NoticeRoomManager room, SqlNoticeRepository repo) {
		this.plugin = plugin;
		this.room = room;
		this.repo = repo;
	}

	@Override
	public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		if (!(sender instanceof Player p)) return true;
		if (!Perms.admin(p, "notice")) {
			InfoUtils.error(p, "권한이 없습니다!");
			return true;
		}
		switch (args.length == 0 ? "" : args[0]) {
			case "등록" -> add(p, String.join(" ", List.of(args).subList(1, args.length)));
			case "목록" -> list(p);
			case "삭제" -> delete(p, args.length < 2 ? "" : args[1]);
			default -> InfoUtils.error(p, "/공지 <등록 (문장, 문장, ...)|목록|삭제 (번호)>  문장 안의 쉼표는 \\, 로 적습니다.");
		}
		return true;
	}

	private void add(Player p, String text) {
		var lines = NoticeText.split(text);
		if (lines.isEmpty()) {
			InfoUtils.error(p, "/공지 등록 (문장, 문장, ...)  쉼표로 문장을 나눕니다.");
			return;
		}
		repo.insert(lines).whenComplete((notice, ex) -> Bukkit.getScheduler().runTask(plugin, () -> {
			if (ex != null) {
				InfoUtils.error(p, "공지를 저장하지 못했습니다. 콘솔을 확인해 주세요.");
				plugin.getSLF4JLogger().error("[NoticeRoom] Failed to save a notice.", ex);
				return;
			}
			room.addNotice(notice);
			InfoUtils.info(p, notice.id() + "번 공지를 등록했습니다. 문장 " + lines.size() + "개. 아직 안 들은 유저는 다음 접속 때 듣습니다.");
		}));
	}

	private void list(Player p) {
		var notices = room.notices();
		if (notices.isEmpty()) {
			InfoUtils.info(p, "등록된 공지가 없습니다.");
			return;
		}
		var format = new SimpleDateFormat("MM-dd HH:mm");
		for (var n : notices)
			InfoUtils.info(p, "#" + n.id() + " (" + format.format(n.createdAt()) + ", " + n.lines().size() + "문장) " + n.lines().getFirst());
	}

	private void delete(Player p, String arg) {
		long id;
		try {
			id = Long.parseLong(arg);
		} catch (NumberFormatException e) {
			InfoUtils.error(p, "/공지 삭제 (번호)");
			return;
		}
		repo.delete(id).whenComplete((done, ex) -> Bukkit.getScheduler().runTask(plugin, () -> {
			if (ex != null) {
				InfoUtils.error(p, "공지를 지우지 못했습니다. 콘솔을 확인해 주세요.");
				plugin.getSLF4JLogger().error("[NoticeRoom] Failed to delete notice {}.", id, ex);
			} else if (!done) {
				InfoUtils.error(p, id + "번 공지가 없습니다.");
			} else {
				room.removeNotice(id);
				InfoUtils.info(p, id + "번 공지를 지웠습니다.");
			}
		}));
	}

	@Override
	public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		if (!Perms.admin(sender, "notice")) return List.of();
		if (args.length == 1) return SUBS.stream().filter(s -> s.startsWith(args[0])).toList();
		if (args.length == 2 && args[0].equals("삭제"))
			return room.notices().stream().map(n -> String.valueOf(n.id())).filter(s -> s.startsWith(args[1])).toList();
		return List.of();
	}
}
