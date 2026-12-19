package org.lazberry.xmaslegacy.wild.frozen;

import org.bukkit.Location;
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

/** Admin: /프로즌 [빙결화] puts one on the block the admin looks at. */
@Commands(command = "프로즌")
@Components.Include(type = ServerType.WILD)
public class FrozenCommand implements CommandExecutor, TabCompleter {
	private static final String ICE = "빙결화";

	private final FrozenMob frozen;

	@Inject
	public FrozenCommand(FrozenMob frozen) {
		this.frozen = frozen;
	}

	@Override
	public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		if (!(sender instanceof Player p)) return true;
		if (!Perms.admin(p, "frozen")) {
			InfoUtils.error(p, "권한이 없습니다!");
			return true;
		}
		var block = p.getTargetBlockExact(30);
		if (block == null) {
			InfoUtils.error(p, "30칸 안의 바닥을 바라보고 쳐 주세요.");
			return true;
		}
		Location at = block.getLocation().add(0.5, 1, 0.5);
		at.setYaw(p.getLocation().getYaw() + 180);
		frozen.spawn(at, args.length > 0 && args[0].equals(ICE));
		return true;
	}

	@Override
	public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		return args.length == 1 && Perms.admin(sender, "frozen") ? List.of(ICE) : List.of();
	}
}
