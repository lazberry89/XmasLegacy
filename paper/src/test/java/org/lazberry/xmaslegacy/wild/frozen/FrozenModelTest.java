package org.lazberry.xmaslegacy.wild.frozen;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** BetterModel ignores an unknown animation name in silence, and the code counts on these lengths. */
class FrozenModelTest {
	@Test
	void modelsHaveTheAnimationsTheCodePlays() throws IOException {
		assertEquals(Map.of("idle", 60, "walk", 40, "attack", 26, "shed", FrozenMob.CHANGE), ticks("frozen"));
		assertEquals(Map.of("idle", 60, "walk", 40, "attack", 26, "emerge", FrozenMob.CHANGE, "death", 46), ticks("frozen_ice"));
	}

	private static Map<String, Integer> ticks(String model) throws IOException {
		Path dir = Path.of("design/mobs/frozen");
		if (!Files.exists(dir)) dir = Path.of("..").resolve(dir); // gradle runs tests from the module folder
		Map<String, Integer> ticks = new HashMap<>();
		for (var a : JsonParser.parseString(Files.readString(dir.resolve(model + ".bbmodel"))).getAsJsonObject().getAsJsonArray("animations"))
			ticks.put(a.getAsJsonObject().get("name").getAsString(), (int) Math.round(a.getAsJsonObject().get("length").getAsDouble() * 20));
		return ticks;
	}
}
