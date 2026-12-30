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
import org.lazberry.xmaslegacy.utils.KeyUtils;
import org.lazberry.xmaslegacy.wild.frozen.FrozenHeart;

import java.util.Arrays;

@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class MaterialRecipeListener implements Listener {

	/** 조합대 격자의 PDC 태그를 보고 결과물을 정한다. 맞지 않으면 결과 없음. */
	@EventHandler(priority = EventPriority.HIGHEST)
	public void onPrepareCraft(PrepareItemCraftEvent event) {
		NamespacedKey key = keyOf(event.getRecipe());
		if (key != null && MaterialRecipeManager.BY_TAG.contains(key)) event.getInventory().setResult(resultFor(key, event.getInventory()));
	}

	/** 결과물을 집어갈 때 위조 방지 최종 검증 */
	@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
	public void onCraftItem(CraftItemEvent event) {
		NamespacedKey key = keyOf(event.getRecipe());
		if (key != null && MaterialRecipeManager.BY_TAG.contains(key) && resultFor(key, event.getInventory()) == null) event.setCancelled(true);
	}

	private NamespacedKey keyOf(Recipe recipe) {
		return recipe instanceof Keyed keyed ? keyed.getKey() : null;
	}

	private ItemStack resultFor(NamespacedKey key, CraftingInventory inv) {
		if (key.equals(MaterialRecipeManager.KEY_HEART)) return isHeart(inv.getMatrix()) ? FrozenHeart.heart(1) : null;
		if (key.equals(MaterialRecipeManager.KEY_EYE)) return Arrays.stream(inv.getMatrix()).anyMatch(i -> KeyUtils.hasKey(i, FrozenHeart.POWER_KEY)) ? new ItemStack(Material.ENDER_EYE) : null;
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

	/** 짝수 칸(모서리)은 프리즘 조각, 홀수 칸(동서남북)은 심장 조각, 가운데 다이아몬드는 바닐라 매칭이 이미 보장 */
	private boolean isHeart(ItemStack[] matrix) {
		for (int i = 0; i < 9; i++)
			if (i != 4 && !(i % 2 == 0 ? EnchantMaterial.isMaterial(matrix[i]) : KeyUtils.hasKey(matrix[i], FrozenHeart.SHARD_KEY))) return false;
		return true;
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
