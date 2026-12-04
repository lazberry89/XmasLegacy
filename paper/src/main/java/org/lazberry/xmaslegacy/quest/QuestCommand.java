package org.lazberry.xmaslegacy.quest;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Commands;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.UserHandler;

@Commands(command = "퀘스트")
@Components.Exclude(type = ServerType.LOBBY)
public class QuestCommand implements CommandExecutor {
	private final UserManager um;
	private final QuestManager quests;

	@Inject
	public QuestCommand(UserManager um, QuestManager quests) {
		this.um = um;
		this.quests = quests;
	}

	@Override
	public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		if (!(sender instanceof Player player)) return false;
		var user = um.getUser(player.getUniqueId());
		if (user == null) {
			UserHandler.sendReloadNotice(player);
			return true;
		}
		quests.refresh(player);
		player.openInventory(new QuestGui(user.getQuests()).getInventory());
		return true;
	}
}
