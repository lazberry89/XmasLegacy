package org.lazberry.xmaslegacy.user;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lazberry.xmaslegacy.roles.ServerRoles;

import java.io.File;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class UserPreregRewardTest {
	private static User user() {
		return new User(UUID.randomUUID(), ServerRoles.USER, "tester");
	}

	@Test
	void dataSavedBeforeFieldExistedCountsAsNotRewarded() {
		String old = user().toJson().replace(",\"preregRewarded\":false", "");
		assertFalse(old.contains("preregRewarded"));
		assertFalse(User.fromJson(old).isPreregRewarded());
	}

	@Test
	void rewardSurvivesRedisJson() {
		User user = user();
		user.setPreregRewarded(true);
		assertTrue(User.fromJson(user.toJson()).isPreregRewarded());
	}

	@Test
	void rewardSurvivesEmergencyDump(@TempDir File dir) {
		User user = user();
		user.setPreregRewarded(true);
		var dump = new UserEmergencyDump(dir);
		dump.threadDump(user);
		User restored = dump.checkLocalEmergencyFile(user.getUniqueId());
		assertNotNull(restored);
		assertTrue(restored.isPreregRewarded());
	}
}
