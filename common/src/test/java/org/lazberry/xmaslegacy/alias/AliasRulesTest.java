package org.lazberry.xmaslegacy.alias;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AliasRulesTest {
	@Test
	void allowed() {
		for (String ok : new String[]{"라즈베리", "ab", "Rasp99", "가1b2다3e", "12345678"})
			assertNull(AliasRules.problem(ok), ok);
	}

	@Test
	void rejected() {
		for (String bad : new String[]{null, "", "   ", "가", "123456789", "라즈 베리", "ㄱㄴㄷ", "ㅏㅏ", "rasp_b", "★별", "&6색"})
			assertNotNull(AliasRules.problem(bad), String.valueOf(bad));
	}
}
