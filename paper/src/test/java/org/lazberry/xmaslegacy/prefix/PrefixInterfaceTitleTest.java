package org.lazberry.xmaslegacy.prefix;

import org.junit.jupiter.api.Test;

import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class PrefixInterfaceTitleTest {
	private static final Pattern SHIFT = Pattern.compile("<shift:(-?\\d+)>|<glyph:(\\w+)>");

	/** Walks the title like the client: shifts move the cursor, a glyph draws at the cursor and advances width + 1. */
	private static int[] walk(String title, String... expectGlyphAt) {
		var m = SHIFT.matcher(title);
		int x = 8, i = 0; // the title starts at window x 8
		int[] drawn = new int[expectGlyphAt.length];
		while (m.find()) {
			if (m.group(1) != null) { x += Integer.parseInt(m.group(1)); continue; }
			drawn[i++] = x;
			x += (m.group(2).equals("paged_menu") ? 169 : 18) + 1; // client width: up to the last opaque column
		}
		assertEquals(expectGlyphAt.length, i);
		return new int[]{x, drawn.length > 0 ? drawn[0] : -1, drawn.length > 1 ? drawn[1] : -1, drawn.length > 2 ? drawn[2] : -1};
	}

	@Test
	void pagedTitlePutsButtonsOnSlots45And53AndTextBackAtTheStart() {
		int[] r = walk(PrefixInterface.title(true), "paged_menu", "cosmetics_prev", "cosmetics_next");
		assertEquals(8, r[0]);
		assertEquals(0, r[1]);
		assertEquals(7, r[2]); // slot 45 frame
		assertEquals(7 + 8 * 18, r[3]); // slot 53 frame
	}

	@Test
	void singlePageTitleHasNoButtons() {
		int[] r = walk(PrefixInterface.title(false), "paged_menu");
		assertEquals(8, r[0]);
		assertEquals(0, r[1]);
		assertFalse(PrefixInterface.title(false).contains("cosmetics_"));
	}
}
