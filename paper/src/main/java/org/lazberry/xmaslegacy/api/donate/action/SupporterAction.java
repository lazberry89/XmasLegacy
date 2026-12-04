package org.lazberry.xmaslegacy.api.donate.action;

import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;
import org.lazberry.xmaslegacy.prefix.MissionPrefix;
import org.lazberry.xmaslegacy.prefix.PrefixHandler;
import org.lazberry.xmaslegacy.prefix.PrefixManager;

/** Web store "supporter": the SUPER RICH prefix, which any number of players can hold. */
@Slf4j
public class SupporterAction extends ProvideAction {
	private final PrefixManager prefixes;

	public SupporterAction(PrefixManager prefixes) {
		this.prefixes = prefixes;
	}

	@Override
	public void grantProduct(Player player) {
		if (player == null || !player.isOnline()) return;
		if (prefixes.has(player, MissionPrefix.SUPER_RICH)) {
			log.info("{} bought supporter again; already has SUPER_RICH.", player.getName());
			return;
		}
		if (!prefixes.add(player, MissionPrefix.SUPER_RICH))
			throw new IllegalStateException("User of " + player.getName() + " is not loaded"); // logged as a failed grant
		PrefixHandler.sendAlertEffect(player, MissionPrefix.SUPER_RICH);
	}
}
