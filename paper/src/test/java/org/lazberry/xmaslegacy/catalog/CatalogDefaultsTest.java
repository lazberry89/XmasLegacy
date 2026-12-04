package org.lazberry.xmaslegacy.catalog;

import org.junit.jupiter.api.Test;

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
		assertTrue(CatalogDefaults.of(CatalogType.FISH).isEmpty());
	}
}
