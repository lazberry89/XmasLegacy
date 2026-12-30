package org.lazberry.xmaslegacy.wild.frozen;

import com.google.gson.JsonParser;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** BetterModel ignores an unknown animation name in silence, and the code counts on these lengths. */
class FrozenModelTest {
	@Test
	void modelsHaveTheAnimationsTheCodePlays() throws IOException {
		assertEquals(withPaces(Map.of("arrive", FrozenFight.RISE, "guard", 80, "icicle", FrozenFight.ICICLE_LASTS, "awaken", FrozenFight.AWAKEN, "idle", 60, "walk", 36,
				"attack", FrozenFight.CUT_LASTS, "slam", FrozenFight.SLAM_LASTS, "beam", FrozenFight.BEAM_LASTS, "shed", FrozenFight.CHANGE)), ticks("frozen_boss"));
		assertEquals(withPaces(Map.of("emerge", FrozenFight.CHANGE, "idle", 60, "walk", 22, "attack", FrozenFight.RAKE_LASTS, "slam", FrozenFight.POUND_LASTS,
				"beam", FrozenFight.BEAM_LASTS, "death", FrozenFight.DEATH)), ticks("frozen_boss_ice"));
		assertEquals(Map.of("spawn", FrozenFight.WARRIOR_RISE, "idle", 52, "walk", 24, "attack", FrozenFight.WARRIOR_ATTACK, "death", FrozenFight.WARRIOR_DEATH), ticks("frozen_warrior"));
		assertEquals(Map.of("spawn", FrozenWraith.RISE, "idle", 60, "walk", 60, "watched", 60, "charge", FrozenWraith.CHARGE, "exposed", FrozenWraith.BARE, "death", 44), ticks("frozen_wraith"));
		assertEquals(Map.of("open", 16, "idle", 120, "close", 8), ticks("frozen_circle"));
		assertEquals(Map.of("fall", 50), ticks("frozen_icicle"));
		assertEquals(Map.of("idle", 16), ticks("frozen_beam"));
		assertEquals(Map.of("rise", FrozenSeal.GROW, "idle", 1200, "fall", FrozenSeal.MELT), ticks("frozen_wall"));
		assertEquals(Map.of("idle", 160, "grow", 28, "shatter", 30), ticks("frost_crystal"));
		assertEquals(Map.ofEntries(Map.entry("fly", 56), Map.entry("glide", 100), Map.entry("dive", 24), Map.entry("idle", 140), Map.entry("land", FrostDragonFight.LAND_LASTS),
				Map.entry("takeoff", FrostDragonFight.TAKEOFF_LASTS), Map.entry("roar", FrostDragonFight.ROAR_LASTS), Map.entry("breath", FrostDragonFight.BREATH_LASTS),
				Map.entry("gust", FrostDragonFight.GUST_LASTS), Map.entry("zero", FrostDragonFight.ZERO_LASTS), Map.entry("death", FrostDragonFight.DEATH_LASTS)), ticks("frost_dragon"));
		assertEquals(Map.of("scatter", FrostDragonFight.DUST_LASTS), ticks("frost_dragon_dust"));
	}

	@Test
	void beamTurnsNoFasterThanAllowed() {
		Vector from = new Vector(0, 0, 1), side = new Vector(1, 0, 0);
		assertEquals(Math.toRadians(2), FrozenFight.toward(from, side, Math.toRadians(2)).angle(from), 1e-4);
		assertEquals(0, FrozenFight.toward(from, side, 4).distance(side), 1e-9);
		assertEquals(0, FrozenFight.toward(from, from, 0.1).distance(from), 1e-9);
	}

	@Test
	void wraithIsSeenOnTheScreenOnly() {
		Vector ahead = new Vector(0, 0, 1);
		assertTrue(FrozenWraith.inView(ahead, new Vector(5, 0, 20)));
		assertFalse(FrozenWraith.inView(ahead, new Vector(20, 0, 5)));
		assertFalse(FrozenWraith.inView(ahead, new Vector(0, 0, -20)));
	}

	@Test
	void icicleFallsWhereTheRunnerWillBe() {
		Vector before = new Vector(5, 0, 5);
		assertEquals(0, FrozenFight.ahead(before, before).length(), 1e-9);
		assertEquals(8.12, FrozenFight.ahead(before, new Vector(7.8, 1, 5)).getX(), 1e-9);
		assertEquals(10, FrozenFight.ahead(before, new Vector(500, 0, 5)).length(), 1e-9);
	}

	private static Map<String, Integer> withPaces(Map<String, Integer> drawn) {
		Map<String, Integer> all = new HashMap<>(drawn);
		for (String move : new String[]{"attack", "slam"}) {
			all.put(move + "_slow", FrozenFight.beat(drawn.get(move), FrozenFight.SLOW));
			all.put(move + "_fast", FrozenFight.beat(drawn.get(move), FrozenFight.FAST));
		}
		return all;
	}

	static Map<String, Integer> ticks(String model) throws IOException {
		return ticks("frozen", model);
	}

	static Map<String, Integer> ticks(String folder, String model) throws IOException {
		Path dir = Path.of("design/mobs", folder);
		if (!Files.exists(dir)) dir = Path.of("..").resolve(dir); // gradle runs tests from the module folder
		Map<String, Integer> ticks = new HashMap<>();
		for (var a : JsonParser.parseString(Files.readString(dir.resolve(model + ".bbmodel"))).getAsJsonObject().getAsJsonArray("animations"))
			ticks.put(a.getAsJsonObject().get("name").getAsString(), (int) Math.round(a.getAsJsonObject().get("length").getAsDouble() * 20));
		return ticks;
	}
}
