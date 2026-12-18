package org.lazberry.xmaslegacy.worldreaper;

import org.bukkit.Material;
import org.bukkit.block.Block;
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
import org.lazberry.xmaslegacy.worldreaper.WorldReaperManager.Waypoint;

import java.util.Arrays;
import java.util.List;

/** Admin: /월드리퍼 등록 (id) (이름) on the beacon looked at, /월드리퍼 삭제 (id), /월드리퍼 목록. */
@Commands(command = "월드리퍼")
@Components.Include(type = {ServerType.MAIN, ServerType.WILD})
public class WorldReaperCommand implements CommandExecutor, TabCompleter {
	private static final String ADD = "등록";
	private static final String REMOVE = "삭제";
	private static final String LIST = "목록";

	private final WorldReaperManager manager;

	@Inject
	public WorldReaperCommand(WorldReaperManager manager) {
		this.manager = manager;
	}

	@Override
	public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		if (!(sender instanceof Player p)) return true;
		if (!Perms.admin(p, WorldReaperManager.PERMISSION)) {
			InfoUtils.error(p, "권한이 없습니다!");
			return true;
		}
		if (args.length >= 3 && args[0].equals(ADD)) add(p, args[1], String.join(" ", Arrays.copyOfRange(args, 2, args.length)));
		else if (args.length == 2 && args[0].equals(REMOVE)) {
			if (manager.remove(args[1])) InfoUtils.info(p, "장소 " + args[1] + "을(를) 삭제했습니다.");
			else InfoUtils.error(p, "그런 장소가 없습니다.");
		} else if (args.length == 1 && args[0].equals(LIST)) {
			if (manager.waypoints().isEmpty()) InfoUtils.info(p, "등록된 장소가 없습니다.");
			for (Waypoint w : manager.waypoints()) {
				var l = w.beacon();
				InfoUtils.info(p, w.id() + " &7- &f" + w.name() + " &7(" + l.getBlockX() + ", " + l.getBlockY() + ", " + l.getBlockZ() + ")");
			}
		} else InfoUtils.error(p, "사용법: /월드리퍼 등록 (id) (이름) | 삭제 (id) | 목록");
		return true;
	}

	private void add(Player p, String id, String name) {
		Block block = p.getTargetBlockExact(10);
		if (block == null || block.getType() != Material.BEACON) {
			InfoUtils.error(p, "등록할 신호기를 바라봐 주세요.");
			return;
		}
		boolean replaced = manager.get(id) != null;
		manager.add(new Waypoint(id, name, block.getLocation()));
		InfoUtils.info(p, "장소 " + name + "을(를) " + (replaced ? "갱신" : "등록") + "했습니다.");
	}

	@Override
	public @NotNull List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		if (!Perms.admin(sender, WorldReaperManager.PERMISSION)) return List.of();
		if (args.length == 1) return List.of(ADD, REMOVE, LIST);
		if (args.length == 2 && args[0].equals(REMOVE)) return manager.waypoints().stream().map(Waypoint::id).toList();
		return List.of();
	}
}
