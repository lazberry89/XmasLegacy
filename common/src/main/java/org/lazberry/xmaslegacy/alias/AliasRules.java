package org.lazberry.xmaslegacy.alias;

import org.jetbrains.annotations.Nullable;

import java.util.regex.Pattern;

public final class AliasRules {
	public static final int MAX_LENGTH = 8;
	private static final Pattern VALID = Pattern.compile("^[가-힣a-zA-Z0-9]{2,8}$");

	private AliasRules() {}

	/** @return why the alias is not allowed, or null when it is fine (bad words are checked separately) */
	public static @Nullable String problem(@Nullable String alias) {
		if (alias == null || alias.isBlank()) return "별칭을 입력해주세요.";
		if (alias.length() < 2 || alias.length() > MAX_LENGTH) return "별칭은 2~8자까지 가능합니다.";
		if (!VALID.matcher(alias).matches()) return "별칭은 한글(완성형), 영어, 숫자만 사용할 수 있습니다.";
		return null;
	}
}
