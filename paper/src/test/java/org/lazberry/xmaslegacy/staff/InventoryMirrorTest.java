package org.lazberry.xmaslegacy.staff;

import org.junit.jupiter.api.Test;

import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class InventoryMirrorTest {
	@Test
	void showsEveryPlayerSlotExactlyOnce() {
		int[] shown = IntStream.range(0, InventoryMirror.SIZE).map(InventoryMirror::realSlot).filter(s -> s >= 0).sorted().toArray();
		assertArrayEquals(IntStream.range(0, InventoryMirror.REAL_SIZE).toArray(), shown);
	}

	@Test
	void armorReadsFromHelmetToBoots() {
		assertEquals(39, InventoryMirror.realSlot(45));
		assertEquals(36, InventoryMirror.realSlot(48));
		assertEquals(40, InventoryMirror.realSlot(50));
		assertEquals(-1, InventoryMirror.realSlot(-999)); // a click outside the window
	}

	@Test
	void changesGoBothWaysAndTheStaffWins() {
		assertEquals("new", InventoryMirror.merge("old", "old", "new")); // the player changed it
		assertNull(InventoryMirror.merge("old", "old", null)); // the player dropped it
		assertEquals("edit", InventoryMirror.merge("old", "edit", "old")); // staff changed it
		assertNull(InventoryMirror.merge("old", null, "old")); // staff took it
		assertNull(InventoryMirror.merge("five", null, "four")); // eaten from in the tick it was taken
	}

	@Test
	void theKeyGoesThroughEveryAction() {
		StaffAction a = StaffAction.INVENTORY;
		for (int i = 0; i < StaffAction.values().length; i++) a = a.next();
		assertEquals(StaffAction.INVENTORY, a);
	}
}
