package org.lazberry.xmaslegacy.enchant.listener.xmaslegacy;

import org.bukkit.entity.HumanEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.enchantment.PrepareItemEnchantEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.ItemStack;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.enchant.EnchantManager;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.utils.ColorUtils;

/**
 * Enhanced gear takes no enchantments: players pick raw stats (enhancement) or special effects (enchantments),
 * never both. The other half, enchanted gear not starting enhancement, is in EnchantifyEffectManager.
 */
@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class EnhancedEnchantBlockListener implements Listener {
	private final EnchantManager ecm;

	@Inject
	public EnhancedEnchantBlockListener(EnchantManager ecm) {
		this.ecm = ecm;
	}

	@EventHandler(priority = EventPriority.HIGHEST)
	public void onTable(PrepareItemEnchantEvent e) {
		if (!ecm.isEnchantable(e.getItem())) return;
		e.setCancelled(true);
		tell(e.getEnchanter());
	}

	/** Backstop for offers shown before the item was enhanced. */
	@EventHandler(priority = EventPriority.HIGHEST)
	public void onTableEnchant(EnchantItemEvent e) {
		if (ecm.isEnchantable(e.getItem())) e.setCancelled(true);
	}

	/** Renaming and plain repair stay allowed; only a result that changes enchantments is removed. */
	@EventHandler(priority = EventPriority.HIGHEST)
	public void onAnvil(PrepareAnvilEvent e) {
		ItemStack first = e.getInventory().getFirstItem();
		ItemStack result = e.getResult();
		if (first == null || result == null || !ecm.isEnchantable(first)) return;
		if (result.getEnchantments().equals(first.getEnchantments())) return;
		e.setResult(null);
		tell(e.getView().getPlayer());
	}

	private static void tell(HumanEntity player) {
		player.sendActionBar(ColorUtils.chat("&c강화된 장비에는 마법부여를 할 수 없어요."));
	}
}
