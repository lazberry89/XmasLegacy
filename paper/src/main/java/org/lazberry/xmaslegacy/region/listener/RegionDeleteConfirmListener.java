package org.lazberry.xmaslegacy.region.listener;

import org.lazberry.xmaslegacy.utils.Perms;

import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.lazberry.xmaslegacy.settings.Alert;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.bukkit.inventory.Inventory;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.region.screen.RegionDeleteInterface;
import org.lazberry.xmaslegacy.region.screen.RegionSettingInterface;
import org.lazberry.xmaslegacy.region.RegionManager;
import org.lazberry.xmaslegacy.temperature.WarmthManager;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.ServerType;

@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class RegionDeleteConfirmListener implements Listener {
    private final @NotNull RegionManager rm;
    private final @NotNull WarmthManager wm;

	@Inject
    public RegionDeleteConfirmListener(@NotNull RegionManager rm, @NotNull WarmthManager wm) {
		this.rm = rm;
		this.wm = wm;
    }

    @EventHandler
    public void deleteConfirming(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;

        Inventory inv = e.getClickedInventory();
        if (inv == null) return;

        if (!(inv.getHolder() instanceof RegionDeleteInterface rdi)) return;

        e.setCancelled(true);
        if (!Perms.admin(p, "region") && !rdi.getRegion().getOwner().equals(p.getUniqueId())) {
            p.sendMessage(ColorUtils.chat(Alert.RED + " 권한이 없습니다!"));
            p.closeInventory(InventoryCloseEvent.Reason.PLUGIN);
            return;
        }
        int slot = e.getRawSlot();

        if (slot == 11) {
            var region = rdi.getRegion();
            rm.removeRegion(region);
            p.closeInventory(InventoryCloseEvent.Reason.PLUGIN);
            p.playSound(p, Sound.BLOCK_GLASS_BREAK, 1.0f, 1.4f);
        } else if (slot == 15) {
            p.closeInventory(InventoryCloseEvent.Reason.PLUGIN);
            p.openInventory(new RegionSettingInterface(rdi.getRegion(), wm.getWarmthZone(rdi.getRegion().getKey())).getInventory());
            p.playSound(p, Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
        }
    }
}
