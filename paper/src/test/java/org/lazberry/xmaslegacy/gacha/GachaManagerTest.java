package org.lazberry.xmaslegacy.gacha;

import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class GachaManagerTest {
	private static final Map<GachaGrade, Double> W = Map.of(
			GachaGrade.NORMAL, 50.0, GachaGrade.RARE, 30.0, GachaGrade.MYTHIC, 12.0,
			GachaGrade.LEGENDARY, 6.0, GachaGrade.ULTIMATE, 2.0);

	private static GachaGrade pick(java.util.Collection<GachaGrade> grades, double roll) {
		return GachaManager.pickGrade(grades, W::get, roll);
	}

	@Test
	void rollsFollowGradeWeights() {
		var all = EnumSet.allOf(GachaGrade.class);
		assertEquals(GachaGrade.NORMAL, pick(all, 0.0));
		assertEquals(GachaGrade.NORMAL, pick(all, 0.499));
		assertEquals(GachaGrade.RARE, pick(all, 0.5));
		assertEquals(GachaGrade.MYTHIC, pick(all, 0.85));
		assertEquals(GachaGrade.LEGENDARY, pick(all, 0.93));
		assertEquals(GachaGrade.ULTIMATE, pick(all, 0.99));
		assertEquals(GachaGrade.ULTIMATE, pick(all, 0.9999999));
	}

	@Test
	void gradesWithoutItemsAreSkipped() {
		// Only RARE (30) and ULTIMATE (2): RARE takes 30/32 of the rolls.
		var some = List.of(GachaGrade.ULTIMATE, GachaGrade.RARE);
		assertEquals(GachaGrade.RARE, pick(some, 0.9));
		assertEquals(GachaGrade.ULTIMATE, pick(some, 0.95));
		assertNull(pick(List.of(), 0.5));
	}

	@Test
	void bundleDrawsItsGradeAndBelowWithItsOwnBoosted() {
		assertEquals(0, GachaManager.bundleWeight(GachaGrade.MYTHIC, GachaGrade.LEGENDARY, 6, 1.5));
		assertEquals(0, GachaManager.bundleWeight(GachaGrade.MYTHIC, GachaGrade.ULTIMATE, 2, 1.5));
		assertEquals(18, GachaManager.bundleWeight(GachaGrade.MYTHIC, GachaGrade.MYTHIC, 12, 1.5));
		assertEquals(30, GachaManager.bundleWeight(GachaGrade.MYTHIC, GachaGrade.RARE, 30, 1.5));

		// A legendary chest: 50 + 30 + 12 + 6*1.5 = 101, legendary is the top 9 of it, ultimate never.
		var all = EnumSet.allOf(GachaGrade.class);
		java.util.function.ToDoubleFunction<GachaGrade> chest = g -> GachaManager.bundleWeight(GachaGrade.LEGENDARY, g, W.get(g), 1.5);
		assertEquals(GachaGrade.MYTHIC, GachaManager.pickGrade(all, chest, 91.9 / 101));
		assertEquals(GachaGrade.LEGENDARY, GachaManager.pickGrade(all, chest, 92.1 / 101));
		assertEquals(GachaGrade.LEGENDARY, GachaManager.pickGrade(all, chest, 0.9999999));
	}

	@Test
	void zeroWeightGradeNeverDrawn() {
		var grades = List.of(GachaGrade.NORMAL, GachaGrade.RARE);
		assertEquals(GachaGrade.RARE, GachaManager.pickGrade(grades, g -> g == GachaGrade.NORMAL ? 0 : 1, 0.0));
		assertNull(GachaManager.pickGrade(grades, g -> 0, 0.3));
	}
}
