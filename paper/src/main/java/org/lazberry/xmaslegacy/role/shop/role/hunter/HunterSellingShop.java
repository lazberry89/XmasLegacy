package org.lazberry.xmaslegacy.role.shop.role.hunter;

import org.lazberry.xmaslegacy.utils.ReadOnlyGui;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.role.shop.role.RoleShop;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.InventoryHelper;

import java.util.Objects;

public class HunterSellingShop extends RoleShop implements ReadOnlyGui {
    private final Inventory inv;

    public HunterSellingShop() {
        this.inv = Bukkit.createInventory(this, 36, ColorUtils.chat("전리품 판매"));

        var bg = InventoryHelper.background();
        for (int i = 0; i < inv.getSize(); i++) {
            inv.setItem(i, bg);
        }
        //00 01 02 03 04 05 06 07 08
        //09 10 11 12 13 14 15 16 17
        //18 19 20 21 22 23 24 25 26
        this.inv.setItem(0, InventoryHelper.back());
        goods(10, Material.ROTTEN_FLESH, 150);
        goods(11, Material.BONE, 270);
        goods(12, Material.ARROW, 270);
        goods(13, Material.STRING, 300);
        goods(14, Material.SPIDER_EYE, 300);
        goods(15, Material.GUNPOWDER, 345);
        goods(16, Material.SLIME_BALL, 480);

        goods(19, Material.PHANTOM_MEMBRANE, 825);
        goods(20, Material.ENDER_PEARL, 930);
        goods(21, Material.MAGMA_CREAM, 1290);
        goods(22, Material.WITHER_SKELETON_SKULL, 13200);
        goods(23, Material.BLAZE_ROD, 2250);
        goods(24, Material.GHAST_TEAR, 4500);
        goods(25, Material.PRISMARINE_SHARD, 675);
    }

    public boolean hasItem(int slot) {
        return !Objects.equals(inv.getItem(slot), null);
    }

    @Override
    public @NotNull Inventory getInventory() {
        drawGoods(inv);
        return inv;
    }

	@Override
	protected org.lazberry.xmaslegacy.roles.ServerRoles role() {
		return org.lazberry.xmaslegacy.roles.ServerRoles.HUNTER;
	}
}
