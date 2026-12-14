package org.lazberry.xmaslegacy.staff;

import lombok.extern.slf4j.Slf4j;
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
import org.lazberry.xmaslegacy.user.NetworkBans;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.Perms;

import java.util.List;

/** /신의지팡이 gives the staff, /신의지팡이 밴해제 (이름) lifts a ban made with it. */
@Slf4j
@Commands(command = "신의지팡이")
@Components.Exclude(type = ServerType.LOBBY)
public class GodStaffCommand implements CommandExecutor, TabCompleter {
	private static final String UNBAN = "밴해제";

	private final XmasLegacy plugin;

	@Inject
	public GodStaffCommand(XmasLegacy plugin) {
		this.plugin = plugin;
	}

	@Override
	public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		if (!(sender instanceof Player p)) return true;
		if (!Perms.admin(p, GodStaffManager.PERMISSION)) {
			InfoUtils.error(p, "권한이 없습니다!");
			return true;
		}
		if (args.length == 0) {
			if (p.getInventory().addItem(GodStaff.create(StaffAction.INVENTORY)).isEmpty()) InfoUtils.info(p, "신의 지팡이를 받았습니다.");
			else InfoUtils.error(p, "인벤토리에 빈 칸이 없습니다.");
		} else if (args.length == 2 && args[0].equals(UNBAN)) {
			unban(p, args[1]);
		} else {
			InfoUtils.error(p, "사용법: /신의지팡이 또는 /신의지팡이 밴해제 (이름)");
		}
		return true;
	}

	private void unban(Player p, String name) {
		Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
			String result;
			try {
				result = NetworkBans.unban(name) ? name + "님의 밴을 해제했습니다." : "밴된 플레이어 중에 " + name + "님이 없습니다.";
				log.info("[GodStaff] {} unban {}: {}", p.getName(), name, result);
			} catch (RuntimeException e) {
				log.error("[GodStaff] Failed to unban {}", name, e);
				result = "밴을 해제하지 못했습니다. 로그를 확인해주세요.";
			}
			String message = result;
			Bukkit.getScheduler().runTask(plugin, () -> InfoUtils.info(p, message));
		});
	}

	@Override
	public @NotNull List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		return args.length == 1 && Perms.admin(sender, GodStaffManager.PERMISSION) ? List.of(UNBAN) : List.of();
	}
}
