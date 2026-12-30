package org.lazberry.xmaslegacy.region.listener;

import org.lazberry.xmaslegacy.utils.ServerUtils;
import org.lazberry.xmaslegacy.utils.Perms;

import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.lazberry.xmaslegacy.settings.Alert;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.persistence.PersistentDataType;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.EconomyManager;
import org.lazberry.xmaslegacy.prefix.PrefixInterface;
import org.lazberry.xmaslegacy.region.Region;
import org.lazberry.xmaslegacy.region.RegionManager;
import org.lazberry.xmaslegacy.region.screen.RegionFriendInterface;
import org.lazberry.xmaslegacy.region.screen.RegionPermissionInterface;
import org.lazberry.xmaslegacy.region.screen.WarmthSubscribeInterface;
import org.lazberry.xmaslegacy.temperature.WarmthLevel;
import org.lazberry.xmaslegacy.temperature.WarmthManager;
import org.lazberry.xmaslegacy.temperature.WarmthZone;
import org.lazberry.xmaslegacy.region.indicator.RegionDisplayManager;
import org.lazberry.xmaslegacy.region.screen.RegionDeleteDialog;
import org.lazberry.xmaslegacy.region.screen.RegionDeleteInterface;
import org.lazberry.xmaslegacy.utils.FloodgateUtils;
import org.lazberry.xmaslegacy.region.screen.RegionSettingInterface;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.KeyUtils;

import java.util.Objects;

@Listeners
@Components.Include(type = ServerType.WILD)
public class RegionSettingListener implements Listener {
	private final RegionManager regionManager;
	private final WarmthManager warmthManager;
	private final EconomyManager economyManager;

	@Inject
    public RegionSettingListener(RegionManager regionManager, WarmthManager warmthManager, EconomyManager economyManager) {
	    this.regionManager = regionManager;
	    this.warmthManager = warmthManager;
	    this.economyManager = economyManager;
    }

	@EventHandler
	public void clickIndicatorDisplay(PlayerInteractEntityEvent e) {
		if (!(e.getRightClicked() instanceof Interaction interaction)) return;
		var player = e.getPlayer();

		Long value = KeyUtils.get(interaction, RegionDisplayManager.key, PersistentDataType.LONG);
		if (value == null) return;

		var region = regionManager.getRegion(interaction.getWorld(), value);
		if (region == null) {
			InfoUtils.error(player, "연결이 끊긴 인디케이터입니다.");
			interaction.remove();
			return;
		}
		var owner = region.getOwner();
		if (Objects.equals(owner, player.getUniqueId())) {
			openSetting(player, region);
			player.playSound(player, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f);
		} else InfoUtils.error(player, "권한이 없습니다.");
	}

    private WarmthZone warmthOf(Region region) {
        return warmthManager.getWarmthZone(region.getKey());
    }

    private void openSetting(Player p, Region region) {
        p.openInventory(new RegionSettingInterface(region, warmthOf(region)).getInventory());
    }

    /** Owner or admin; anyone else gets the window closed. */
    private boolean mayEdit(Player p, Region region) {
        if (Perms.admin(p, "region") || region.getOwner().equals(p.getUniqueId())) return true;
        p.sendMessage(ColorUtils.chat(Alert.RED + " 권한이 없습니다!"));
        p.closeInventory(InventoryCloseEvent.Reason.PLUGIN);
        return false;
    }

    @EventHandler
    public void settingClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        Inventory inv = e.getClickedInventory();
        if (inv == null) return;
        var holder = inv.getHolder();

        if (holder instanceof RegionSettingInterface rsi) {
            e.setCancelled(true);
            var region = rsi.getRegion();
            if (!mayEdit(p, region)) return;
            switch (e.getRawSlot()) {
                case RegionSettingInterface.PERMISSION_SLOT -> {
                    p.openInventory(new RegionPermissionInterface(region, false).getInventory());
                    p.playSound(p, Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
                }
                case RegionSettingInterface.FRIEND_PERMISSION_SLOT -> {
                    p.openInventory(new RegionPermissionInterface(region, true).getInventory());
                    p.playSound(p, Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
                }
                case RegionSettingInterface.FRIEND_SLOT -> openFriends(p, region, false, 0);
                case RegionSettingInterface.WARMTH_SLOT -> {
                    if (ServerUtils.is(ServerType.WILD)) return;
                    p.openInventory(new WarmthSubscribeInterface(region, warmthOf(region)).getInventory());
                    p.playSound(p, Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
                }
                case RegionSettingInterface.DELETE_SLOT -> {
                    // Bedrock keeps the chest window until the Geyser translation of dialogs is checked.
                    if (FloodgateUtils.isFloodgate(p)) p.openInventory(new RegionDeleteInterface(region).getInventory());
                    else RegionDeleteDialog.open(p, region, regionManager, () -> openSetting(p, region));
                }
                default -> {}
            }
        } else if (holder instanceof RegionPermissionInterface rpi) {
            e.setCancelled(true);
            var region = rpi.getRegion();
            if (!mayEdit(p, region)) return;
            if (e.getRawSlot() == RegionPermissionInterface.BACK_SLOT) {
                openSetting(p, region);
                return;
            }
            var permission = rpi.permissionAt(e.getRawSlot());
            if (permission == null) return;
            rpi.toggleAt(permission);
            regionManager.save();
            p.playSound(p, Sound.BLOCK_TRIPWIRE_CLICK_ON, 1.0f, 1.0f);
        } else if (holder instanceof RegionFriendInterface rfi) {
            e.setCancelled(true);
            if (mayEdit(p, rfi.getRegion())) friendClick(p, rfi, e.getRawSlot());
        } else if (holder instanceof WarmthSubscribeInterface wsi) {
            e.setCancelled(true);
            var region = wsi.getRegion();
            if (!mayEdit(p, region)) return;
            if (e.getRawSlot() == WarmthSubscribeInterface.BACK_SLOT) {
                openSetting(p, region);
                return;
            }
            var level = wsi.levelAt(e.getRawSlot());
            if (level == null) return;
            subscribe(p, region, level);
            wsi.refresh(warmthOf(region));
        }
    }

    private void openFriends(Player p, Region region, boolean adding, int page) {
        p.openInventory(new RegionFriendInterface(p, region, adding, page).getInventory());
        p.playSound(p, Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
    }

    private void friendClick(Player p, RegionFriendInterface window, int slot) {
        var region = window.getRegion();
        boolean adding = window.isAdding();
        if (slot == PrefixInterface.PREV || slot == PrefixInterface.NEXT) {
            // The arrow is only there when there is such a page.
            var arrow = window.getInventory().getItem(slot);
            if (arrow != null && arrow.getType() == Material.ARROW) {
                openFriends(p, region, adding, window.getPage() + (slot == PrefixInterface.PREV ? -1 : 1));
            }
            return;
        }
        if (slot == RegionFriendInterface.BACK_SLOT) {
            if (adding) openFriends(p, region, false, 0);
            else openSetting(p, region);
            return;
        }
        if (slot == RegionFriendInterface.ADD_SLOT && !adding) {
            openFriends(p, region, true, 0);
            return;
        }
        var target = window.playerAt(slot);
        if (target == null) return;
        if (adding) regionManager.addFriend(p, region, target);
        else regionManager.removeFriend(p, region, target);
        openFriends(p, region, false, 0);
    }

    private void subscribe(Player p, Region region, WarmthLevel level) {
        var current = warmthOf(region);
        if (current != null && current.getExpiresAt() <= 0) {
            InfoUtils.error(p, "이미 무기한 온기 구역입니다.");
            return;
        }
        if (region.getWorld() == null) return;
        if (!economyManager.withdraw(p.getUniqueId(), level.getPrice())) {
            InfoUtils.error(p, "잔액이 부족합니다. (필요: {}원)", String.format("%,d", level.getPrice()));
            p.playSound(p, Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }
        warmthManager.subscribe(region.getWorld(), region.getKey(), level, System.currentTimeMillis());
        InfoUtils.info(p, "{}&f 구독 완료! &6{}원&f이 출금되었습니다.",
                level.getDisplayName(), String.format("%,d", level.getPrice()));
        p.playSound(p, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f);
    }
}
