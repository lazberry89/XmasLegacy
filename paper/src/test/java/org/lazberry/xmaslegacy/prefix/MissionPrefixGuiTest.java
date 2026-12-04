package org.lazberry.xmaslegacy.prefix;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MissionPrefixGuiTest {

	@Test
	void hiddenConditionsAreScrambledUntilOwnedOrAdmin() {
		var hidden = MissionPrefix.FROZE_TO_DEATH; // not public, empty description
		assertTrue(MissionPrefixGui.condition(hidden, false, false).startsWith("&7&k"));
		assertFalse(MissionPrefixGui.condition(hidden, true, false).contains("&k"));
		assertFalse(MissionPrefixGui.condition(hidden, false, true).contains("&k"));

		var open = MissionPrefix.VIP;
		assertEquals("&f" + open.getDescription(), MissionPrefixGui.condition(open, false, false));
	}

	/** The resource pack's text shader hides letters whose color starts with red FE. */
	@Test
	void noPrefixColorStartsWithRedFE() {
		for (MissionPrefix prefix : MissionPrefix.values())
			assertFalse(prefix.getPrefix().toUpperCase().contains("&#FE"), prefix.name());
	}
}
