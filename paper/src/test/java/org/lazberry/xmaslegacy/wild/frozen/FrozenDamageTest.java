package org.lazberry.xmaslegacy.wild.frozen;

import org.junit.jupiter.api.Test;
import org.lazberry.xmaslegacy.Constants;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What his blows leave of a full netherite set at +10: 24 armour, 12 toughness, 75 health. */
class FrozenDamageTest {
	static final double EASY = 0.5, NORMAL = 1, HARD = 1.5;

	/** The game's own order: difficulty, then the enhanced armour (ArmorDamageListener), then vanilla's armour. */
	static double blow(double damage, double difficulty, int level) {
		double left = (difficulty == EASY ? damage / 2 + 1 : damage * difficulty) * (1 - cut(level) / 100);
		return left * (1 - Math.clamp(24 - left / (2 + 12 / 4.0), 24 * 0.2, 20) / 25);
	}

	private static double magic(double damage, double difficulty) {
		return damage * difficulty * (1 - cut(10) / 100 * 0.25);
	}

	/** EnchantManager.calculateArmorReduction for all four pieces; the class itself needs a server. */
	private static double cut(int level) {
		return 80 * (Constants.ENCHANT_MULTIPLIERS.get(level - 1) - 1) / 2.5;
	}

	@Test
	void lessThanARowOfHeartsForASwingAndTwoForASlam() {
		for (int level = 7; level <= 10; level++)
			System.out.printf("+%d cut %.0f%% | easy/normal/hard: cut %.0f/%.0f/%.0f slam %.0f/%.0f/%.0f rakes %.0f/%.0f/%.0f%n", level, cut(level),
					blow(FrozenFight.CUT, EASY, level), blow(FrozenFight.CUT, NORMAL, level), blow(FrozenFight.CUT, HARD, level),
					blow(FrozenFight.SLAM, EASY, level), blow(FrozenFight.SLAM, NORMAL, level), blow(FrozenFight.SLAM, HARD, level),
					2 * blow(FrozenFight.RAKE, EASY, level), 2 * blow(FrozenFight.RAKE, NORMAL, level), 2 * blow(FrozenFight.RAKE, HARD, level));
		System.out.printf("magic normal/hard: beam %.1f/%.1f icicle %.1f/%.1f%n", magic(FrozenFight.BEAM, NORMAL), magic(FrozenFight.BEAM, HARD), magic(FrozenFight.ICICLE, NORMAL), magic(FrozenFight.ICICLE, HARD));
		assertEquals(14.5, blow(FrozenFight.CUT, HARD, 10), 0.5);
		assertEquals(14.5, 2 * blow(FrozenFight.RAKE, HARD, 10), 0.5);
		assertEquals(40, blow(FrozenFight.SLAM, HARD, 10), 0.5);
		assertEquals(40, blow(FrozenFight.POUND, HARD, 10), 0.5);
	}

	@Test
	void onlyAShieldHeldUpStopsASlam() {
		assertTrue(FrozenFight.looksUp(-60));
		assertFalse(FrozenFight.looksUp(0));
		assertFalse(FrozenFight.looksUp(60)); // down
	}
}
