package org.lazberry.xmaslegacy.enchant.listener.xmaslegacy;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.Keyed;
import org.bukkit.inventory.Recipe;
import org.bukkit.persistence.PersistentDataType;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.enchant.material.EnchantMaterial;
import org.lazberry.xmaslegacy.enchant.material.MaterialRecipeManager;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;

@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class MaterialRecipeListener implements Listener {

	/** 조합대 격자의 PDC 태그를 보고 결과물을 정한다. 맞지 않으면 결과 없음. */
	@EventHandler(priority = EventPriority.HIGHEST)
	public void onPrepareCraft(PrepareItemCraftEvent event) {
		NamespacedKey key = keyOf(event.getRecipe());
		if (key == null) return;
		if (key.equals(MaterialRecipeManager.KEY_TOTEM) || key.equals(MaterialRecipeManager.KEY_TEN_PERCENT)) {
			event.getInventory().setResult(resultFor(key, event.getInventory()));
		}
	}

	/** 결과물을 집어갈 때 위조 방지 최종 검증 */
	@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
	public void onCraftItem(CraftItemEvent event) {
		NamespacedKey key = keyOf(event.getRecipe());
		if (key == null) return;
		if ((key.equals(MaterialRecipeManager.KEY_TOTEM) || key.equals(MaterialRecipeManager.KEY_TEN_PERCENT))
				&& resultFor(key, event.getInventory()) == null) {
			event.setCancelled(true);
		}
	}

	private NamespacedKey keyOf(Recipe recipe) {
		return recipe instanceof Keyed keyed ? keyed.getKey() : null;
	}

	private ItemStack resultFor(NamespacedKey key, CraftingInventory inv) {
		String tag = commonTag(inv.getMatrix());
		if (tag == null) return null;
		if (key.equals(MaterialRecipeManager.KEY_TOTEM)) {
			return switch (tag) {
				case "essence_enchant" -> EnchantMaterial.TotemOfEnchant();
				case "totem_of_enchant" -> EnchantMaterial.BoosterFivePercent();
				default -> null;
			};
		}
		return tag.equals("booster_five_percent") ? EnchantMaterial.BoosterTenPercent() : null;
	}

	/** 비어있지 않은 칸이 전부 같은 태그면 그 태그, 아니면 null (칸 수·모양은 바닐라 레시피 매칭이 이미 보장) */
	private String commonTag(ItemStack[] matrix) {
		String common = null;
		for (ItemStack item : matrix) {
			if (item == null || item.getType() == Material.AIR) continue;
			if (!item.hasItemMeta()) return null;
			String tag = item.getItemMeta().getPersistentDataContainer().get(EnchantMaterial.key, PersistentDataType.STRING);
			if (tag == null || (common != null && !common.equals(tag))) return null;
			common = tag;
		}
		return common;
	}
}
