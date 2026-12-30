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

import java.util.List;

/** One toggle per {@link RegionPermission}, in enum order from slot 0: for every visitor, or for friends only. */
public class RegionPermissionInterface implements ReadOnlyGui {
    public static final int BACK_SLOT = 17;

    private final XmasLegacy plugin = XmasLegacy.getInstance();
    private final Region region;
    private final boolean friends;
    private final Inventory inv;

    public RegionPermissionInterface(Region region, boolean friends) {
        this.region = region;
        this.friends = friends;
        this.inv = Bukkit.createInventory(this, 18, ColorUtils.chat(friends ? "&6&l친구 권한 설정" : "&6&l구역 권한 설정"));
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
        boolean allowed = friends ? region.isFriendAllowed(permission) : region.isAllowed(permission);
        // Blocking friends alone does nothing while every visitor may do it.
        boolean open = friends && !allowed && region.isAllowed(permission);
        return ItemBuilder.of(plugin, permission.getIcon())
                .name(ColorUtils.chat("&6&l" + permission.getDisplayName()))
                .lore(ColorUtils.chat("&7" + permission.getDescription()),
                        ColorUtils.chat(allowed ? "&9&l▶ 허용" : "&7▶ 허용"),
                        ColorUtils.chat(allowed ? "&7▶ 차단" : "&c&l▶ 차단"))
                .addLore(open ? List.of(ColorUtils.chat("&e방문자 권한에서 허용되어 친구도 할 수 있습니다.")) : List.of())
                .hideAllFlags()
                .setGlint(allowed)
                .build();
    }

    public void toggleAt(@NotNull RegionPermission permission) {
        if (friends) region.toggleFriend(permission);
        else region.toggle(permission);
        refresh();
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
