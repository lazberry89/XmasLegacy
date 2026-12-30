package org.lazberry.xmaslegacy.wild.frozen;

import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FrostDragonTest {
	private static final Vector DRAGON = new Vector(0, 64, 0);

	@Test
	void onlyTheShadowOfAPillarSaves() {
		Vector pillar = new Vector(21, 64, 0);
		assertTrue(FrostDragonFight.isCovered(DRAGON, new Vector(25, 66, 1), pillar));
		assertFalse(FrostDragonFight.isCovered(DRAGON, new Vector(17, 64, 0), pillar)); // in front of it
		assertFalse(FrostDragonFight.isCovered(DRAGON, new Vector(25, 64, 6), pillar)); // beside it
		assertFalse(FrostDragonFight.isCovered(DRAGON, new Vector(35, 64, 0), pillar)); // too far behind it
		assertFalse(FrostDragonFight.isCovered(DRAGON, new Vector(-25, 64, 0), pillar)); // on the other side
	}

	@Test
	void diveTouchesTheGroundAtItsTargetOnly() {
		assertEquals(95, FrostDragonFight.height(0, 70, 95, 60), 1e-9);
		assertEquals(60, FrostDragonFight.height(70, 70, 95, 60), 1e-9);
		assertTrue(FrostDragonFight.height(100, 70, 95, 60) > 65);
	}

	@Test
	void divesBetweenThePillars() {
		assertFalse(FrostDragonFight.isFree(new Vector(72, 90, 0), DRAGON)); // a pillar stands at 42, 0
		double between = Math.toRadians(18);
		assertTrue(FrostDragonFight.isFree(new Vector(72 * Math.cos(between), 90, 72 * Math.sin(between)), DRAGON));
	}

	@Test
	void breathSweepsFromLeftToRightAndLeavesTheFeetAlone() {
		assertTrue(FrostDragonFight.sweep(36) < 0 && FrostDragonFight.sweep(80) > 0);
		assertTrue(FrostDragonFight.inBreath(new Vector(0, 0, 20), 0)); // yaw 0 looks along +z
		assertFalse(FrostDragonFight.inBreath(new Vector(0, 0, 5), 0));
		assertFalse(FrostDragonFight.inBreath(new Vector(10, 0, 18), 0));
	}

	@Test
	void turnsTheShortWay() {
		assertEquals(181, FrostDragonFight.turned(179, -170, 2), 1e-3);
		assertEquals(-181, FrostDragonFight.turned(-179, 170, 2), 1e-3);
	}
}
