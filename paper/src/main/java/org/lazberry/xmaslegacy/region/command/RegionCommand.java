package org.lazberry.xmaslegacy.region.command;

import org.lazberry.xmaslegacy.utils.Perms;

import lombok.extern.slf4j.Slf4j;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;
import org.lazberry.xmaslegacy.region.screen.RegionSettingInterface;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Commands;
import org.lazberry.xmaslegacy.region.Region;
import org.lazberry.xmaslegacy.region.RegionManager;
import org.lazberry.xmaslegacy.region.RegionPermission;
import org.lazberry.xmaslegacy.temperature.WarmthManager;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.SubCommand;
import org.lazberry.xmaslegacy.settings.Alert;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.ServerType;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

@Slf4j
@Components.Include(type = ServerType.WILD)
@Commands(command = "구역", aliases = {"region", "rg"})
public class RegionCommand implements CommandExecutor, TabCompleter {
	private final @NotNull Map<String, SubCommand> commands = new HashMap<>();
	private final @NotNull RegionManager rm;
	private final @NotNull WarmthManager wm;

	@Inject
	public RegionCommand(@NotNull RegionManager rm, @NotNull WarmthManager wm) {
		this.rm = rm;
		this.wm = wm;
		var setting = new RegionCommandSetting(rm);
		var delete = new RegionCommandDelete(rm);
		for (var perm : RegionPermission.values()) {
			this.commands.put(perm.name().toLowerCase(), setting);
			this.commands.put(koreanKey(perm), setting);
		}
		this.commands.put("delete", delete);
		this.commands.put("삭제", delete);
		var addFriend = new RegionCommandFriend(rm, true);
		var removeFriend = new RegionCommandFriend(rm, false);
		this.commands.put("addfriend", addFriend);
		this.commands.put("친구추가", addFriend);
		this.commands.put("removefriend", removeFriend);
		this.commands.put("친구삭제", removeFriend);
	}

	@Override
	public boolean onCommand(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		if (!(commandSender instanceof Player p)) return true;
		try {
			if (args.length == 0) {
				if (Perms.admin(p, "region")) p.getInventory().addItem(RegionManager.RegionTicket());
				else p.sendMessage(ColorUtils.chat(Alert.YELLOW + " 사용법: /구역 <ID> <설정> <값>"));
				return true;
			}

			if (args.length == 1) {
				Region region = rm.getRegion(args[0]);
				if (region == null) {
					p.sendMessage(ColorUtils.chat(Alert.RED + " 아이디가 잘못되었습니다!"));
					return true;
				}
				if (!Perms.admin(p, "region") && !region.getOwner().equals(p.getUniqueId())) {
					p.sendMessage(ColorUtils.chat(Alert.RED + " 권한이 없습니다!"));
					return true;
				}
				p.openInventory(new RegionSettingInterface(region, wm.getWarmthZone(region.getKey())).getInventory());
				return true;
			}

			if (args[1].isBlank()) return true;

			SubCommand sub = this.commands.get(args[1].toLowerCase());
			if (sub == null) {
				InfoUtils.error(p, "유효하지 않은 명령어입니다.");
				return true;
			}
			if (sub instanceof RegionCommandSetting && args.length < 3) {
				InfoUtils.error(p, "사용법: /구역 <ID> <설정> <값>");
				return true;
			}

			sub.execute(p, args);
			return true;
		} catch (Exception e) {
			log.error("Error occurred while executing command {}", label, e);
			InfoUtils.error(p, "명령어 사용 중 내부 예외가 발생했습니다.");
			return true;
		}
	}

	@Override
	public @Nullable List<String> onTabComplete(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String label, @NotNull String @NonNull [] args) {
		if (!(commandSender instanceof Player p)) return List.of();

		String lowerLabel = label.toLowerCase();
		boolean isEnglish = lowerLabel.equals("region") || lowerLabel.equals("rg");

		if (args.length == 1) {
			List<Region> targetList = Perms.admin(p, "region") ? rm.getRegions() : rm.getRegion(p);
			if (targetList.isEmpty()) return List.of();

			return targetList.stream()
					.map(Region::getId)
					.filter(id -> id.toLowerCase().startsWith(args[0].toLowerCase()))
					.toList();
		}

		if (args.length == 2) {
			Stream<String> subCommands = Stream.concat(Arrays.stream(RegionPermission.values())
					.map(perm -> isEnglish ? perm.name().toLowerCase() : koreanKey(perm)),
					isEnglish ? Stream.of("delete", "addfriend", "removefriend") : Stream.of("삭제", "친구추가", "친구삭제"));

			return subCommands
					.filter(sub -> sub.toLowerCase().startsWith(args[1].toLowerCase()))
					.toList();
		}

		// 3. 허용/차단 값 추천
		if (args.length == 3) {
			String subCommand = args[1].toLowerCase();

			if (commands.get(subCommand) instanceof RegionCommandFriend) return null; // player names

			// 💡 유저가 혼용해서 쳤을 때를 대비해 한/영 서브커맨드 둘 다 방어벽에 넣어줍니다.
			if (RegionPermission.parse(subCommand) != null) {
				Stream<String> values = isEnglish
						? Stream.of("allow", "block")
						: Stream.of("허용", "차단");
				return values
						.filter(val -> val.toLowerCase().startsWith(args[2].toLowerCase()))
						.toList();
			}
		}
		return List.of();
	}

	/** The Korean name as one word, since command arguments split on spaces. */
	private static String koreanKey(RegionPermission perm) {
		return perm.getDisplayName().replace(" ", "").replace("·", "");
	}
}
