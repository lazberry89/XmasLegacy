package org.lazberry.xmaslegacy.quest;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class QuestTest {

	@Test
	void everyDailyGoalIsOnItsStepsAndPaysMoreWhenBigger() {
		for (DailyQuest kind : DailyQuest.values()) {
			Set<Integer> goals = new HashSet<>();
			for (int i = 0; i < 300; i++) goals.add(kind.rollGoal());
			int min = goals.stream().min(Integer::compare).orElseThrow(), max = goals.stream().max(Integer::compare).orElseThrow();
			assertTrue(goals.size() > 1 || min == max, kind.name());
			assertTrue(kind.money(max) >= kind.money(min), kind.name());
			assertTrue(kind.exp(min) >= DailyQuest.MIN_EXP && kind.exp(max) <= DailyQuest.MAX_EXP, kind.name());
			assertFalse(kind.title(min).contains("{n}"), kind.name());
		}
	}

	@Test
	void drawsThreeDifferentKindsWithDifferentTriggers() {
		for (int seed = 0; seed < 200; seed++) {
			var drawn = QuestManager.draw(new Random(seed));
			assertEquals(QuestManager.DAILY_COUNT, drawn.size());
			Set<String> kinds = new HashSet<>(), triggers = new HashSet<>();
			for (var daily : drawn) {
				DailyQuest kind = DailyQuest.byId(daily.id());
				assertNotNull(kind);
				kinds.add(kind.name());
				triggers.add(kind.trigger());
			}
			assertEquals(3, kinds.size());
			assertEquals(3, triggers.size());
		}
	}

	@Test
	void subjectsMatchTheRightKinds() {
		assertTrue(DailyQuest.LOGS.matches("break", "SPRUCE_LOG"));
		assertFalse(DailyQuest.LOGS.matches("break", "PUMPKIN_STEM"));
		assertTrue(DailyQuest.IRON.matches("break", "DEEPSLATE_IRON_ORE"));
		assertTrue(DailyQuest.SKELETONS.matches("kill", "STRAY"));
		assertFalse(DailyQuest.SKELETONS.matches("break", "STRAY"));
		assertTrue(DailyQuest.COOK.matches("smelt", "COOKED_BEEF"));
		assertTrue(StarterQuest.TALK_NPC.matches("adv", "talk_npc"));
		assertTrue(StarterQuest.CHOOSE_ROLE.matches("role", "MINER"));
		assertFalse(StarterQuest.VISIT_WILD.matches("server", "MAIN"));
	}

	@Test
	void walkingCountsCentimetresAndShowsBlocks() {
		var daily = new QuestData.Daily(DailyQuest.WALK.name(), 50_000);
		assertFalse(daily.add(49_999));
		assertTrue(daily.add(10));
		assertFalse(daily.add(10)); // finishes once
		assertEquals("설원 500블록 걷기", DailyQuest.WALK.title(50_000));
	}

	@Test
	void progressSurvivesJsonAndOldJsonWithoutQuests() {
		var data = QuestData.create();
		data.finishStarter("TALK_NPC");
		QuestManager.ensureDaily(data);
		data.daily().getFirst().add(3);

		var copy = new Gson().fromJson(new Gson().toJson(data), QuestData.class);
		assertTrue(copy.isStarterDone("TALK_NPC"));
		assertEquals(data.daily().getFirst().progress(), copy.daily().getFirst().progress()); // a drawn quest may need less than 3
		assertEquals(data.dailyDate(), copy.dailyDate());

		var empty = new Gson().fromJson("{}", QuestData.class);
		assertEquals(0, empty.starterCount());
		assertTrue(empty.daily().isEmpty());
	}

	@Test
	void rewardsArePaidOnceAndOnlyWhenDone() {
		var data = QuestData.create();
		assertFalse(data.claimStarter("TALK_NPC")); // not done yet
		data.finishStarter("TALK_NPC");
		assertTrue(data.claimStarter("TALK_NPC"));
		assertFalse(data.claimStarter("TALK_NPC"));

		var daily = new QuestData.Daily(DailyQuest.LOGS.name(), 32);
		assertFalse(daily.claim());
		daily.add(32);
		assertFalse(daily.claimed());
		assertTrue(daily.claim());
		assertFalse(daily.claim());
		assertTrue(daily.claimed());
	}

	@Test
	void questsDoneBeforeClaimingExistedCountAsPaid() {
		// JSON saved by the version that paid right away: no starterClaimed, no claimed.
		var old = new Gson().fromJson("{\"starterDone\":[\"TALK_NPC\"],\"dailyDate\":\"2026-12-03\","
				+ "\"daily\":[{\"id\":\"LOGS\",\"goal\":32,\"progress\":32},{\"id\":\"COAL\",\"goal\":8,\"progress\":2}]}", QuestData.class);
		assertTrue(old.isStarterClaimed("TALK_NPC"));
		assertFalse(old.claimStarter("TALK_NPC"));
		assertTrue(old.daily().get(0).claimed());
		assertFalse(old.daily().get(1).claimed());
		old.daily().get(1).add(6);
		assertTrue(old.daily().get(1).claim()); // finished after the update: paid by clicking

		var fresh = new Gson().fromJson(new Gson().toJson(QuestData.create()), QuestData.class);
		fresh.finishStarter("TALK_NPC");
		assertFalse(fresh.isStarterClaimed("TALK_NPC")); // new data does not count as paid
	}

	@Test
	void windowStatus() {
		assertEquals("&7진행 중", QuestGui.status(false, false));
		assertTrue(QuestGui.status(true, false).contains("미지급"));
		assertTrue(QuestGui.status(true, true).contains("지급됨"));
	}

	@Test
	void progressBar() {
		assertEquals("&a■■■■■&8■■■■■ &f32/64", QuestGui.progressLine(32, 64));
	}
}
