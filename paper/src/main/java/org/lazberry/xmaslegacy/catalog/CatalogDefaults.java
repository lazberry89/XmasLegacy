package org.lazberry.xmaslegacy.catalog;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Item id per catalog slot (null = empty): "minecraft:..." or an Oraxen id.
 * Same order as THEMES in design/catalog/catalog_art.py, which draws the silhouettes.
 * Never reorder: players' progress is stored by slot number.
 */
final class CatalogDefaults {
	private static final List<String> CROPS = List.of("cabbage", "chinese_cabbage", "corn", "pineapple", "eggplant", "hop",
			"garlic", "tomato", "pepper", "grape", "pitaya");

	private CatalogDefaults() {}

	static @NotNull List<String> of(@NotNull CatalogType type) {
		return switch (type) {
			case FARM -> {
				List<String> slots = new ArrayList<>(CROPS);                         // 0~10
				CROPS.forEach(crop -> slots.add(crop + "_golden_star"));             // 11~21
				slots.addAll(Arrays.asList(null, "golden_tomato", "redpacket", "sunflower_bread")); // 22 empty, 23~25
				yield slots;
			}
			case FISH -> vanilla(
					"cod cooked_cod salmon cooked_salmon tropical_fish pufferfish kelp dried_kelp seagrass",
					"sea_pickle lily_pad ink_sac glow_ink_sac prismarine_shard prismarine_crystals turtle_scute turtle_egg nautilus_shell",
					"name_tag saddle heart_of_the_sea");
			case MINE -> vanilla(
					"coal raw_copper copper_ingot raw_iron iron_nugget iron_ingot raw_gold gold_nugget gold_ingot",
					"flint clay_ball redstone lapis_lazuli quartz glowstone_dust amethyst_shard emerald diamond",
					"echo_shard netherite_scrap netherite_ingot");
			case HUNT -> vanilla(
					"rotten_flesh bone arrow string spider_eye gunpowder slime_ball feather leather",
					"rabbit_hide rabbit_foot armadillo_scute phantom_membrane ender_pearl magma_cream blaze_rod breeze_rod ghast_tear",
					"wither_skeleton_skull shulker_shell nether_star");
			case XMAS -> List.of(); // not decided yet: shown as "준비 중"
		};
	}

	/** Rows 1 and 2 full, then three rare ones in the middle of row 3 (21~23). */
	private static List<String> vanilla(String first, String second, String rare) {
		List<String> slots = new ArrayList<>();
		for (String id : (first + " " + second).split(" ")) slots.add("minecraft:" + id);
		slots.addAll(Collections.nCopies(3, null));
		for (String id : rare.split(" ")) slots.add("minecraft:" + id);
		return slots;
	}
}
