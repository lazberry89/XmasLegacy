package org.lazberry.xmaslegacy.enchant.transcend;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;
import org.lazberry.xmaslegacy.enchant.transcend.TranscendRules.Pick;

import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TranscendRulesTest {
	@Test
	void everyKindIsOfferedItsThreeOptions() {
		for (var kind : TranscendOption.Kind.values()) {
			var offers = TranscendRules.roll(kind, new Random(1));
			assertEquals(3, offers.stream().map(Pick::option).distinct().count());
			assertTrue(offers.stream().allMatch(p -> p.option().kind == kind));
		}
	}

	@Test
	void picksSurviveStorage() {
		var picks = List.of(new Pick(TranscendOption.DAMAGE, TranscendGrade.RARE), new Pick(TranscendOption.DAMAGE, TranscendGrade.COMMON), new Pick(TranscendOption.MOB_DAMAGE, TranscendGrade.ADVANCED));
		assertEquals(picks, TranscendRules.read(TranscendRules.write(picks)));
		assertEquals(3.5, TranscendRules.total(picks, TranscendOption.DAMAGE), 1e-9);
		assertEquals(List.of(), TranscendRules.read(null));
		assertEquals(1, TranscendRules.read("GONE.RARE,DAMAGE,DAMAGE.RARE").size());
	}

	@Test
	void gradesFollowTheirWeights() {
		var random = new Random(7);
		long rare = IntStream.range(0, 100_000).filter(i -> TranscendGrade.roll(random) == TranscendGrade.RARE).count();
		assertEquals(5_000, rare, 400);
	}

	@Test
	void aWholePieceTakes24Stones() {
		assertEquals(24, IntStream.range(0, TranscendRules.MAX_STAGE).map(TranscendRules::cost).sum());
	}

	@Test
	void starsTurnOneByOne() {
		for (int stage = 0; stage <= 10; stage++) {
			String stars = TranscendRules.stars(stage);
			assertEquals(10, stars.chars().filter(c -> c == '★').count());
			assertEquals(stage, stars.chars().filter(c -> c == '#').count());
		}
		assertTrue(TranscendRules.status(9).contains("(9/10)"));
		assertEquals("완전 초월", TranscendRules.status(10).replaceAll("&#[0-9A-F]{6}|&l", ""));
	}

	@Test
	void amountsReadWell() {
		assertEquals("공격력 +1.5%", TranscendRules.describe(TranscendOption.DAMAGE, 1.5));
		assertEquals("최대 체력 +10", TranscendRules.describe(TranscendOption.HEALTH, 10));
		assertEquals("받는 피해 -0.9%", TranscendRules.describe(TranscendOption.REDUCTION, 0.3 + 0.3 + 0.3));
	}

	@Test
	void axesAreWeaponsAndPickaxesAreTools() {
		assertEquals(TranscendOption.Kind.WEAPON, TranscendOption.Kind.of(Material.NETHERITE_AXE));
		assertEquals(TranscendOption.Kind.TOOL, TranscendOption.Kind.of(Material.NETHERITE_PICKAXE));
		assertNull(TranscendOption.Kind.of(Material.ECHO_SHARD));
	}

	@Test
	void everySlotOfABarPicksItsOption() {
		for (int slot : new int[]{TranscendInterface.GEAR, TranscendInterface.STONE, 0, 10, 20, -999, 27, 30}) assertEquals(-1, TranscendInterface.option(slot));
		assertEquals(0, TranscendInterface.option(3));
		assertEquals(1, TranscendInterface.option(17));
		assertEquals(2, TranscendInterface.option(21));
	}

	/** The window leaves a name out silently when its picture is missing. */
	@Test
	void everyOptionAndGradeHasItsPicture() {
		var art = java.nio.file.Path.of("../XmasResourcePack/oraxen/pack/textures/xmaslegacy/transcend");
		for (var option : TranscendOption.values()) assertTrue(java.nio.file.Files.exists(art.resolve("transcend_name_" + option.name().toLowerCase() + "_1.png")), option.name());
		for (var grade : TranscendGrade.values()) assertTrue(java.nio.file.Files.exists(art.resolve("transcend_grade_" + grade.name().toLowerCase() + "_1.png")), grade.name());
		for (int bar = 0; bar < 3; bar++) assertTrue(java.nio.file.Files.exists(art.resolve("../../../assets/xmaslegacy/items/transcend_beam_" + bar + ".json")), "beam " + bar);
		for (int stage = 0; stage <= TranscendRules.MAX_STAGE; stage++) assertTrue(java.nio.file.Files.exists(art.resolve("../../../assets/xmaslegacy/items/transcend_ring_" + stage + ".json")), "ring " + stage);
	}

	@Test
	void smallBonusesAverageOut() {
		var random = new Random(3);
		double average = IntStream.range(0, 100_000).map(i -> TranscendListener.roundRandomly(1.05, random)).average().orElseThrow();
		assertEquals(1.05, average, 0.01);
	}
}
