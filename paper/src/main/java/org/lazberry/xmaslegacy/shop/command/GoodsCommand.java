package org.lazberry.xmaslegacy.shop.command;

import org.lazberry.xmaslegacy.utils.Perms;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Commands;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.shop.showcase.ShowCaseManager;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.SubCommand;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Commands(command = "goods")
@Components.Exclude(type = ServerType.LOBBY)
public class GoodsCommand implements CommandExecutor, TabCompleter {
	private final Map<String, SubCommand> commands = new HashMap<>();
	private final ShowCaseManager showcaseManager;

	@Inject
	public GoodsCommand(ShowCaseManager showcaseManager) {
		this.showcaseManager = showcaseManager;
		this.commands.put("create", new GoodsCommandCreate(showcaseManager));
		this.commands.put("remove", new GoodsCommandRemove(showcaseManager));
		this.commands.put("setcreate", new GoodsCommandSetCreate(showcaseManager));
		this.commands.put("setremove", new GoodsCommandSetRemove(showcaseManager));
		this.commands.put("showcase", new GoodsCommandShowcase(showcaseManager));
		this.commands.put("info_display", new GoodsCommandInfo(showcaseManager));
		this.commands.put("hide_display", new GoodsCommandHide(showcaseManager));
	}

	@Override
	public boolean onCommand(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String s, @NotNull String @NotNull [] args) {
		if (!(commandSender instanceof Player player)) return true;
		if (!Perms.admin(player, "shop")) return true;
		if (args.length == 0) {
			InfoUtils.error(player, "유효한 명령어가 아닙니다.");
			return true;
		}
		var subCommand = commands.get(args[0].toLowerCase());
		if (subCommand == null) {
			InfoUtils.error(player, "유효한 명령어가 아닙니다.");
			return true;
		}
		subCommand.execute(player, args);
		return true;
	}

	@Override
	public @Nullable List<String> onTabComplete(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String s, @NotNull String @NotNull [] args) {
		if (args.length == 1) return List.of("create", "remove", "setcreate", "setremove", "showcase", "info_display", "hide_display");
		if (args.length == 2) {
			var names = new ArrayList<String>();
			if (args[0].equalsIgnoreCase("remove") || args[0].equalsIgnoreCase("showcase")) names.addAll(showcaseManager.getGoodsNames());
			if (args[0].toLowerCase().startsWith("set") || args[0].equalsIgnoreCase("showcase")) names.addAll(showcaseManager.getSetNames());
			return matching(args[1], names);
		}
		if (args.length >= 3 && args[0].equalsIgnoreCase("setcreate")) return matching(args[args.length - 1], showcaseManager.getGoodsNames());
		if (args.length == 3 && args[0].equalsIgnoreCase("showcase")) {
			return List.of("create", "remove");
		}
		return List.of();
	}

	private static List<String> matching(String typed, Collection<String> names) {
		return StringUtil.copyPartialMatches(typed, names, new ArrayList<>());
	}
}
