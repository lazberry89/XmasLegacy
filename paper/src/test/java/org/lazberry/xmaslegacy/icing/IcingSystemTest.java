package org.lazberry.xmaslegacy.icing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class IcingSystemTest {
	@Test
	void drainsInTheMistAndRecoversOutside() {
		assertEquals(99, IcingSystem.nextState(100, true, false));
		assertEquals(0, IcingSystem.nextState(0, true, false));
		assertEquals(98, IcingSystem.nextState(100, true, true));
		assertEquals(0, IcingSystem.nextState(1, true, true));
		assertEquals(55, IcingSystem.nextState(50, false, false));
		assertEquals(100, IcingSystem.nextState(97, false, false));
		assertEquals(100, IcingSystem.nextState(100, false, false));
	}
}
