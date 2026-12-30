package org.lazberry.xmaslegacy.role.shop.role.miner;

import org.lazberry.xmaslegacy.utils.ReadOnlyGui;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.role.shop.role.RoleShop;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.InventoryHelper;
import org.lazberry.xmaslegacy.utils.ItemBuilder;

import java.util.Objects;

public class MinerSellingShop extends RoleShop implements ReadOnlyGui {
	static final int BUY_BUTTON = 8;

	private final Inventory inv;

	public MinerSellingShop() {
		this.inv = Bukkit.createInventory(this, 36, ColorUtils.chat("광부상점"));

		var bg = InventoryHelper.background();
		for (int i = 0; i < inv.getSize(); i++) {
			inv.setItem(i, bg);
		}
		//10 ~ 16
		//19 ~ 25
		for (int i = 10; i < 17; i++) {
			inv.setItem(i, null);
		}
		for (int i = 19; i < 26; i++) {
			inv.setItem(i, null);
		}
		this.inv.setItem(0, InventoryHelper.back());
		this.inv.setItem(BUY_BUTTON, ItemBuilder.of(XmasLegacy.getInstance(), Material.CHEST)
				.name(ColorUtils.chat("&6&l광물 구매"))
				.lore(ColorUtils.chat("&7석탄, 철, 다이아몬드 같은"), ColorUtils.chat("&7광물을 구매합니다."))
				.hideAllFlags().build());
		goods(10, Material.COBBLESTONE, 2);
		goods(11, Material.COBBLED_DEEPSLATE, 3);
		goods(12, Material.COAL, 130);
		goods(13, Material.REDSTONE, 100);
		goods(14, Material.LAPIS_LAZULI, 100);
		goods(15, Material.QUARTZ, 210);
		goods(16, Material.RAW_IRON, 510);
		goods(19, Material.IRON_INGOT, 640);
		goods(20, Material.RAW_GOLD, 850);
		goods(21, Material.GOLD_INGOT, 1060);
		goods(22, Material.DIAMOND, 4250);
		goods(23, Material.EMERALD, 6800);
		goods(24, Material.NETHERITE_SCRAP, 19000);
		goods(25, Material.NETHERITE_INGOT, 85000);
	}

	@Override
	public @NotNull Inventory getInventory() {
		drawGoods(inv);
		return inv;
	}

	@Override
	protected org.lazberry.xmaslegacy.roles.ServerRoles role() {
		return org.lazberry.xmaslegacy.roles.ServerRoles.MINER;
	}
}
