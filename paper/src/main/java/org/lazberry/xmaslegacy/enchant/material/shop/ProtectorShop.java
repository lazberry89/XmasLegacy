package org.lazberry.xmaslegacy.enchant.material.shop;

import org.lazberry.xmaslegacy.balance.Balance;
import org.lazberry.xmaslegacy.utils.ReadOnlyGui;
import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.enchant.material.EnchantMaterial;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.InventoryHelper;
import org.lazberry.xmaslegacy.utils.ItemBuilder;

public class ProtectorShop implements ReadOnlyGui {
    private final Inventory inv;

    public ProtectorShop() {
        this.inv = Bukkit.createInventory(this, 9, ColorUtils.chat("&#C822FF강&#A731FA화&#853FF5재&#644EF0료 &#216BE6상&#007AE1점"));
        var bg = InventoryHelper.background();
        for (int i = 0; i < inv.getSize(); i++) {
            inv.setItem(i, bg);
        }
    }

    public ItemStack showItemBuilder(ItemStack item, int price) {
        return ItemBuilder.of(XmasLegacy.getInstance(), item)
                .addLore(ColorUtils.chat(""))
                .addLore(ColorUtils.chat(String.format("&7가격: &6%,d$", price)))
                .build();
    }

    public int getPriceBySlot(int slot) {
        return switch (slot) {
            case 1 -> Balance.INFO_BOOK.getAsInt();
            case 4 -> Balance.DOWNGRADE_PROTECTOR.getAsInt();
            case 7 -> Balance.BREAK_PROTECTOR.getAsInt();
            default -> 0;
        };
    }

    @Override
    public @NotNull Inventory getInventory() {
        inv.setItem(1, showItemBuilder(EnchantMaterial.InfoBook(), getPriceBySlot(1)));
        inv.setItem(4, showItemBuilder(EnchantMaterial.DowngradeProtector(), getPriceBySlot(4)));
        inv.setItem(7, showItemBuilder(EnchantMaterial.BreakProtector(), getPriceBySlot(7)));
        return inv;
    }
}
