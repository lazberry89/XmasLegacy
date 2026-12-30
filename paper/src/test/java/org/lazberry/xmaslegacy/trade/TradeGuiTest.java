package org.lazberry.xmaslegacy.trade;

import org.junit.jupiter.api.Test;

import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class TradeGuiTest {
	/** What is put in one side is drawn five slots to the right: never on an own slot, a button or the next row. */
	@Test
	void theSidesDoNotOverlap() {
		int[] own = IntStream.range(-1, 54).filter(TradeGui::isOwn).toArray();
		assertEquals(20, own.length);
		for (int slot : own) {
			assertFalse(TradeGui.isOwn(slot + 5));
			assertTrue(slot + 5 < 45 && slot / 9 == (slot + 5) / 9 && (slot + 5) % 9 > 4);
		}
	}
}
