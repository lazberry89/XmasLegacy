package org.lazberry.xmaslegacy.wild;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WildGuideBookTest {
	private static final int LINES = 13; // Java shows 14
	private static final int LETTERS = 256; // of a page on Bedrock

	private static String plain(Component page) {
		return PlainTextComponentSerializer.plainText().serialize(page);
	}

	@Test
	void everySectionFitsOnItsOwnPage() {
		List<Component> pages = WildGuideBook.pages();
		assertEquals(WildGuideBook.PAGES.size() + 2, pages.size(), "a section ran over to a second page");
		for (Component page : pages) {
			String text = plain(page);
			assertTrue(text.lines().count() <= LINES && text.length() <= LETTERS, text);
		}
	}

	@Test
	void contentsLeadToTheirChapters() {
		List<Component> pages = WildGuideBook.pages();
		List<Component> links = pages.get(1).children().stream().filter(c -> c.clickEvent() != null).toList();
		assertEquals(10, links.size());
		for (Component link : links) {
			assertEquals(ClickEvent.Action.CHANGE_PAGE, link.clickEvent().action());
			String entry = plain(link);
			int number = Integer.parseInt(entry.substring(entry.lastIndexOf(' ') + 1));
			assertEquals(ClickEvent.changePage(number), link.clickEvent());
			String title = entry.substring(0, entry.lastIndexOf(' '));
			assertTrue(plain(pages.get(number - 1)).startsWith(title), entry);
		}
	}
}
