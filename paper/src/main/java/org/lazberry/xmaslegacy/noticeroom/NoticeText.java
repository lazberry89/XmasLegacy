package org.lazberry.xmaslegacy.noticeroom;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/** Splits an admin's notice into sentences: commas separate them, {@code \,} is a comma inside one. */
public final class NoticeText {
	private NoticeText() {}

	public static @NotNull List<String> split(@NotNull String text) {
		var lines = new ArrayList<String>();
		var current = new StringBuilder();
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			if (c == '\\' && i + 1 < text.length() && text.charAt(i + 1) == ',') {
				current.append(',');
				i++;
			} else if (c == ',') {
				add(lines, current);
			} else {
				current.append(c);
			}
		}
		add(lines, current);
		return lines;
	}

	private static void add(List<String> lines, StringBuilder current) {
		String line = current.toString().strip();
		if (!line.isEmpty()) lines.add(line);
		current.setLength(0);
	}
}
