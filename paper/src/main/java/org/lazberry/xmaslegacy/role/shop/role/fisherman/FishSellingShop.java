package org.lazberry.xmaslegacy.role.shop.role.fisherman;

import org.lazberry.xmaslegacy.utils.ReadOnlyGui;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.role.shop.role.RoleShop;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.InventoryHelper;

public class FishSellingShop extends RoleShop implements ReadOnlyGui {
	private final Inventory inv;

	public FishSellingShop() {
		this.inv = Bukkit.createInventory(this, 9, ColorUtils.chat("어부상점"));
		this.inv.setItem(0, InventoryHelper.back());
		this.inv.setItem(1, InventoryHelper.background());
		goods(2, Material.COD, 1200);
		goods(3, Material.COOKED_COD, 1500);
		goods(4, Material.SALMON, 1900);
		goods(5, Material.COOKED_SALMON, 2400);
		goods(6, Material.TROPICAL_FISH, 3000);
		goods(7, Material.PUFFERFISH, 4200);
		goods(8, Material.NAUTILUS_SHELL, 9600);
	}

	@Override
	public @NotNull Inventory getInventory() {
		drawGoods(inv);
		return inv;
	}

	@Override
	protected org.lazberry.xmaslegacy.roles.ServerRoles role() {
		return org.lazberry.xmaslegacy.roles.ServerRoles.FISHERMAN;
	}
}
