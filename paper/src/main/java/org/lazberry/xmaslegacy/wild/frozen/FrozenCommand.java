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

/** Admin: /프로즌 [빙결화] puts one on the block the admin looks at; /프로즌 눈보라 and /프로즌 환영 bring on what else comes by chance. */
@Commands(command = "프로즌")
@Components.Include(type = ServerType.WILD)
public class FrozenCommand implements CommandExecutor, TabCompleter {
	private static final String ICE = "빙결화", STORM = "눈보라", ILLUSION = "환영";

	private final FrozenMob frozen;
	private final FrozenStormTask storm;
	private final FrozenIllusionTask illusion;

	@Inject
	public FrozenCommand(FrozenMob frozen, FrozenStormTask storm, FrozenIllusionTask illusion) {
		this.frozen = frozen;
		this.storm = storm;
		this.illusion = illusion;
	}

	@Override
	public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		if (!(sender instanceof Player p)) return true;
		if (!Perms.admin(p, "frozen")) {
			InfoUtils.error(p, "권한이 없습니다!");
			return true;
		}
		String what = args.length > 0 ? args[0] : "";
		if (what.equals(STORM)) {
			storm.begin();
			return true;
		}
		if (what.equals(ILLUSION)) {
			if (!illusion.appear(p)) InfoUtils.error(p, "환영이 설 자리가 없거나 이미 나와 있습니다. 안개 땅에서 트인 쪽을 보고 쳐 주세요.");
			return true;
		}
		var block = p.getTargetBlockExact(30);
		if (block == null) {
			InfoUtils.error(p, "30칸 안의 바닥을 바라보고 쳐 주세요.");
			return true;
		}
		Location at = block.getLocation().add(0.5, 1, 0.5);
		at.setYaw(p.getLocation().getYaw() + 180);
		frozen.spawn(at, what.equals(ICE));
		return true;
	}

	@Override
	public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		return args.length == 1 && Perms.admin(sender, "frozen") ? List.of(ICE, STORM, ILLUSION) : List.of();
	}
}
