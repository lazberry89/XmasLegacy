package org.lazberry.xmaslegacy.role.shop;

import org.bukkit.Material;
import org.bukkit.entity.AbstractVillager;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.role.shop.role.RoleShopManager;
import org.lazberry.xmaslegacy.utils.InfoUtils;

/**
 * Nobody trades with villagers or wandering traders: their trades turned cheap goods into emeralds, which the miner shop
 * buys at 8,000$. A villager whose work is that of a job opens that job's shop instead.
 */
@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class VillagerShopListener implements Listener {
	private final RoleShopManager shops;

	@Inject
	public VillagerShopListener(RoleShopManager shops) {
		this.shops = shops;
	}

	@EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true) // after region protection
	public void onTrade(PlayerInteractEntityEvent e) {
		if (!(e.getRightClicked() instanceof AbstractVillager v) || !v.isAdult() || v.hasMetadata("NPC")) return;
		var held = e.getPlayer().getInventory().getItem(e.getHand());
		if (held.getType() == Material.NAME_TAG && held.getItemMeta().hasDisplayName()) return; // a blank tag would open the trades
		e.setCancelled(true);
		if (e.getHand() != EquipmentSlot.HAND) return;
		Inventory shop = v instanceof Villager villager ? shop(villager.getProfession()) : null;
		if (shop == null) InfoUtils.error(e.getPlayer(), "주민과는 거래할 수 없습니다.");
		else e.getPlayer().openInventory(shop);
	}

	private @Nullable Inventory shop(Villager.Profession work) {
		if (work == Villager.Profession.FARMER) return shops.farmer().getSelectionGui().getInventory();
		if (work == Villager.Profession.FISHERMAN) return shops.fisherman().getFishSellingShop().getInventory();
		if (work == Villager.Profession.MASON || work == Villager.Profession.ARMORER) return shops.miner().getMinerSellingShop().getInventory();
		if (work == Villager.Profession.LEATHERWORKER || work == Villager.Profession.BUTCHER || work == Villager.Profession.FLETCHER)
			return shops.hunter().getSellingShop().getInventory();
		return null;
	}
}
