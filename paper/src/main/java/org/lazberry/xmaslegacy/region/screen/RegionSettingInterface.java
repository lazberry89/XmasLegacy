package org.lazberry.xmaslegacy.region.screen;

import org.lazberry.xmaslegacy.utils.ServerUtils;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.region.Region;
import org.lazberry.xmaslegacy.region.RegionPermission;
import org.lazberry.xmaslegacy.temperature.WarmthZone;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ItemBuilder;
import org.lazberry.xmaslegacy.utils.ReadOnlyGui;

import java.util.Arrays;

public class RegionSettingInterface implements ReadOnlyGui {
    public static final int FRIEND_SLOT = 2, PERMISSION_SLOT = 3, FRIEND_PERMISSION_SLOT = 4, WARMTH_SLOT = 5, DELETE_SLOT = 8;

    private final XmasLegacy plugin = XmasLegacy.getInstance();
    private final Region region;
    private final Inventory inv;

    public RegionSettingInterface(Region region, @Nullable WarmthZone warmth) {
        this.region = region;
        OfflinePlayer owner = Bukkit.getOfflinePlayer(region.getOwner());
        this.inv = Bukkit.createInventory(this, 9, ColorUtils.chat("&6&l" + owner.getName()));
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, maker(i, warmth));
    }

    private ItemStack maker(int slot, @Nullable WarmthZone warmth) {
        return switch (slot) {
            case 0 -> ItemBuilder.of(plugin, Material.BEACON)
                    .name(ColorUtils.chat("&b&l" + region.getKey()))
                    .lore(ColorUtils.chat("&7구역이 정상적으로 작동중입니다."))
                    .build();
            case 1, 7 -> ItemBuilder.of(plugin, Material.GRAY_STAINED_GLASS_PANE)
                    .name(ColorUtils.chat(""))
                    .hideAllFlags()
                    .build();
            case PERMISSION_SLOT -> {
                long allowed = Arrays.stream(RegionPermission.values()).filter(region::isAllowed).count();
                yield ItemBuilder.of(plugin, Material.TRIPWIRE_HOOK)
                        .name(ColorUtils.chat("&6&l방문자 권한 설정"))
                        .lore(ColorUtils.chat("&7방문자가 구역에서 할 수 있는 일을 정합니다."),
                                ColorUtils.chat("&7허용됨: &a" + allowed + "&7/" + RegionPermission.values().length),
                                ColorUtils.chat("&e클릭하여 열기"))
                        .hideAllFlags()
                        .build();
            }
            case FRIEND_SLOT -> ItemBuilder.of(plugin, Material.PLAYER_HEAD)
                    .name(ColorUtils.chat("&6&l친구 관리"))
                    .lore(ColorUtils.chat("&7이 구역의 친구를 추가하거나 삭제합니다."),
                            ColorUtils.chat("&7친구: &a" + region.getFriends().size() + "&7/" + Region.MAX_FRIENDS),
                            ColorUtils.chat("&e클릭하여 열기"))
                    .hideAllFlags()
                    .build();
            case FRIEND_PERMISSION_SLOT -> {
                long allowed = Arrays.stream(RegionPermission.values()).filter(region::isFriendAllowed).count();
                yield ItemBuilder.of(plugin, Material.NAME_TAG)
                        .name(ColorUtils.chat("&6&l친구 권한 설정"))
                        .lore(ColorUtils.chat("&7친구가 구역에서 할 수 있는 일을 따로 정합니다."),
                                ColorUtils.chat("&7허용됨: &a" + allowed + "&7/" + RegionPermission.values().length),
                                ColorUtils.chat("&e클릭하여 열기"))
                        .hideAllFlags()
                        .build();
            }
            // No cold on wild, so nothing to subscribe to there.
            case WARMTH_SLOT -> ServerUtils.is(ServerType.WILD) ? new ItemStack(Material.AIR) : ItemBuilder.of(plugin, Material.CAMPFIRE)
                    .name(ColorUtils.chat("&6&l온기 구독"))
                    .lore(ColorUtils.chat("&7구역을 온기 구역으로 만들어 체온과 체력을 회복시킵니다."),
                            ColorUtils.chat(WarmthSubscribeInterface.status(warmth)),
                            ColorUtils.chat("&e클릭하여 열기"))
                    .setGlint(warmth != null)
                    .hideAllFlags()
                    .build();
            case DELETE_SLOT -> ItemBuilder.of(plugin, Material.BARRIER)
                    .name(ColorUtils.chat("&4&l구역 삭제하기"))
                    .lore(ColorUtils.chat("&7클릭시 재확인 후 구역을 삭제합니다."),
                            ColorUtils.chat("&7별도의 배상금 혹은 보상은 존재하지 않습니다"))
                    .hideAllFlags().build();
            default -> new ItemStack(Material.AIR);
        };
    }

    public @NotNull Region getRegion() {
        return this.region;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return this.inv;
    }
}
