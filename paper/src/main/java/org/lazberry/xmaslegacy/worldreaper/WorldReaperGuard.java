package org.lazberry.xmaslegacy.worldreaper;

import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.entity.Allay;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.utils.ColorUtils;

/** Keeps the world reaper in the player's own inventory: no chests, bags, bundles, item frames or pots. */
@Listeners
@Components.Include(type = {ServerType.MAIN, ServerType.WILD})
public class WorldReaperGuard implements Listener {

	/** With any other window open (chest, bag, ender chest, anvil...) the reaper cannot be moved at all. */
	@EventHandler(priority = EventPriority.LOWEST)
	public void click(InventoryClickEvent e) {
		Player p = (Player) e.getWhoClicked();
		ItemStack current = e.getCurrentItem();
		ItemStack cursor = e.getCursor();
		boolean ownInventory = e.getView().getTopInventory().getType() == InventoryType.CRAFTING;
		boolean blocked;
		if (ownInventory) {
			// Only bundles can take it away here, from either side of the click.
			blocked = WorldReaper.is(current) && isBundle(cursor) || WorldReaper.is(cursor) && isBundle(current);
		} else {
			ItemStack swapped = e.getHotbarButton() >= 0 ? p.getInventory().getItem(e.getHotbarButton())
					: e.getClick() == ClickType.SWAP_OFFHAND ? p.getInventory().getItemInOffHand() : null;
			blocked = WorldReaper.is(current) || WorldReaper.is(cursor) || WorldReaper.is(swapped);
		}
		if (blocked) deny(e, p);
	}

	@EventHandler(priority = EventPriority.LOWEST)
	public void drag(InventoryDragEvent e) {
		int topSize = e.getView().getTopInventory().getSize();
		if (WorldReaper.is(e.getOldCursor()) && e.getRawSlots().stream().anyMatch(slot -> slot < topSize)
				&& e.getView().getTopInventory().getType() != InventoryType.CRAFTING) deny(e, (Player) e.getWhoClicked());
	}

	/** Item frames and allays take the item from the hand. */
	@EventHandler(priority = EventPriority.LOWEST)
	public void entity(PlayerInteractEntityEvent e) {
		if (!(e.getRightClicked() instanceof ItemFrame) && !(e.getRightClicked() instanceof Allay)) return;
		if (WorldReaper.is(e.getPlayer().getInventory().getItem(e.getHand()))) deny(e, e.getPlayer());
	}

	@EventHandler(priority = EventPriority.LOWEST)
	public void armorStand(PlayerArmorStandManipulateEvent e) {
		if (WorldReaper.is(e.getPlayerItem())) deny(e, e.getPlayer());
	}

	/** Decorated pots, shelves and the like from the off hand; the main hand only opens the menu. */
	@EventHandler(priority = EventPriority.LOWEST)
	public void offHand(PlayerInteractEvent e) {
		if (e.getHand() == EquipmentSlot.OFF_HAND && WorldReaper.is(e.getItem())) e.setCancelled(true);
	}

	private static boolean isBundle(@Nullable ItemStack item) {
		return item != null && item.getType().name().endsWith("BUNDLE");
	}

	private static void deny(Cancellable e, Player p) {
		e.setCancelled(true);
		p.sendActionBar(ColorUtils.chat("&c월드리퍼는 다른 곳에 넣을 수 없습니다."));
	}
}
