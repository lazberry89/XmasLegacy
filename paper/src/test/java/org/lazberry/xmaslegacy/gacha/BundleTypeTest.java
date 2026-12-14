package org.lazberry.xmaslegacy.gacha;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BundleTypeTest {
	@Test
	void equipmentSkinsNeverMixWithOtherBundles() {
		for (BundleType other : BundleType.values()) {
			if (other == BundleType.EQUIPMENT_SKIN) continue;
			assertFalse(BundleType.EQUIPMENT_SKIN.gives(other), other + " out of the skin box");
			assertFalse(other.gives(BundleType.EQUIPMENT_SKIN), "skins out of " + other);
		}
		assertTrue(BundleType.EQUIPMENT_SKIN.gives(BundleType.EQUIPMENT_SKIN));
	}

	@Test
	void gradedBundlesGiveTheirGradeAndTheOneJustBelow() {
		assertFalse(BundleType.CHROMATIC_BUNDLE.gives(BundleType.NORMAL));
		assertTrue(BundleType.CHROMATIC_BUNDLE.gives(BundleType.HIGH_END));
		assertTrue(BundleType.CHROMATIC_BUNDLE.gives(BundleType.CHROMATIC_BUNDLE));
		assertFalse(BundleType.CHROMATIC_BUNDLE.gives(BundleType.CHROMATIC_CHEST));
		assertTrue(BundleType.NORMAL.gives(BundleType.NORMAL));
	}

	@Test
	void aGradeNeverLeadsToASeparateBundle() {
		for (GachaGrade grade : GachaGrade.values()) assertFalse(BundleType.of(grade).isSeparate());
		assertEquals(BundleType.CHROMATIC_BUNDLE, BundleType.of(GachaGrade.MYTHIC));
	}
}
