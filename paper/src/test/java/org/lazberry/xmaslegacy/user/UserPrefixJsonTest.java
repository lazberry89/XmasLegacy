package org.lazberry.xmaslegacy.user;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lazberry.xmaslegacy.prefix.MissionPrefix;
import org.lazberry.xmaslegacy.prefix.Tier;
import org.lazberry.xmaslegacy.roles.ServerRoles;

import java.io.File;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** A server still running an older jar does not know the newest titles. It must hand them on, not turn them into VISITOR. */
class UserPrefixJsonTest {
	private static final String KNOWN = "\"FIRST_JOINER\"", NEWER = "\"TITLE_OF_A_NEWER_JAR\"";

	private static User withNewerTitle() {
		User user = new User(UUID.randomUUID(), ServerRoles.USER, "tester");
		user.addPrefix(MissionPrefix.FIRST_JOINER);
		user.setEquipPrefix(MissionPrefix.FIRST_JOINER);
		return User.fromJson(user.toJson().replace(KNOWN, NEWER));
	}

	private static void assertKept(User user) {
		assertEquals(1, user.getAvailablePrefix().stream().filter(p -> p == Tier.VISITOR).count());
		User back = User.fromJson(user.toJson().replace(NEWER, KNOWN)); // the newer server again
		assertTrue(back.getAvailablePrefix().contains(MissionPrefix.FIRST_JOINER));
		assertEquals(MissionPrefix.FIRST_JOINER, back.getEquipPrefix());
	}

	@Test
	void unknownTitlesSurviveRedisJson() {
		assertKept(withNewerTitle());
	}

	@Test
	void unknownTitlesSurviveTheDatabaseColumn() {
		assertTrue(User.GSON.toJson(withNewerTitle().getAvailablePrefix()).contains(NEWER));
	}

	@Test
	void unknownTitlesSurviveEmergencyDump(@TempDir File dir) {
		User user = withNewerTitle();
		var dump = new UserEmergencyDump(dir);
		dump.threadDump(user);
		User restored = dump.checkLocalEmergencyFile(user.getUniqueId());
		assertNotNull(restored);
		assertKept(restored);
	}

	@Test
	void duplicatesSavedByOlderJarsAreDropped() {
		User user = new User(UUID.randomUUID(), ServerRoles.USER, "tester");
		user.getAvailablePrefix().addAll(List.of(Tier.VISITOR, Tier.VISITOR));
		assertEquals(3, User.fromJson(user.toJson()).getAvailablePrefix().size());
	}
}
