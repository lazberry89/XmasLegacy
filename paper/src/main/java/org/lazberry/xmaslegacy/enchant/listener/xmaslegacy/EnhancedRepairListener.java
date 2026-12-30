package org.lazberry.xmaslegacy.enchant.listener.xmaslegacy;

import org.lazberry.xmaslegacy.balance.Balance;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.Damageable;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.enchant.EnchantManager;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.role.shop.role.RoleShop;

/** Clicking an anvil's repair material onto enhanced gear in the player's own inventory uses one up and repairs less than the anvil would. */
@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class EnhancedRepairListener implements Listener {
	private final EnchantManager ecm;

	@Inject
	public EnhancedRepairListener(EnchantManager ecm) {
		this.ecm = ecm;
	}

	@EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
	public void repair(InventoryClickEvent e) {
		if (e.getClick() != ClickType.LEFT && e.getClick() != ClickType.RIGHT) return;
		if (!(e.getClickedInventory() instanceof PlayerInventory)) return;
		ItemStack gear = e.getCurrentItem();
		ItemStack material = e.getCursor();
		if (gear == null || gear.isEmpty() || material.isEmpty() || !ecm.isEnchantable(gear)) return;
		// Custom items share their material with ordinary ones.
		if (!RoleShop.isPlain(material, material.getType()) ) return;
		boolean netheriteByDiamond = isNetheriteByDiamond(gear.getType(), material.getType());
		if (!netheriteByDiamond && !gear.isRepairableBy(material)) return;
		if (!(gear.getItemMeta() instanceof Damageable meta) || meta.getDamage() <= 0) return;
		Player p = (Player) e.getWhoClicked();
		// A creative client moves the items itself, so both would be duplicated.
		if (p.getGameMode() == GameMode.CREATIVE) return;

		e.setCancelled(true);
		int max = meta.hasMaxDamage() ? meta.getMaxDamage() : gear.getType().getMaxDurability();
		meta.setDamage(damageAfter(meta.getDamage(), max, netheriteByDiamond ? Balance.CLICK_REPAIR_NETHERITE_DIAMOND : Balance.CLICK_REPAIR));
		ItemStack repaired = gear.clone();
		repaired.setItemMeta(meta);
		e.setCurrentItem(repaired);
		e.getView().setCursor(material.getAmount() > 1 ? material.asQuantity(material.getAmount() - 1) : null);
		p.playSound(p, Sound.BLOCK_ANVIL_USE, 0.5f, 1.4f);
	}

	/** The anvil only takes netherite ingots; a diamond works here, for less. */
	static boolean isNetheriteByDiamond(Material gear, Material material) {
		return material == Material.DIAMOND && gear.name().startsWith("NETHERITE_");
	}

	static int damageAfter(int damage, int max, Balance.Num share) {
		return Math.max(0, damage - Math.max(1, (int) (max * share.getAsDouble())));
	}
}
