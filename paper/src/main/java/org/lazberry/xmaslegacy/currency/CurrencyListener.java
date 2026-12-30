package org.lazberry.xmaslegacy.currency;

import org.lazberry.xmaslegacy.advancement.Advancements;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.lazberry.xmaslegacy.EconomyManager;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.utils.InfoUtils;

import java.util.UUID;

@Components.Exclude(type = ServerType.LOBBY)
public class CurrencyListener implements Listener {
	private final EconomyManager economyManager;

	@Inject
	public CurrencyListener(EconomyManager economyManager) {
		this.economyManager = economyManager;
	}

	@EventHandler
	public void rightClickWithCurrency(PlayerInteractEvent event) {
		Player player = event.getPlayer();
		UUID uuid = player.getUniqueId();
		if (event.getAction().isRightClick()) {
			ItemStack item = player.getInventory().getItemInMainHand();
			if (item.getType().isAir()) return;
			if (CurrencyManager.isMoney(item)) {
				long amount = CurrencyManager.worth(item);
				if (!economyManager.deposit(uuid, amount)) { // keep the item: nothing was paid
					InfoUtils.error(player, "유저 정보가 로드되지 않아 입금할 수 없습니다.");
					return;
				}
				InfoUtils.info(player, "현금 &6{}원&f이 입금되었습니다.", String.format("%,d", amount));
				item.setAmount(0);
				Advancements.grant(player, "earn_money");
			}
		}
	}
}
