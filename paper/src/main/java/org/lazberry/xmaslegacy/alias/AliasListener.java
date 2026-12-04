package org.lazberry.xmaslegacy.alias;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.join.PlayerDataReadyEvent;
import org.lazberry.xmaslegacy.user.User;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.InfoUtils;

@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class AliasListener implements Listener {
	private final AliasManager aliases;
	private final UserManager um;

	@Inject
	public AliasListener(AliasManager aliases, UserManager um) {
		this.aliases = aliases;
		this.um = um;
	}

	@EventHandler
	public void onReady(PlayerDataReadyEvent e) {
		var p = e.getPlayer();
		aliases.load(p);
		User user = um.getUser(p.getUniqueId());
		if (user != null && !user.isAliasSet())
			InfoUtils.info(p, "별칭을 정하면 채팅에 닉네임 대신 표시됩니다. &6/별칭설정 <별칭> &7(한글·영어·숫자 2~8자)");
	}

	@EventHandler
	public void onQuit(PlayerQuitEvent e) {
		aliases.forget(e.getPlayer().getUniqueId());
	}
}
