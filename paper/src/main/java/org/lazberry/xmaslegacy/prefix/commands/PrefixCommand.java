package org.lazberry.xmaslegacy.prefix.commands;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Commands;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.prefix.*;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.Perms;
import org.lazberry.xmaslegacy.utils.SubCommand;

import java.util.*;
import java.util.stream.Stream;

@Commands(command = "prefix")
@Components.Exclude(type = ServerType.LOBBY)
public class PrefixCommand implements CommandExecutor, TabCompleter {
    private final UserManager userManager;
    private final PrefixManager prefixManager;

	@Inject
    public PrefixCommand(PrefixManager prefixManager, UserManager userManager) {
	    this.userManager = userManager;
        this.prefixManager = prefixManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull... args) {
        if (!(sender instanceof Player p)) return true;
        // /prefix <grant | deprive | equip | unequip | list | inv | inventory> <Player> <ServerPrefixType> <Prefix>
        if (Perms.admin(p, "chat")) {
            if (args.length < 3) {
                InfoUtils.error(p, "명령어의 인자가 부족합니다.");
                return true;
            }
            OfflinePlayer target = Bukkit.getOfflinePlayerIfCached(args[1]);
            if (target == null) {
                InfoUtils.error(p, "해당 플레이어를 찾을 수 없습니다.");
                return true;
            }
            var targetPlayer = target.getPlayer();
            if (targetPlayer == null) {
                InfoUtils.error(p, "현재 해당 플레이어를 찾을 수 없습니다.");
                return true;
            }
            ServerPrefix prefix = ServerPrefix.parse(args[2].toUpperCase(), null);
            if (prefix == null) {
                InfoUtils.error(p, "유효한 칭호가 아닙니다.");
                return true;
            }
            SubCommand subCommand = switch (args[0].toLowerCase()) {
                case "grant" -> new PrefixCommandGrant(prefixManager, prefix, targetPlayer);
                case "deprive" -> new PrefixCommandDeprive(prefixManager, prefix, targetPlayer);
                default -> null;
            };
            if (subCommand == null) {
                InfoUtils.error(p, "올바르지 않는 명령어입니다.");
                return true;
            }
            subCommand.execute(p, args);
        } else {
            if (args.length == 1 && args[0].startsWith("inv") || args.length == 0)
				p.openInventory(new PrefixInterface(p, userManager).getInventory());
        }
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            List<String> commands = new ArrayList<>(List.of("inv", "inventory"));
            if (Perms.admin(sender, "chat")) {
                commands.addAll(List.of("grant", "deprive", "equip", "unequip"));
            }
            StringUtil.copyPartialMatches(args[0], commands, completions);
            return completions;
        }

        if (!Perms.admin(sender, "chat")) return List.of();

        if (args.length == 2) {
            return null;
        }

        if (args.length == 3) {
            List<String> prefixNames = Stream.of(ServerPrefix.values())
                    .map(ServerPrefix::name)
                    .toList();

            StringUtil.copyPartialMatches(args[2], prefixNames, completions);
            return completions;
        }

        return List.of();
    }
}
