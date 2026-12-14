package org.lazberry.xmaslegacy.shop.showcase;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ShowCaseSetTest {
	@Test
	void addingKeepsTheFirstOnDisplayAndDropsRepeats() {
		assertEquals(List.of("spruce", "oak"), ShowCaseManager.merged(List.of(), List.of("spruce", "oak", "spruce")));
		assertEquals(List.of("spruce", "oak", "birch"), ShowCaseManager.merged(List.of("spruce", "oak"), List.of("oak", "birch")));
	}
}
