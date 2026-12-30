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

	private static final java.util.UUID OWNER = java.util.UUID.fromString("00000000-0000-0000-0000-000000000001");
	private static final java.util.UUID FRIEND = new java.util.UUID(0, 2);
	private static final java.util.UUID STRANGER = new java.util.UUID(0, 3);

	@Test
	void friendsHaveTheirOwnPermissionsAndSurviveSaveAndLoad() {
		Region old = Region.fromGson(LEGACY + "\"permissions\":[\"ENTRY\"]}"); // saved before friends existed
		assertNotNull(old);
		assertTrue(old.getFriends().isEmpty());
		assertFalse(old.allows(FRIEND, RegionPermission.USE));
		assertTrue(old.addFriend(FRIEND));
		assertFalse(old.addFriend(FRIEND));
		assertFalse(old.addFriend(OWNER));
		old.toggleFriend(RegionPermission.BREAK);
		old.toggleFriend(RegionPermission.USE);

		Region r = Region.fromGson(old.toGson());
		assertNotNull(r);
		assertEquals(java.util.List.of(FRIEND), r.getFriends());
		assertTrue(r.allows(FRIEND, RegionPermission.BREAK));
		assertFalse(r.allows(FRIEND, RegionPermission.USE));
		assertFalse(r.allows(FRIEND, RegionPermission.CONTAINER));
		assertFalse(r.allows(STRANGER, RegionPermission.BREAK));
		assertTrue(r.allows(OWNER, RegionPermission.PVP));

		r.toggle(RegionPermission.USE); // open to every visitor, so to friends too
		assertTrue(r.allows(FRIEND, RegionPermission.USE));
		assertTrue(r.removeFriend(FRIEND));
		assertFalse(r.allows(FRIEND, RegionPermission.BREAK));
	}
}
