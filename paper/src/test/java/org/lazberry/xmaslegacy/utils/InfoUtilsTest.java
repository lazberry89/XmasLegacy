package org.lazberry.xmaslegacy.utils;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InfoUtilsTest {

	/** Entity#getName gives a colored mob name with section codes, which MiniMessage refuses. */
	@Test
	void sectionCodesInNamesAreDropped() {
		assertEquals("+689원 (서리 망령 처치)", plain("&a+689원 &7(§b서리 망령 처치)"));
		assertEquals("서리 망령", plain("§x§4§5§F§7§F§F서리 망령"));
	}

	private static String plain(String message) {
		return PlainTextComponentSerializer.plainText().serialize(InfoUtils.parseMessage(message));
	}
}
