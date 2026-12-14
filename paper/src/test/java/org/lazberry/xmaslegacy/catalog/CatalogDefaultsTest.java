package org.lazberry.xmaslegacy.catalog;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.*;

class CatalogDefaultsTest {

	@Test
	void farmSlotsMatchTheWindowArt() {
		var slots = CatalogDefaults.of(CatalogType.FARM);
		assertEquals(26, slots.size());
		assertTrue(slots.size() <= CatalogManager.SIZE);
		assertEquals("cabbage", slots.get(0));
		assertEquals("pitaya", slots.get(10));
		assertEquals("cabbage_golden_star", slots.get(11));
		assertEquals("pitaya_golden_star", slots.get(21));
		assertNull(slots.get(22));
		assertEquals("golden_tomato", slots.get(23));
		assertEquals("redpacket", slots.get(24));
		assertEquals("sunflower_bread", slots.get(25));
	}

	@Test
	void vanillaCatalogsHaveRealItemsWithoutDuplicates() {
		for (CatalogType type : CatalogType.values()) {
			if (type == CatalogType.FARM || type == CatalogType.XMAS) continue;
			var slots = CatalogDefaults.of(type);
			assertEquals(24, slots.size(), type.name());
			assertNull(slots.get(18));
			assertNull(slots.get(20));
			var ids = slots.stream().filter(Objects::nonNull).toList();
			assertEquals(21, new HashSet<>(ids).size(), type.name());
			for (String id : ids) assertNotNull(Material.matchMaterial(id), id);
		}
	}
}
