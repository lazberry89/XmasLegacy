package org.lazberry.xmaslegacy.catalog;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Oraxen item id per catalog slot (null = empty), in the order the window art draws them. */
final class CatalogDefaults {
	/** Same order as CROPS in design/catalog/catalog_farm.py. */
	private static final List<String> CROPS = List.of("cabbage", "chinese_cabbage", "corn", "pineapple", "eggplant", "hop",
			"garlic", "tomato", "pepper", "grape", "pitaya");

	private CatalogDefaults() {}

	static @NotNull List<String> of(@NotNull CatalogType type) {
		if (type != CatalogType.FARM) return List.of();
		List<String> slots = new ArrayList<>(CROPS);                         // 0~10
		CROPS.forEach(crop -> slots.add(crop + "_golden_star"));             // 11~21
		slots.addAll(Arrays.asList(null, "golden_tomato", "redpacket", "sunflower_bread")); // 22 empty, 23~25
		return slots;
	}
}
