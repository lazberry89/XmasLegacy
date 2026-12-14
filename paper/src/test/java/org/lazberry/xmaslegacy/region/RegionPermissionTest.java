package org.lazberry.xmaslegacy.region;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RegionPermissionTest {
	private static final String LEGACY = "{\"owner\":\"00000000-0000-0000-0000-000000000001\",\"id\":\"abc\",\"key\":5,";

	@Test
	void legacyEntryOnlyKeepsEntryOnly() {
		Region r = Region.fromGson(LEGACY + "\"allowPublicEntry\":true,\"allowPublicInteraction\":false}");
		assertNotNull(r);
		assertTrue(r.isAllowed(RegionPermission.ENTRY));
		assertFalse(r.isAllowed(RegionPermission.BREAK));
		assertFalse(r.isAllowed(RegionPermission.PVP));
	}

	@Test
	void legacyInteractionAllowsEverythingButEntry() {
		Region r = Region.fromGson(LEGACY + "\"allowPublicEntry\":false,\"allowPublicInteraction\":true}");
		assertNotNull(r);
		assertFalse(r.isAllowed(RegionPermission.ENTRY));
		for (var p : RegionPermission.values()) if (p != RegionPermission.ENTRY) assertTrue(r.isAllowed(p), p.name());
	}

	@Test
	void toggleSurvivesSaveAndLoad() {
		Region r = Region.fromGson(LEGACY + "\"allowPublicEntry\":true,\"allowPublicInteraction\":false}");
		assertNotNull(r);
		r.toggle(RegionPermission.CONTAINER);
		String json = r.toGson();
		assertFalse(json.contains("allowPublic"), json);
		Region back = Region.fromGson(json);
		assertNotNull(back);
		assertTrue(back.isAllowed(RegionPermission.CONTAINER));
		assertTrue(back.isAllowed(RegionPermission.ENTRY));
		assertFalse(back.isAllowed(RegionPermission.PLACE));
	}

	@Test
	void parsesKoreanNamesWithoutSpaces() {
		assertEquals(RegionPermission.BREAK, RegionPermission.parse("블록파괴"));
		assertEquals(RegionPermission.USE, RegionPermission.parse("문버튼사용"));
		assertEquals(RegionPermission.PVP, RegionPermission.parse("pvp"));
		assertNull(RegionPermission.parse("상호작용"));
	}
}
