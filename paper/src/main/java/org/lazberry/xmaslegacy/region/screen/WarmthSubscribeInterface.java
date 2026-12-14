package org.lazberry.xmaslegacy.region.screen;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.region.Region;
import org.lazberry.xmaslegacy.temperature.WarmthLevel;
import org.lazberry.xmaslegacy.temperature.WarmthZone;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ItemBuilder;
import org.lazberry.xmaslegacy.utils.ReadOnlyGui;

import java.util.concurrent.TimeUnit;

/** Levels from cheapest to warmest in slots 2..5. */
public class WarmthSubscribeInterface implements ReadOnlyGui {
    public static final int BACK_SLOT = 8;
    private static final WarmthLevel[] ORDER = {WarmthLevel.LOW, WarmthLevel.AVERAGE, WarmthLevel.HIGH, WarmthLevel.WARM};
    private static final int FIRST_LEVEL_SLOT = 2;

    private final XmasLegacy plugin = XmasLegacy.getInstance();
    private final Region region;
    private final Inventory inv;

    public WarmthSubscribeInterface(Region region, @Nullable WarmthZone current) {
        this.region = region;
        this.inv = Bukkit.createInventory(this, 9, ColorUtils.chat("&6&l온기 구독"));
        refresh(current);
    }

    public void refresh(@Nullable WarmthZone current) {
        inv.setItem(0, ItemBuilder.of(plugin, Material.CLOCK)
                .name(ColorUtils.chat("&e&l현재 상태"))
                .lore(ColorUtils.chat(status(current)))
                .build());
        for (int i = 0; i < ORDER.length; i++) inv.setItem(FIRST_LEVEL_SLOT + i, level(ORDER[i], current));
        inv.setItem(BACK_SLOT, ItemBuilder.of(plugin, Material.ARROW)
                .name(ColorUtils.chat("&7&l뒤로 가기"))
                .build());
    }

    private ItemStack level(WarmthLevel level, @Nullable WarmthZone current) {
        boolean same = current != null && current.getLevel() == level;
        long days = TimeUnit.MILLISECONDS.toDays(WarmthLevel.SUBSCRIPTION_MILLIS);
        return ItemBuilder.of(plugin, level.getIcon())
                .name(ColorUtils.chat(level.getDisplayName()))
                .lore(ColorUtils.chat("&7체온 회복: &6+" + level.getAdditionalWarmth()),
                        ColorUtils.chat("&7추가 체력 회복: &6+" + level.getAdditionalRegeneration()),
                        ColorUtils.chat("&7가격: &6" + String.format("%,d", level.getPrice()) + "원 &7/ " + days + "일"),
                        ColorUtils.chat(same ? "&a클릭하면 기간이 " + days + "일 연장됩니다."
                                : current != null ? "&c다른 단계로 바꾸면 남은 기간은 사라집니다." : "&e클릭하여 구독"))
                .setGlint(same)
                .hideAllFlags()
                .build();
    }

    public @Nullable WarmthLevel levelAt(int slot) {
        int i = slot - FIRST_LEVEL_SLOT;
        return i >= 0 && i < ORDER.length ? ORDER[i] : null;
    }

    static String status(@Nullable WarmthZone zone) {
        if (zone == null) return "&7현재 구독: &c없음";
        if (zone.getExpiresAt() <= 0) return "&7현재 구독: " + zone.getLevel().getDisplayName() + " &7(무기한)";
        long left = Math.max(0, zone.getExpiresAt() - System.currentTimeMillis());
        return "&7현재 구독: " + zone.getLevel().getDisplayName() + " &7(남은 기간 "
                + TimeUnit.MILLISECONDS.toDays(left) + "일 " + TimeUnit.MILLISECONDS.toHours(left) % 24 + "시간)";
    }

    public @NotNull Region getRegion() {
        return region;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inv;
    }
}
