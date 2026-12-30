package org.lazberry.xmaslegacy.casino.shop;

import org.lazberry.xmaslegacy.balance.Balance;
import org.lazberry.xmaslegacy.utils.ReadOnlyGui;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.casino.Casino;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ItemBuilder;

public class CasinoShop implements ReadOnlyGui {
    private final Inventory inv;
    private static final int[] AMOUNTS = {1, 5, 10, 20, 40, 64, 99};
    private final XmasLegacy plugin;

    public CasinoShop(XmasLegacy plugin) {
        this.plugin = plugin;
        this.inv = Bukkit.createInventory(this, 9, ColorUtils.chat("&c&l카지노 상점"));
        this.inv.setItem(0, Casino.entranceTicket());
        this.inv.setItem(1, bg());
    }

    public int getPriceBySlot(int slot) {
        if (slot == 1 || slot < 0 || slot > 8) return 0;
        if (slot == 0) return Balance.CASINO_TICKET.getAsInt();

        return AMOUNTS[slot - 2] * Balance.CASINO_COIN.getAsInt();
    }

    public ItemStack getItemBySlot(int slot) {
        if (slot < 2 || slot > 8) return null;
        return Casino.coin(AMOUNTS[slot - 2]);
    }

    private ItemStack createPlan(int amount, int price) {
        return ItemBuilder.of(plugin, Casino.coin(amount))
                .setLore(ColorUtils.chat("&7가격: " + price + "원"))
                .build();
    }

    private ItemStack bg() {
        return ItemBuilder.of(plugin, Material.GRAY_STAINED_GLASS_PANE)
                .setName(ColorUtils.chat(""))
                .setLore(ColorUtils.chat(""))
                .hideAllFlags()
                .build();
    }

    @Override
    public @NotNull Inventory getInventory() {
        inv.setItem(0, Casino.entranceTicket()); // rebuilt on open so an Oraxen reload shows the current model
        for (int i = 0; i < AMOUNTS.length; i++) inv.setItem(i + 2, createPlan(AMOUNTS[i], getPriceBySlot(i + 2)));
        return inv;
    }
}
