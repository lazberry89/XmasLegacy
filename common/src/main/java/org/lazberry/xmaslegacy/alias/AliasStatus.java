package org.lazberry.xmaslegacy.alias;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum AliasStatus {
	PENDING("&e&l[보류됨]"),
	APPROVED("&a&l[허용됨]"),
	REJECTED("&c&l[거절됨]");

	/** Legacy-colored tag shown in /prefix requests. */
	private final String tag;
}
