package org.lazberry.xmaslegacy.backup;

import org.bukkit.Bukkit;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Commands;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.Perms;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** /복구 &lt;닉네임&gt; [날짜] [시각]: finds a saved state of a player, online or not, and puts it back. */
@Commands(command = "복구")
@Components.Exclude(type = ServerType.LOBBY)
public class SnapshotCommand implements CommandExecutor, TabCompleter {
	private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("MM-dd");

	private final SnapshotManager manager;
	private final SqlSnapshotRepository repo;

	@Inject
	public SnapshotCommand(SnapshotManager manager, SqlSnapshotRepository repo) {
		this.manager = manager;
		this.repo = repo;
	}

	@Override
	public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		if (!(sender instanceof Player p)) return true;
		if (!Perms.admin(p, SnapshotManager.FEATURE)) {
			p.sendMessage(ColorUtils.chat("&c권한이 없습니다."));
			return true;
		}
		long until = Long.MAX_VALUE;
		try {
			if (args.length < 1 || args.length > 3) throw new IllegalArgumentException();
			if (args.length > 1) until = Snapshot.until(args[1], args.length > 2 ? args[2] : null, LocalDate.now(Snapshot.KST));
		} catch (IllegalArgumentException e) {
			p.sendMessage(ColorUtils.chat("&c사용법: /복구 <닉네임> [날짜] [시각] &7(예: /복구 Steve 12-24 16시, /복구 Steve 12-24 16:30)"));
			return true;
		}
		long to = until;
		manager.async(() -> {
			Snapshot latest = repo.latestByName(args[0]);
			if (latest == null) manager.sync(() -> p.sendMessage(ColorUtils.chat("&c" + args[0] + "님의 저장된 기록이 없습니다.")));
			else SnapshotGui.open(manager, repo, p, latest, to, 0);
		});
		return true;
	}

	@Override
	public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		if (!Perms.admin(sender, SnapshotManager.FEATURE)) return List.of();
		Stream<String> all = switch (args.length) {
			case 1 -> Bukkit.getOnlinePlayers().stream().map(Player::getName);
			case 2 -> IntStream.rangeClosed(0, SnapshotManager.KEEP_DAYS).mapToObj(i -> LocalDate.now(Snapshot.KST).minusDays(i).format(DAY));
			case 3 -> IntStream.range(0, 24).mapToObj(h -> h + "시");
			default -> Stream.empty();
		};
		return all.filter(s -> s.toLowerCase().startsWith(args[args.length - 1].toLowerCase())).toList();
	}
}
