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

/** Admin: /프로즌 wakes the boss on the block the admin looks at, /프로즌 심장 [수] gives what players wake him with, /프로즌 조각 [수] what they craft it from, /프로즌 마력 [수] what he leaves, /프로즌 망령 the wraith that drops it, /프로즌 검객 the frost swordsman, /프로즌 눈보라 the storm that else comes by chance. */
@Commands(command = "프로즌")
@Components.Include(type = {ServerType.MAIN, ServerType.WILD})
public class FrozenCommand implements CommandExecutor, TabCompleter {
	private static final String HEART = "심장", SHARD = "조각", POWER = "마력", STORM = "눈보라", WRAITH = "망령", SWORDSMAN = "검객";

	private final FrozenBoss boss;
	private final FrozenWraiths wraiths;
	private final FrozenStormTask storm;

	@Inject
	public FrozenCommand(FrozenBoss boss, FrozenWraiths wraiths, FrozenStormTask storm) {
		this.boss = boss;
		this.wraiths = wraiths;
		this.storm = storm;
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
		if (what.equals(HEART) || what.equals(SHARD) || what.equals(POWER)) {
			int amount = args.length > 1 && args[1].matches("[1-9]\\d?") ? Math.min(64, Integer.parseInt(args[1])) : 1;
			var item = switch (what) {
				case HEART -> FrozenHeart.heart(amount);
				case SHARD -> FrozenHeart.shard(amount);
				default -> FrozenHeart.power(amount);
			};
			p.getInventory().addItem(item).values().forEach(i -> p.getWorld().dropItem(p.getLocation(), i));
			return true;
		}
		var block = p.getTargetBlockExact(30);
		if (block == null) {
			InfoUtils.error(p, "30칸 안의 바닥을 바라보고 쳐 주세요.");
			return true;
		}
		Location at = block.getLocation().add(0.5, 1, 0.5);
		at.setYaw(p.getLocation().getYaw() + 180);
		at.setPitch(0);
		if (what.equals(WRAITH)) {
			if (wraiths.isUnwelcome(at)) InfoUtils.error(p, "평화로움 난이도이거나 프로즌이 싸우는 곳에는 망령이 나오지 않습니다.");
			else wraiths.spawn(at);
			return true;
		}
		boolean duel = what.equals(SWORDSMAN);
		String why = boss.refuse(at, duel ? "서리 검객" : "프로즌");
		if (why != null) InfoUtils.error(p, why);
		else if (duel) boss.duel(at, p);
		else boss.begin(at, p);
		return true;
	}

	@Override
	public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		return args.length == 1 && Perms.admin(sender, "frozen") ? List.of(HEART, SHARD, POWER, WRAITH, SWORDSMAN, STORM) : List.of();
	}
}
