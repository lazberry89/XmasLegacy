package org.lazberry.xmaslegacy.prefix.commands;

import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Commands;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.prefix.MissionPrefixGui;
import org.lazberry.xmaslegacy.prefix.SqlPrefixRepository;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.Perms;

/** /미션칭호 opens the list of mission prefixes with their conditions and owners. */
@Slf4j
@Commands(command = "미션칭호")
@Components.Exclude(type = ServerType.LOBBY)
public class MissionPrefixCommand implements CommandExecutor {
	private final XmasLegacy plugin;
	private final SqlPrefixRepository repository;

	@Inject
	public MissionPrefixCommand(XmasLegacy plugin, SqlPrefixRepository repository) {
		this.plugin = plugin;
		this.repository = repository;
	}

	@Override
	public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		if (!(sender instanceof Player p)) return true;
		boolean admin = Perms.admin(p, "chat");
		repository.missionHolders().whenComplete((holders, ex) -> Bukkit.getScheduler().runTask(plugin, () -> {
			if (!p.isOnline()) return;
			if (ex != null) {
				log.error("Failed to load mission prefix holders", ex);
				InfoUtils.error(p, "칭호 정보를 불러오지 못했습니다. 잠시 후 다시 시도해주세요.");
				return;
			}
			p.openInventory(new MissionPrefixGui(holders, p.getName(), admin).getInventory());
		}));
		return true;
	}
}
