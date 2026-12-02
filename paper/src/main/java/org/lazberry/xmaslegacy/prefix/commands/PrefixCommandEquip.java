package org.lazberry.xmaslegacy.prefix.commands;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.prefix.PrefixManager;
import org.lazberry.xmaslegacy.utils.SubCommand;

public record PrefixCommandEquip(PrefixManager prefixManager) implements SubCommand {

	@Override
	public void execute(@NotNull Player player, @NotNull String @NotNull ... args) {

	}
}
