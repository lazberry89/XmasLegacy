package org.lazberry.xmaslegacy.api;

import lombok.Getter;

@Getter
public enum ProductType {
	@Deprecated
	SEASON_PASS("season_pass", false), //cancelled

	STARTER_PACK("starter_pack", false),
	SUPPORTER("supporter", false),
	GACHA_BOXES("gacha_boxes", true), //제일 윗단계 치장품 가챠상자 각각 10개
	HIGHEND_GACHA_SET("highend_gacha_set", true), //치장품 가챠상자중 제일 위쪽 두단계 상자 각각 5개씩
	TOOL_SKIN_BUNDLE("tool_skin_box", true); //가챠 시리즈에 장비 스킨 상자

	private final String key;
	private final boolean canDuplicated;

	ProductType(String key, boolean canDuplicated) {
		this.key = key;
		this.canDuplicated = canDuplicated;
	}
}
