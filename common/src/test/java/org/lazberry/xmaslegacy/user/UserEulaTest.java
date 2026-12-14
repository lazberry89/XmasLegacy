package org.lazberry.xmaslegacy.user;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lazberry.xmaslegacy.roles.ServerRoles;

import java.io.File;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class UserEulaTest {
	private static User user() {
		return new User(UUID.randomUUID(), ServerRoles.USER, "tester");
	}

	@Test
	void dataSavedBeforeEulaExistedCountsAsNotAgreed() {
		String old = user().toJson().replace(",\"eula\":false", "");
		assertFalse(old.contains("eula"));
		assertFalse(User.fromJson(old).isEula());
	}

	@Test
	void agreementSurvivesRedisJson() {
		User user = user();
		user.setEula(true);
		assertTrue(User.fromJson(user.toJson()).isEula());
	}

	@Test
	void agreementSurvivesEmergencyDump(@TempDir File dir) {
		User user = user();
		user.setEula(true);
		var dump = new UserEmergencyDump(dir);
		dump.threadDump(user);
		User restored = dump.checkLocalEmergencyFile(user.getUniqueId());
		assertNotNull(restored);
		assertTrue(restored.isEula());
	}
}
