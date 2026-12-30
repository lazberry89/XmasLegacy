package org.lazberry.xmaslegacy.enchant.listener.xmaslegacy;

import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDropItemEvent;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.balance.Balance;
import org.lazberry.xmaslegacy.enchant.EnchantManager;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;

import java.util.Map;

/** Ores mined with a fully enhanced pickaxe drop already smelted; Fortune has been counted by then. */
@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class AutoSmeltListener implements Listener {
	private static final Map<Material, Material> SMELTED = Map.of(
			Material.RAW_IRON, Material.IRON_INGOT,
			Material.RAW_GOLD, Material.GOLD_INGOT,
			Material.RAW_COPPER, Material.COPPER_INGOT,
			Material.ANCIENT_DEBRIS, Material.NETHERITE_SCRAP);

	private final EnchantManager ecm;

	@Inject
	public AutoSmeltListener(EnchantManager ecm) {
		this.ecm = ecm;
	}

	@EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
	public void smelt(BlockDropItemEvent e) {
		if (e.getItems().stream().noneMatch(i -> SMELTED.containsKey(i.getItemStack().getType()))) return;
		var tool = e.getPlayer().getInventory().getItemInMainHand();
		// Silk Touch asks for the block as it is.
		if (!Tag.ITEMS_PICKAXES.isTagged(tool.getType()) || tool.containsEnchantment(Enchantment.SILK_TOUCH)) return;
		Integer level = ecm.getEnchantLevel(tool);
		if (level == null || level < Balance.AUTO_SMELT_LEVEL.getAsInt()) return;
		if (!e.getBlockState().getType().name().endsWith("_ORE") && e.getBlockState().getType() != Material.ANCIENT_DEBRIS) return;
		for (var item : e.getItems()) {
			Material smelted = SMELTED.get(item.getItemStack().getType());
			if (smelted != null) item.setItemStack(item.getItemStack().withType(smelted));
		}
	}
}
