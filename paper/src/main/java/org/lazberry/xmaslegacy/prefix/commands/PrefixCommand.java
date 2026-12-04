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
import org.lazberry.xmaslegacy.alias.AliasManager;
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
    private final AliasManager aliasManager;

	@Inject
    public PrefixCommand(PrefixManager prefixManager, UserManager userManager, AliasManager aliasManager) {
	    this.userManager = userManager;
        this.prefixManager = prefixManager;
        this.aliasManager = aliasManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull... args) {
        if (!(sender instanceof Player p)) return true;
        // /prefix [inv | inventory]                       everyone: own prefixes
        // /prefix <grant | deprive | equip> <player> <prefix>, /prefix unequip <player>   admins
        if (args.length == 0 || args[0].toLowerCase().startsWith("inv")) {
            p.openInventory(new PrefixInterface(p, userManager).getInventory());
            return true;
        }
        String sub = args[0].toLowerCase();
        if (ALIAS_SUBS.contains(sub)) {
            if (Perms.admin(p, AliasManager.FEATURE)) alias(p, sub, args);
            else InfoUtils.error(p, "사용법: /prefix inv");
            return true;
        }
        if (!ADMIN_SUBS.contains(sub) || !Perms.admin(p, "chat")) {
            InfoUtils.error(p, "사용법: /prefix inv");
            return true;
        }
        boolean needsPrefix = !sub.equals("unequip");
        if (args.length < (needsPrefix ? 3 : 2)) {
            InfoUtils.error(p, needsPrefix ? "사용법: /prefix {} <플레이어> <칭호>" : "사용법: /prefix unequip <플레이어>", sub);
            return true;
        }
        Player targetPlayer = Bukkit.getPlayerExact(args[1]);
        if (targetPlayer == null) {
            // shortcut: only players online on this server; offline would need editing their saved user.
            InfoUtils.error(p, "&6{}&f은(는) 이 서버에 접속해 있지 않습니다.", args[1]);
            return true;
        }
        ServerPrefix prefix = needsPrefix ? ServerPrefix.parse(args[2].toUpperCase(), null) : null;
        if (needsPrefix && prefix == null) {
            InfoUtils.error(p, "&6{}&f은(는) 없는 칭호입니다.", args[2]);
            return true;
        }
        SubCommand subCommand = switch (sub) {
            case "grant" -> new PrefixCommandGrant(prefixManager, prefix, targetPlayer);
            case "deprive" -> new PrefixCommandDeprive(prefixManager, prefix, targetPlayer);
            case "equip" -> new PrefixCommandEquip(prefixManager, prefix, targetPlayer);
            default -> new PrefixCommandUnequip(prefixManager, targetPlayer);
        };
        subCommand.execute(p, args);
        return true;
    }

    private static final List<String> ADMIN_SUBS = List.of("grant", "deprive", "equip", "unequip");
    /** Alias review: /prefix requests, accept &lt;번호&gt;, changeaccept &lt;번호&gt; &lt;별칭&gt;, deny &lt;번호&gt; [이유] */
    private static final List<String> ALIAS_SUBS = List.of("requests", "accept", "changeaccept", "deny");

    private void alias(Player p, String sub, String[] args) {
        if (sub.equals("requests")) {
            aliasManager.sendRequests(p);
            return;
        }
        long id;
        try {
            id = Long.parseLong(args.length > 1 ? args[1].replace("#", "") : "");
        } catch (NumberFormatException e) {
            InfoUtils.error(p, "사용법: /prefix {} <번호>{}", sub,
                    sub.equals("changeaccept") ? " <별칭>" : sub.equals("deny") ? " [이유]" : "");
            return;
        }
        switch (sub) {
            case "accept" -> aliasManager.accept(p, id, null);
            case "changeaccept" -> {
                if (args.length < 3) InfoUtils.error(p, "사용법: /prefix changeaccept <번호> <별칭>");
                else aliasManager.accept(p, id, String.join(" ", Arrays.copyOfRange(args, 2, args.length)));
            }
            default -> aliasManager.deny(p, id, String.join(" ", Arrays.copyOfRange(args, 2, args.length)).trim());
        }
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            List<String> commands = new ArrayList<>(List.of("inv", "inventory"));
            if (Perms.admin(sender, "chat")) commands.addAll(ADMIN_SUBS);
            if (Perms.admin(sender, AliasManager.FEATURE)) commands.addAll(ALIAS_SUBS);
            StringUtil.copyPartialMatches(args[0], commands, completions);
            return completions;
        }

        if (ALIAS_SUBS.contains(args[0].toLowerCase())) return List.of();
        if (!Perms.admin(sender, "chat")) return List.of();

        if (args.length == 2) {
            return null;
        }

        if (args.length == 3 && !args[0].equalsIgnoreCase("unequip")) {
            List<String> prefixNames = Stream.of(ServerPrefix.values())
                    .map(ServerPrefix::name)
                    .toList();

            StringUtil.copyPartialMatches(args[2], prefixNames, completions);
            return completions;
        }

        return List.of();
    }
}
