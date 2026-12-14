package org.lazberry.xmaslegacy.shop.showcase;

import org.bukkit.Bukkit;
import org.bukkit.Particle;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.FloodgateUtils;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.KeyUtils;

@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class ShowCaseListener implements Listener {
	private final ShowCaseManager showCaseManager;
	private final UserManager userManager;

	@Inject
	public ShowCaseListener(ShowCaseManager showCaseManager, UserManager userManager) {
		this.showCaseManager = showCaseManager;
		this.userManager = userManager;
	}

	@EventHandler
	public void whenClickInteractionOfPurchase(PlayerInteractEntityEvent event) {
		if (event.getHand() == EquipmentSlot.OFF_HAND) return;
		var player = event.getPlayer();
		if (event.getRightClicked() instanceof Interaction interaction) {
			String value = KeyUtils.get(interaction, ShowCase.key, PersistentDataType.STRING);
			if (value == null) return;
			ShowCase showCase = showCaseManager.findShowCase(value);
			if (showCase == null) InfoUtils.error(player, "존재하지 않는 상품입니다.");
			else if (showCase.getChoices().size() > 1) player.openInventory(new ShowCaseSetInterface(showCase, player.isSneaking()).getInventory());
			else openGoods(player, showCase.getGoods().getName(), player.isSneaking());
		}
	}

	/** {@link org.lazberry.xmaslegacy.utils.ReadOnlyGuiListener} already cancels the click. */
	@EventHandler
	public void whenPickFromSet(InventoryClickEvent event) {
		if (event.getClickedInventory() == null || !(event.getClickedInventory().getHolder() instanceof ShowCaseSetInterface gui)) return;
		if (!(event.getWhoClicked() instanceof Player player)) return;
		var goods = gui.goodsAt(event.getSlot());
		if (goods == null) return;
		// Windows may not be closed or opened while a click is handled.
		Bukkit.getScheduler().runTask(XmasLegacy.getInstance(), () -> {
			if (player.getOpenInventory().getTopInventory().getHolder() != gui) return; // a second click in the same tick
			player.closeInventory();
			openGoods(player, goods.getName(), gui.isSneaking());
		});
	}

	private void openGoods(Player player, String name, boolean sneaking) {
		var loc = player.getLocation();
		// Bedrock keeps click-for-info, sneak-click-to-buy until the Geyser translation of dialogs is checked.
		if (!FloodgateUtils.isFloodgate(player)) {
			ShowCaseDialog.open(player, showCaseManager, userManager, name);
		} else if (sneaking) {
			if (showCaseManager.purchase(player, name)) {
				InfoUtils.info(player, "구매하였습니다!");
				InfoUtils.warn(player, "아이템이 지급되지 않았을 시 가방을 확인해보세요.");
				player.spawnParticle(Particle.HAPPY_VILLAGER, loc, 7, 0.3, 0.3, 0.3, 0.01);
			} else {
				InfoUtils.error(player, "구매에 실패하였습니다. 잔액이 부족하거나 상품이 존재하지 않습니다.");
				player.spawnParticle(Particle.ANGRY_VILLAGER, loc, 3, 0.3, 0.3, 0.3, 0.01);
			}
		} else {
			showCaseManager.sendInfo(player, name);
		}
	}
}
