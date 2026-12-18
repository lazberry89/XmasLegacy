package org.lazberry.xmaslegacy.enchant.material;

import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.lazberry.xmaslegacy.framework.InitiatePriority;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Priority;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.utils.KeyUtils;

/**
 * 정수·결정·강화서는 Oraxen 에서 모두 같은 베이스 재질(PAPER)을 쓰므로 모양별로 레시피를 하나만 두고,
 * 실제 결과물은 MaterialRecipeListener 가 격자 안 아이템의 PDC 태그를 보고 정한다.
 */
@Slf4j
@Components.Exclude(type = ServerType.LOBBY)
public class MaterialRecipeManager implements Initiator {

	/** 3x3: 정수 9 → 강화 결정, 결정 9 → 확률 강화서(5%) */
	public static final NamespacedKey KEY_TOTEM = KeyUtils.get("totem_of_enchant");
	/** 2x2: 강화서(5%) 4 → 강화서(10%) */
	public static final NamespacedKey KEY_TEN_PERCENT = KeyUtils.get("booster_ten_percent");

	@Override
	@Priority(InitiatePriority.DELAYED)
	public void init() {
		register(KEY_TOTEM, EnchantMaterial.TotemOfEnchant(),
				choice(EnchantMaterial.EssenceOfEnchant(), EnchantMaterial.TotemOfEnchant()), "SSS", "SSS", "SSS");
		register(KEY_TEN_PERCENT, EnchantMaterial.BoosterTenPercent(),
				choice(EnchantMaterial.BoosterFivePercent()), "SS", "SS");
		log.info("Material recipes registered successfully.");
	}

	@Override
	public void close() {
		Bukkit.removeRecipe(KEY_TOTEM);
		Bukkit.removeRecipe(KEY_TEN_PERCENT);
	}

	private void register(NamespacedKey key, ItemStack result, RecipeChoice choice, String... shape) {
		Bukkit.removeRecipe(key);
		ShapedRecipe recipe = new ShapedRecipe(key, result);
		recipe.shape(shape);
		recipe.setIngredient('S', choice);
		Bukkit.addRecipe(recipe);
	}

	// shortcut: Oraxen 이 없으면 결정 대체 재질이 DIAMOND 라 바닐라 다이아 블록 조합이 막힘, Oraxen 없는 서버가 생기면 분기 추가
	/** 재료 아이템의 실제 베이스 재질로 매칭 (Oraxen 이 없을 때의 대체 재질도 그대로 맞춰짐) */
	private RecipeChoice choice(ItemStack... items) {
		return new RecipeChoice.MaterialChoice(java.util.Arrays.stream(items).map(ItemStack::getType).distinct().toList());
	}
}
