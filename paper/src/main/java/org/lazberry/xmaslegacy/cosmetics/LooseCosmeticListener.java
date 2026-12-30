package org.lazberry.xmaslegacy.cosmetics;

import org.bukkit.NamespacedKey;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryCreativeEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.utils.KeyUtils;

/**
 * Keeps worn HMCCosmetics cosmetics from becoming real items. They exist only on the client's screen, but in creative
 * mode the client tells the server what is in its slots, which turned a worn hat into an item that dropped on death.
 */
@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class LooseCosmeticListener implements Listener {
	/** HMCCosmetics puts this only on the look it sends to clients, not on the items that unlock a cosmetic. */
	private static final NamespacedKey WORN = new NamespacedKey("hmccosmetics", "cosmetic");

	private static boolean isWorn(@Nullable ItemStack item) {
		return KeyUtils.hasKey(item, WORN);
	}

	@EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
	public void stayUnreal(InventoryCreativeEvent e) {
		if (isWorn(e.getCursor())) e.setCancelled(true);
	}

	/** For the ones already in inventories. Before KnockoutListener and the death box take the drops. */
	@EventHandler(priority = EventPriority.LOWEST)
	public void vanishOnDeath(PlayerDeathEvent e) {
		e.getDrops().removeIf(LooseCosmeticListener::isWorn);
	}
}
