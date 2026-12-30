package org.lazberry.xmaslegacy.backup;

import org.junit.jupiter.api.Test;
import org.lazberry.xmaslegacy.prefix.MissionPrefix;
import org.lazberry.xmaslegacy.prefix.Tier;
import org.lazberry.xmaslegacy.roles.ServerRoles;
import org.lazberry.xmaslegacy.user.User;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SnapshotTest {
	private static final LocalDate TODAY = LocalDate.of(2027, 1, 3);

	private static String until(String date, String time) {
		return Instant.ofEpochMilli(Snapshot.until(date, time, TODAY) + 1).atZone(Snapshot.KST).toLocalDateTime().toString();
	}

	@Test
	void readsDatesAndTimes() {
		assertEquals("2027-01-04T00:00", until("1-3", null));
		assertEquals("2026-12-24T17:00", until("12-24", "16시")); // without a year: never in the future
		assertEquals("2026-12-24T16:31", until("2026.12.24", "16:30"));
		assertEquals("2027-01-01T00:00", until("12/31", "23"));
		for (String[] bad : new String[][]{{"어제", null}, {"13-40", null}, {"12", null}, {"12-24", "25"}, {"12-24", "1:2:3"}, {"12-24", ""}})
			assertThrows(IllegalArgumentException.class, () -> Snapshot.until(bad[0], bad[1], TODAY), Arrays.toString(bad));
	}

	@Test
	void packsAndUnpacks() {
		var data = new SnapshotData("{\"name\":\"가나다\"}", "a", "b", "c", 30, 0.5f, 17.5, 18, 2.5f);
		assertEquals(data, SnapshotData.unpack(data.pack()));
	}

	@Test
	void restoresTheUserInPlace() {
		UUID id = UUID.randomUUID();
		var user = new User(id, ServerRoles.FARMER, "Old");
		user.setDollars(5000);
		user.setLevel(12);
		user.setNewUser(true);
		String saved = user.toJson();

		MissionPrefix unique = Arrays.stream(MissionPrefix.values()).filter(m -> !m.isReusable()).findFirst().orElseThrow();
		MissionPrefix common = Arrays.stream(MissionPrefix.values()).filter(MissionPrefix::isReusable).findFirst().orElseThrow();
		user.setName("New");
		user.setDollars(1);
		user.setLevel(0);
		user.setRole(ServerRoles.MINER);
		user.setPreregRewarded(true);
		user.setAvailablePrefix(List.of(Tier.HERO, unique, common));

		user.restore(User.fromJson(saved));
		assertEquals(5000, user.getDollars());
		assertEquals(12, user.getLevel());
		assertEquals(ServerRoles.FARMER, user.getRole());
		assertEquals("New", user.getName());
		assertFalse(user.isNewUser()); // or the starting money is paid again
		assertTrue(user.isPreregRewarded());
		assertTrue(user.getAvailablePrefix().contains(unique));
		assertFalse(user.getAvailablePrefix().contains(common));
		assertFalse(user.getAvailablePrefix().contains(Tier.HERO));
	}
}
