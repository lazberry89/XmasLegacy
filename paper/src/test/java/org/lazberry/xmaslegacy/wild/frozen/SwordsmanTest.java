package org.lazberry.xmaslegacy.wild.frozen;

import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SwordsmanTest {
	@Test
	void modelsHaveTheAnimationsTheCodePlays() throws IOException {
		Map<String, Integer> moves = new HashMap<>(Map.of("attack_1", SwordsmanFight.CUT_LASTS[0], "attack_2", SwordsmanFight.CUT_LASTS[1], "whirl", SwordsmanFight.WHIRL_LASTS,
				"wave_1", SwordsmanFight.WAVE_LASTS[0], "wave_2", SwordsmanFight.WAVE_LASTS[1], "wave_3", SwordsmanFight.WAVE_LASTS[2], "draw", SwordsmanFight.DRAW_LASTS));
		for (String move : Map.copyOf(moves).keySet()) moves.put(move + "_frost", moves.get(move));
		moves.putAll(Map.of("idle", 80, "walk", 28, "change", SwordsmanFight.CHANGE, "vanish", SwordsmanFight.VANISH, "ambush", SwordsmanFight.AMBUSH, "deflect", SwordsmanFight.DEFLECT,
				"death", SwordsmanFight.DEATH, "aura_frost", 40));
		moves.put("arrive", SwordsmanFight.ARRIVE);
		for (SwordEnergy.Hue hue : SwordEnergy.Hue.values()) for (int level = 1; level <= 3; level++) moves.put("aura_" + hue.name().toLowerCase() + "_" + level, 40);
		assertEquals(moves, FrozenModelTest.ticks("frost_swordsman", FrozenModel.SWORDSMAN));
		assertEquals(Map.of("drag", 152), FrozenModelTest.ticks("frost_swordsman", FrozenModel.GRAVE));
		for (String ring : new String[]{FrozenModel.RING, FrozenModel.RING_FROST}) assertEquals(Map.of("burst", 14), FrozenModelTest.ticks("frost_swordsman", ring));
		for (String wave : new String[]{FrozenModel.WAVE, FrozenModel.WAVE_FROST}) assertEquals(Map.of("fly_1", 8, "fly_2", 8, "fly_3", 8), FrozenModelTest.ticks("frost_swordsman", wave));
	}

	@Test
	void energyFillsWithBlowsGivenAndTaken() {
		SwordEnergy energy = new SwordEnergy(new Random(1));
		assertEquals(1, energy.level());
		for (int i = 0; i < 40; i++) energy.taken(100 + i % 10); // four players at once within half a second
		assertEquals(1, energy.level());
		for (int i = 0; i < 2; i++) energy.taken(110 + i * 10);
		assertEquals(2, energy.level());
		for (int i = 0; i < 2; i++) energy.given();
		assertTrue(energy.isFull());
		assertEquals(3, energy.level());
		for (int i = 0; i < 200; i++) {
			var before = energy.hue();
			energy.spend();
			assertNotEquals(before, energy.hue());
			assertFalse(energy.isFull());
			before = energy.hue();
			energy.link(i % 2 == 0);
			assertTrue(energy.isFull() && (i % 2 == 0 || energy.hue() != SwordEnergy.Hue.RED));
		}
		energy.fill(SwordEnergy.Hue.GOLD);
		assertTrue(energy.isFull() && energy.hue() == SwordEnergy.Hue.GOLD);
	}

	@Test
	void crescentIsWideUntilItStands() {
		Vector way = new Vector(0, 0, 1);
		assertTrue(SwordsmanFight.cuts(way, new Vector(2.4, 0, 0.5), false));
		assertFalse(SwordsmanFight.cuts(way, new Vector(2.4, 0, 0.5), true));
		assertTrue(SwordsmanFight.cuts(way, new Vector(0.5, 2.5, 0), true));
		assertFalse(SwordsmanFight.cuts(way, new Vector(0.5, 2.5, 0), false));
		assertFalse(SwordsmanFight.cuts(way, new Vector(0, 0, 3), false));
		assertTrue(SwordsmanFight.cuts(new Vector(0, -0.6, 0.8), new Vector(1, -0.6, 0.8), false)); // sent down at somebody
	}

	/** The table in the design: a +7 party survives a few mistakes on hard. */
	@Test
	void blowsLeaveWhatTheDesignSays() {
		assertEquals(9, FrozenDamageTest.blow(SwordsmanFight.CUT, FrozenDamageTest.HARD, 7), 0.6);
		assertEquals(28, FrozenDamageTest.blow(SwordsmanFight.SKILL, FrozenDamageTest.HARD, 7), 0.6);
		assertEquals(4.4, FrozenDamageTest.blow(SwordsmanFight.CUT, FrozenDamageTest.NORMAL, 7), 0.6);
		assertEquals(13, FrozenDamageTest.blow(SwordsmanFight.SKILL, FrozenDamageTest.NORMAL, 7), 0.6);
		assertEquals(40, FrozenDamageTest.blow(SwordsmanFight.SKILL, FrozenDamageTest.HARD, 6), 0.6);
	}

	/** On hard, with nothing eaten and no Protection: how many skills somebody at full health may walk into, his pressure with each. */
	@Test
	void everyLevelHasToReadHim() {
		int[] levels = {6, 7, 8, 10}, health = {41, 49, 57, 75}, mistakes = {0, 1, 2, 3};
		for (int i = 0; i < levels.length; i++) {
			double max = health[i], left = max;
			int taken = -1;
			while (left > 0) {
				taken++;
				left = SwordsmanFight.after(left, max, SwordsmanFight.PRESSURE) - Math.max(FrozenDamageTest.blow(SwordsmanFight.SKILL, FrozenDamageTest.HARD, levels[i]), max * SwordsmanFight.LEAST_SKILL);
			}
			assertEquals(mistakes[i], taken, "+" + levels[i]);
		}
	}

	@Test
	void whatNobodyEscapesNeverKills() {
		assertEquals(94, SwordsmanFight.after(100, 100, SwordsmanFight.PRESSURE), 1e-9);
		assertEquals(1, SwordsmanFight.after(10, 100, SwordsmanFight.OUTBREAK), 1e-9);
		assertEquals(0.5, SwordsmanFight.after(0.5, 100, SwordsmanFight.OUTBREAK), 1e-9); // nor does it heal
		assertEquals(40, SwordsmanFight.after(40, 100, 0), 1e-9);
	}
}
