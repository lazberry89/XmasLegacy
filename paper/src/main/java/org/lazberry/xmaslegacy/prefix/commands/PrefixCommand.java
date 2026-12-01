package org.lazberry.xmaslegacy.prefix.commands;

import org.lazberry.xmaslegacy.prefix.*;
import org.lazberry.xmaslegacy.utils.Perms;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Commands;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.SubCommand;

import java.util.*;

@Commands(command = "prefix")
@Components.Exclude(type = ServerType.LOBBY)
public class PrefixCommand implements CommandExecutor, TabCompleter {
	private final Map<String, SubCommand> commands = new HashMap<>();
    private final PrefixManager pfm;
    private final UserManager um;

	@Inject
    public PrefixCommand(PrefixManager pfm, UserManager um) {
	    this.pfm = pfm;
	    this.um = um;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull... args) {
        if (!(sender instanceof Player p)) return true;
        // /prefix <grant | deprive | equip | unequip | list | inv | inventory> <Player> <ServerPrefixType> <Prefix>
        if (Perms.admin(p, "chat")) {

        } else {
            if (args.length == 1 && args[0].startsWith("inv") || args.length == 0)
				p.openInventory(new PrefixInterface(p, um).getInventory());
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
            org.bukkit.util.StringUtil.copyPartialMatches(args[2], List.of("tier", "mastery", "mission"), completions);
            return completions;
        }

        if (args.length == 4) {
            List<String> prefixNames = switch (args[2].toLowerCase()) {
                case "tier" -> Arrays.stream(Tier.values()).map(Tier::name).toList();
                case "mastery" -> Arrays.stream(RoleMastery.values()).map(RoleMastery::name).toList();
                case "mission" -> Arrays.stream(MissionPrefix.values()).map(MissionPrefix::name).toList();
                default -> List.of();
            };

            org.bukkit.util.StringUtil.copyPartialMatches(args[3], prefixNames, completions);
            return completions;
        }

        return List.of();
    }
}
