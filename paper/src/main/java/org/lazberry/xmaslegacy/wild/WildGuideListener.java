package org.lazberry.xmaslegacy.wild;

import org.bukkit.NamespacedKey;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.join.PlayerDataReadyEvent;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.InventoryHelper;
import org.lazberry.xmaslegacy.utils.KeyUtils;

/**
 * Gives {@link WildGuideBook} on the first visit to the wild. Who has it is kept on the player like the notice room's record:
 * HuskSync saves it together with the inventory, and a server reset clears both.
 */
@Listeners
@Components.Include(type = ServerType.WILD)
public class WildGuideListener implements Listener {
	public static final NamespacedKey GIVEN = KeyUtils.get("wild_guide");

	@EventHandler
	public void onReady(PlayerDataReadyEvent e) {
		var p = e.getPlayer();
		if (p.isDead() || KeyUtils.hasKey(p, GIVEN)) return; // the dead would lose it: next time
		InventoryHelper.giveItemOrKeep(p, WildGuideBook.create());
		KeyUtils.set(p, GIVEN, true);
		InfoUtils.info(p, "크리아 야생 기록을 받았습니다. 야생으로 나가기 전에 읽어 보세요.");
	}
}
