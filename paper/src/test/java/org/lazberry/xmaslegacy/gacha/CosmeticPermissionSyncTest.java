package org.lazberry.xmaslegacy.gacha;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CosmeticPermissionSyncTest {
	@Test
	void bringsOnlyCosmeticsNotOwnedYet() {
		String hat = CosmeticTags.permission("hat"), sack = CosmeticTags.permission("sack");
		assertEquals(Set.of(sack), CosmeticPermissionSync.missing(Set.of(hat, sack, "xmaslegacy.admin.all"), Set.of(hat)));
	}
}
