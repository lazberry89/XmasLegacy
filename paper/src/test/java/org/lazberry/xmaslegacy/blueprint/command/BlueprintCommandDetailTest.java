package org.lazberry.xmaslegacy.blueprint.command;

import org.junit.jupiter.api.Test;
import org.lazberry.xmaslegacy.blueprint.BlueprintGrade;

import static org.junit.jupiter.api.Assertions.*;

class BlueprintCommandDetailTest {
	@Test
	void noTags() {
		var p = BlueprintCommandDetail.parse();
		assertNull(p.price());
		assertNull(p.builder());
		assertTrue(p.errors().isEmpty());
	}

	@Test
	void anyOrderAndCase() {
		var p = BlueprintCommandDetail.parse("Builder:오리오링", "PRICE:1,500,000");
		assertEquals(1_500_000, p.price());
		assertEquals("오리오링", p.builder());
		assertTrue(p.errors().isEmpty());
	}

	@Test
	void badTagsReportedOthersStillApply() {
		var p = BlueprintCommandDetail.parse("price:abc", "builder:라즈베리", "color:red", "price:", "nocolon", "price:-5");
		assertNull(p.price());
		assertEquals("라즈베리", p.builder());
		assertEquals(5, p.errors().size());
	}

	@Test
	void grade() {
		assertEquals(BlueprintGrade.HIGH, BlueprintCommandDetail.parse("grade:상급").grade());
		assertEquals(BlueprintGrade.LOW, BlueprintCommandDetail.parse("grade:low").grade());
		var bad = BlueprintCommandDetail.parse("grade:최상급");
		assertNull(bad.grade());
		assertEquals(1, bad.errors().size());
	}

	@Test
	void builderKeepsColonsAfterFirst() {
		assertEquals("a:b", BlueprintCommandDetail.parse("builder:a:b").builder());
	}
}
