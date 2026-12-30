package org.lazberry.xmaslegacy.region.command;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.region.RegionManager;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.Perms;
import org.lazberry.xmaslegacy.utils.SubCommand;

/** /구역 (ID) 친구추가|친구삭제 (닉네임): also reaches players who are offline, as long as they have been on this server. */
public class RegionCommandFriend implements SubCommand {
	private final @NotNull RegionManager rm;
	private final boolean adding;

	public RegionCommandFriend(@NotNull RegionManager rm, boolean adding) {
		this.rm = rm;
		this.adding = adding;
	}

	@Override
	public void execute(@NotNull Player player, @NotNull String @NotNull ... args) {
		if (args.length < 3) {
			InfoUtils.error(player, "사용법: /구역 <ID> 친구추가|친구삭제 <닉네임>");
			return;
		}
		var region = rm.getRegion(args[0]);
		if (region == null) {
			InfoUtils.error(player, "아이디가 잘못되었습니다!");
			return;
		}
		if (!Perms.admin(player, "region") && !region.getOwner().equals(player.getUniqueId())) {
			InfoUtils.error(player, "권한이 없습니다!");
			return;
		}
		// Cached only: looking an unknown name up at Mojang would freeze the server.
		var target = Bukkit.getOfflinePlayerIfCached(args[2]);
		if (target == null) InfoUtils.error(player, "야생에 접속한 적이 없는 플레이어입니다.");
		else if (adding) rm.addFriend(player, region, target.getUniqueId());
		else rm.removeFriend(player, region, target.getUniqueId());
	}
}
