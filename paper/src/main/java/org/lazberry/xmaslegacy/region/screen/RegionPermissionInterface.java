package org.lazberry.xmaslegacy.region.screen;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.region.Region;
import org.lazberry.xmaslegacy.region.RegionPermission;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ItemBuilder;
import org.lazberry.xmaslegacy.utils.ReadOnlyGui;

/** One toggle per {@link RegionPermission}, in enum order from slot 0. */
public class RegionPermissionInterface implements ReadOnlyGui {
    public static final int BACK_SLOT = 17;

    private final XmasLegacy plugin = XmasLegacy.getInstance();
    private final Region region;
    private final Inventory inv;

    public RegionPermissionInterface(Region region) {
        this.region = region;
        this.inv = Bukkit.createInventory(this, 18, ColorUtils.chat("&6&l구역 권한 설정"));
        refresh();
    }

    public void refresh() {
        var values = RegionPermission.values();
        for (int i = 0; i < values.length; i++) inv.setItem(i, toggle(values[i]));
        inv.setItem(BACK_SLOT, ItemBuilder.of(plugin, Material.ARROW)
                .name(ColorUtils.chat("&7&l뒤로 가기"))
                .build());
    }

    private ItemStack toggle(RegionPermission permission) {
        boolean allowed = region.isAllowed(permission);
        return ItemBuilder.of(plugin, permission.getIcon())
                .name(ColorUtils.chat("&6&l" + permission.getDisplayName()))
                .lore(ColorUtils.chat("&7" + permission.getDescription()),
                        ColorUtils.chat(allowed ? "&9&l▶ 허용" : "&7▶ 허용"),
                        ColorUtils.chat(allowed ? "&7▶ 차단" : "&c&l▶ 차단"))
                .hideAllFlags()
                .setGlint(allowed)
                .build();
    }

    public @Nullable RegionPermission permissionAt(int slot) {
        var values = RegionPermission.values();
        return slot >= 0 && slot < values.length ? values[slot] : null;
    }

    public @NotNull Region getRegion() {
        return region;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inv;
    }
}
