package org.lazberry.xmaslegacy.enchant.material;

import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.Material;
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
import org.lazberry.xmaslegacy.wild.frozen.FrozenHeart;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * 정수·결정·강화서는 Oraxen 에서 모두 같은 베이스 재질(PAPER)을 쓰므로 모양별로 레시피를 하나만 두고,
 * 실제 결과물은 MaterialRecipeListener 가 격자 안 아이템의 PDC 태그를 보고 정한다. ({@link #BY_TAG})
 * 이 레시피는 조합법 책에서 재료가 종이로 보이므로, 책에는 진짜 재료 아이템으로 만든 레시피({@link #BOOK})를 따로 보여 준다.
 * 책 레시피는 재료가 완전히 똑같아야 맞고, 설명이 바뀌기 전에 받은 재료는 태그 레시피가 처리한다.
 */
@Slf4j
@Components.Exclude(type = ServerType.LOBBY)
public class MaterialRecipeManager implements Initiator {

	/** 3x3: 정수 9 → 강화 결정, 결정 9 → 확률 강화서(5%) */
	public static final NamespacedKey KEY_TOTEM = KeyUtils.get("totem_of_enchant");
	/** 2x2: 강화서(5%) 4 → 강화서(10%) */
	public static final NamespacedKey KEY_TEN_PERCENT = KeyUtils.get("booster_ten_percent");
	/** 3x3: 가운데 다이아몬드, 동서남북 심장 조각, 모서리 프리즘 조각 → 얼어붙은 심장 */
	public static final NamespacedKey KEY_HEART = KeyUtils.get("frozen_heart");
	/** 세로 한 줄: 블레이즈 가루, 엔더 진주, 프로즌의 마력 → 엔더의 눈 (바닐라 조합법 대신) */
	public static final NamespacedKey KEY_EYE = KeyUtils.get("ender_eye");
	public static final Set<NamespacedKey> BY_TAG = Set.of(KEY_TOTEM, KEY_TEN_PERCENT, KEY_HEART, KEY_EYE);
	private static final List<NamespacedKey> BOOK = Stream.of("totem_of_enchant", "booster_five_percent", "booster_ten_percent", "frozen_heart", "ender_eye").map(k -> KeyUtils.get("book/" + k)).toList();

	@Override
	@Priority(InitiatePriority.DELAYED)
	public void init() {
		ItemStack essence = EnchantMaterial.EssenceOfEnchant(), totem = EnchantMaterial.TotemOfEnchant();
		ItemStack five = EnchantMaterial.BoosterFivePercent(), ten = EnchantMaterial.BoosterTenPercent();
		ItemStack shard = FrozenHeart.shard(1), prism = EnchantMaterial.PrismFractal(), heart = FrozenHeart.heart(1), power = FrozenHeart.power(1), eye = new ItemStack(Material.ENDER_EYE);
		var diamond = new RecipeChoice.MaterialChoice(Material.DIAMOND);
		var blaze = new RecipeChoice.MaterialChoice(Material.BLAZE_POWDER);
		var pearl = new RecipeChoice.MaterialChoice(Material.ENDER_PEARL);
		String[] nine = {"SSS", "SSS", "SSS"}, four = {"SS", "SS"}, cross = {"PSP", "SDS", "PSP"}, column = {"B", "E", "P"};

		register(KEY_TOTEM, totem, Map.of('S', choice(essence, totem)), nine);
		register(KEY_TEN_PERCENT, ten, Map.of('S', choice(five)), four);
		register(KEY_HEART, heart, Map.of('S', choice(shard), 'P', choice(prism), 'D', diamond), cross);
		Bukkit.removeRecipe(NamespacedKey.minecraft("ender_eye"));
		register(KEY_EYE, eye, Map.of('B', blaze, 'E', pearl, 'P', choice(power)), column);

		register(BOOK.get(0), totem, Map.of('S', new RecipeChoice.ExactChoice(essence)), nine);
		register(BOOK.get(1), five, Map.of('S', new RecipeChoice.ExactChoice(totem)), nine);
		register(BOOK.get(2), ten, Map.of('S', new RecipeChoice.ExactChoice(five)), four);
		register(BOOK.get(3), heart, Map.of('S', new RecipeChoice.ExactChoice(shard), 'P', new RecipeChoice.ExactChoice(prism), 'D', diamond), cross);
		register(BOOK.get(4), eye, Map.of('B', blaze, 'E', pearl, 'P', new RecipeChoice.ExactChoice(power)), column);
		log.info("Material recipes registered successfully.");
	}

	@Override
	public void close() {
		BY_TAG.forEach(Bukkit::removeRecipe);
		BOOK.forEach(Bukkit::removeRecipe);
	}

	private void register(NamespacedKey key, ItemStack result, Map<Character, RecipeChoice> choices, String... shape) {
		Bukkit.removeRecipe(key);
		ShapedRecipe recipe = new ShapedRecipe(key, result);
		recipe.shape(shape);
		choices.forEach(recipe::setIngredient);
		Bukkit.addRecipe(recipe);
	}

	// shortcut: Oraxen 이 없으면 결정 대체 재질이 DIAMOND 라 바닐라 다이아 블록 조합이 막힘, Oraxen 없는 서버가 생기면 분기 추가
	/** 재료 아이템의 실제 베이스 재질로 매칭 (Oraxen 이 없을 때의 대체 재질도 그대로 맞춰짐) */
	private RecipeChoice choice(ItemStack... items) {
		return new RecipeChoice.MaterialChoice(java.util.Arrays.stream(items).map(ItemStack::getType).distinct().toList());
	}
}
