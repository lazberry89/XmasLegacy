package org.lazberry.xmaslegacy.balance;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BalanceTest {
	@AfterEach
	void defaultsAgain() {
		Balance.load(new YamlConfiguration());
	}

	@Test
	void aReloadCountsAtOnceAndFillsInWhatIsMissing() {
		var price = Balance.of("test.price", 100);
		var file = new YamlConfiguration();
		file.set("test.price", 250);
		assertEquals(List.of(), Balance.load(file));
		assertEquals(250, price.getAsInt());
		assertEquals(0.2, file.getDouble("frozen.wraith-shard-chance"));
		assertEquals(250, Balance.of("test.price", 100).getAsInt());
	}

	@Test
	void unusableValuesKeepTheDefaultAndAreNamed() {
		var price = Balance.of("test.price", 100);
		for (Object bad : new Object[]{-5, "천원", Double.NaN}) {
			var file = new YamlConfiguration();
			file.set("test.price", bad);
			assertEquals(List.of("test.price"), Balance.load(file));
			assertEquals(100, price.getAsInt());
			assertEquals(bad, file.get("test.price")); // what was typed stays for its writer to see
		}
	}

	@Test
	void aRangeTheWrongWayRoundDoesNotFail() {
		assertEquals(9, Balance.Range.of("test.wrong", 9, 3).roll());
		for (int i = 0; i < 50; i++) {
			int rolled = Balance.Range.of("test.right", 3, 5).roll();
			assertTrue(rolled >= 3 && rolled <= 5);
		}
	}
}
