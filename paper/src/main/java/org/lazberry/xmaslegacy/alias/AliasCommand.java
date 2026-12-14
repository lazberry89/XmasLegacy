package org.lazberry.xmaslegacy.alias;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Commands;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.utils.FloodgateUtils;
import org.lazberry.xmaslegacy.utils.InfoUtils;

import java.util.List;

/** /별칭설정 opens the request window; /별칭설정 &lt;별칭&gt; submits directly. */
@Commands(command = "별칭설정")
@Components.Exclude(type = ServerType.LOBBY)
public class AliasCommand implements CommandExecutor, TabCompleter {
	private final AliasManager aliases;

	@Inject
	public AliasCommand(AliasManager aliases) {
		this.aliases = aliases;
	}

	@Override
	public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		if (!(sender instanceof Player p)) return true;
		if (args.length == 0) {
			// Bedrock clients get the command form until the Geyser translation of dialogs is checked.
			if (FloodgateUtils.isFloodgate(p)) InfoUtils.error(p, "사용법: /별칭설정 <별칭> &7(한글·영어·숫자 2~8자)");
			else AliasDialog.open(p, aliases);
			return true;
		}
		aliases.submit(p, String.join(" ", args)); // spaces are rejected by the rules with a clear message
		return true;
	}

	@Override
	public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		return List.of();
	}
}
