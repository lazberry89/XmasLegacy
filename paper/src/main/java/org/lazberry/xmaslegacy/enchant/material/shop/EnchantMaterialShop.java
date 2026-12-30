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

import java.util.ArrayList;
import java.util.List;

public class EnchantMaterialShop implements ReadOnlyGui {
    private final List<ItemStack> showItems = new ArrayList<>();
    private final Inventory inv;
    private final XmasLegacy plugin;
    private int currentSlot;

    private record ShopPlan(int amount, Balance.Num discount) {
        public int discountPercent() { return Math.min(100, discount.getAsInt()); }
        public int originalPrice() { return amount * Balance.PRISM.getAsInt(); }
        public int finalPrice() { return (int) ((long) originalPrice() * (100 - discountPercent()) / 100); }
    }

    private static final List<ShopPlan> PLANS = List.of(
            plan(1, 0),
            plan(5, 5),
            plan(10, 10),
            plan(25, 15),
            plan(50, 20),
            plan(75, 25),
            plan(99, 30)
    );

    private static ShopPlan plan(int amount, int discountPercent) {
        return new ShopPlan(amount, Balance.of("enchant-shop.prism.discount-percent." + amount, discountPercent));
    }

    public static List<Balance.Num> discounts() {
        return PLANS.stream().map(ShopPlan::discount).toList();
    }

    public int getAmountBySlot(int slot) {
        var value = PLANS.get(slot - 2);
        return value == null ? 0 : value.amount();
    }

    public int getPriceBySlot(int slot) {
        var value = PLANS.get(slot - 2);
        return value == null ? 0 : value.finalPrice();
    }

    public EnchantMaterialShop(XmasLegacy plugin) {
        showItems.addAll(List.of(makeSpecialShowItem(EnchantMaterial.InfoBook(), plugin),
                makeSpecialShowItem(EnchantMaterial.DowngradeProtector(), plugin),
                makeSpecialShowItem(EnchantMaterial.BreakProtector(), plugin)));
        this.inv = Bukkit.createInventory(this, 9, ColorUtils.chat("&c&l강화재료 상점"));
        this.inv.setItem(0, showItems.getFirst());
        this.inv.setItem(1, InventoryHelper.background());
        this.plugin = plugin;
    }

    private ItemStack makePrismPlanItem(ItemStack baseItem, ShopPlan plan, XmasLegacy plugin) {
        String priceLore = plan.discountPercent() > 0
                ? String.format("&7가격: &8&m%,d원&r &e➔ &a%,d원 &7(%d%% 할인)", plan.originalPrice(), plan.finalPrice(), plan.discountPercent())
                : String.format("&7가격: &a%,d원", plan.finalPrice());

        return ItemBuilder.of(plugin, baseItem)
                .setAmount(plan.amount())
                .lore(
                        ColorUtils.chat("&7수량: &f" + plan.amount() + "개"),
                        ColorUtils.chat(priceLore)
                )
                .build();
    }

    private ItemStack makeSpecialShowItem(ItemStack item, XmasLegacy plugin) {
        return ItemBuilder.of(plugin, item)
                .name(ColorUtils.chat("&#C822FF강&#A731FA화&#853FF5재&#644EF0료 &#216BE6상&#007AE1점"))
                .lore(ColorUtils.chat("&7특수 아이템 상점으로 이동합니다."))
                .setAmount(1)
                .build();
    }

    public ItemStack nextItem() {
        if (showItems.isEmpty()) return null;
        currentSlot = (currentSlot + 1) % showItems.size();
        return showItems.get(currentSlot);
    }

    public void circulateShowItem() {
        this.inv.setItem(0, nextItem());
    }

    @Override
    public @NotNull Inventory getInventory() {
        for (int i = 0; i < PLANS.size(); i++) {
            inv.setItem(i + 2, makePrismPlanItem(EnchantMaterial.PrismFractal(), PLANS.get(i), plugin));
        }
        return inv;
    }
}
