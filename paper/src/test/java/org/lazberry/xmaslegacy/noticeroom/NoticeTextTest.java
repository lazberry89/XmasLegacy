package org.lazberry.xmaslegacy.noticeroom;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NoticeTextTest {

	@Test
	void commasSplitAndEscapedCommasStay() {
		assertEquals(List.of("점검이 끝났어요.", "그런데, 주식이 바뀌었어요."),
				NoticeText.split("점검이 끝났어요., 그런데\\, 주식이 바뀌었어요."));
	}

	@Test
	void blankPiecesAreDropped() {
		assertEquals(List.of("하나", "둘"), NoticeText.split(" 하나,, 둘 ,"));
		assertEquals(List.of(), NoticeText.split("  "));
	}
}
