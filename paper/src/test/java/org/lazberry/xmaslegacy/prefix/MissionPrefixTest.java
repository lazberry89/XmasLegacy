package org.lazberry.xmaslegacy.prefix;

import com.google.gson.Gson;
import io.papermc.paper.registry.TypedKey;
import io.papermc.paper.registry.keys.DamageTypeKeys;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.Statistic;
import org.bukkit.entity.EntityType;
import org.junit.jupiter.api.Test;
import org.lazberry.xmaslegacy.gacha.GachaGrade;
import org.lazberry.xmaslegacy.quest.QuestData;
import org.lazberry.xmaslegacy.roles.ServerRoles;
import org.lazberry.xmaslegacy.user.User;
import org.lazberry.xmaslegacy.utils.ColorUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class MissionPrefixTest {
	private static final List<MissionPrefix> COUNTED = Arrays.stream(MissionPrefix.values()).filter(p -> p.getTrigger() != null).toList();

	private static User user() {
		return new User(UUID.randomUUID(), ServerRoles.values()[0], "tester");
	}

	private static String plain(Component c) {
		return PlainTextComponentSerializer.plainText().serialize(c);
	}

	@Test
	void everyTitleReadsDifferentlyAndFitsTheDatabase() {
		Set<String> texts = new HashSet<>();
		for (MissionPrefix p : MissionPrefix.values()) {
			assertTrue(texts.add(plain(p.prefix())), p + " looks like another title");
			assertTrue(p.name().length() <= 50, p.name()); // equipPrefix VARCHAR(50)
		}
	}

	@Test
	void oneOwnerTitlesSayTheyAre() {
		for (MissionPrefix p : COUNTED) {
			assertEquals(!p.isReusable(), p.getDescription().startsWith("서버 최초로 "), p.name());
			assertTrue(p.getDescription().endsWith("요."), p.name());
			assertTrue(p.getGoal() > 0, p.name());
		}
	}

	/** Letters the client reorders, stacks or cannot hold in one char come out broken when each is colored alone. */
	@Test
	void everyLetterCanStandAlone() {
		for (MissionPrefix p : COUNTED) for (char c : plain(p.prefix()).toCharArray()) {
			int type = Character.getType(c), dir = Character.getDirectionality(c);
			assertFalse(Character.isSurrogate(c) || type == Character.NON_SPACING_MARK || type == Character.ENCLOSING_MARK
					|| type == Character.FORMAT || type == Character.CONTROL || type == Character.UNASSIGNED || type == Character.PRIVATE_USE
					|| dir == Character.DIRECTIONALITY_RIGHT_TO_LEFT || dir == Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC,
					p + " has U+" + Integer.toHexString(c));
		}
	}

	@Test
	void gradientKeepsTheTextAndRunsFromFirstToLastColor() {
		assertEquals("&#000000&la&#808080&lb&#FFFFFF&lc", ColorUtils.gradient("abc", true, "#000000", "#FFFFFF"));
		assertEquals("&#FF0000a&#00FF00b&#0000FFc", ColorUtils.gradient("abc", false, "#FF0000", "#00FF00", "#0000FF"));
		assertEquals("&#FF0000a", ColorUtils.gradient("a", false, "#FF0000", "#00FF00"));
		assertEquals("&#FD0000a", ColorUtils.gradient("a", false, "#FE0000", "#000000")); // the pack hides red FE

		Component shown = ColorUtils.chat(ColorUtils.gradient("[ 빙신 ]", true, "#F0FBFF", "#4FC3F7"));
		assertEquals("[ 빙신 ]", plain(shown));
		List<String> colors = new ArrayList<>();
		collect(shown, colors);
		assertEquals("#F0FBFF", colors.getFirst());
		assertEquals("#4FC3F7", colors.getLast());
	}

	private static void collect(Component c, List<String> colors) {
		if (c instanceof TextComponent t && !t.content().isEmpty() && c.color() != null) colors.add(c.color().asHexString());
		c.children().forEach(child -> collect(child, colors));
	}

	@Test
	void badGradientsAreRefused() {
		assertThrows(IllegalArgumentException.class, () -> ColorUtils.gradient("a", false, "#FF0000"));
		assertThrows(IllegalArgumentException.class, () -> ColorUtils.gradient("a", false, "#FF0000", "#12345"));
		assertThrows(IllegalArgumentException.class, () -> ColorUtils.gradient("a", false, "red", "#123456"));
	}

	@Test
	void subjectsMatch() {
		assertTrue(MissionPrefix.DIAMOND_SPOON.matches("DEEPSLATE_DIAMOND_ORE"));
		assertFalse(MissionPrefix.DIAMOND_SPOON.matches("DIAMOND_BLOCK"));
		assertTrue(MissionPrefix.EMO_FLIP.matches("BREAK_3"));
		assertFalse(MissionPrefix.EMO_FLIP.matches("FAIL_3"));
		assertFalse(MissionPrefix.ICE_MINER.matches("BLUE_ICE_X"));
		assertTrue(MissionPrefix.CHATTERBOX.matches(""));
	}

	@Test
	void countsUpToTheGoalOnlyOnWhatMatches() {
		User user = user();
		assertEquals(List.of(), MissionPrefixTracker.counted(user, "tame", "CAT", 2));
		assertEquals(List.of(), MissionPrefixTracker.counted(user, "tame", "WOLF", 1));
		assertEquals(List.of(MissionPrefix.EMO_CAT), MissionPrefixTracker.counted(user, "tame", "CAT", 1));
	}

	@Test
	void callingANameGivesItsTitleOnly() {
		for (MissionPrefix p : COUNTED) if (p.getTrigger().equals("cheer")) {
			String shown = plain(p.prefix());
			assertEquals(List.of(p), MissionPrefixTracker.counted(user(), "cheer", MissionPrefix.heard(shown + "!!"), 1));
			for (String name : p.getSubjects()) assertEquals(List.of(p), MissionPrefixTracker.counted(user(), "cheer", MissionPrefix.heard(name.toLowerCase()), 1), name);
		}
		assertEquals(List.of(), MissionPrefixTracker.counted(user(), "cheer", MissionPrefix.heard("파스텔 색이 예쁘네"), 1));
		assertEquals(List.of(), MissionPrefixTracker.counted(user(), "cheer", MissionPrefix.heard("..."), 1));
	}

	@Test
	void ownedTitlesAreNotCountedAgain() {
		User user = user();
		user.addPrefix(MissionPrefix.EMO_CAT);
		assertEquals(List.of(), MissionPrefixTracker.counted(user, "tame", "CAT", 3));
	}

	@Test
	void gaugesAskForTheValueItself() {
		User user = user();
		assertFalse(MissionPrefixTracker.reached(user, "money", "", 999_999).contains(MissionPrefix.EMO_MONEY));
		assertEquals(List.of(MissionPrefix.EMO_MONEY), MissionPrefixTracker.reached(user, "money", "", 1_000_000));
		assertEquals(List.of(MissionPrefix.SACHEONWANG_WEST), MissionPrefixTracker.reached(user, "pos", "WEST", 10_000));
		assertEquals(List.of(), MissionPrefixTracker.reached(user, "pos", "EAST", -10_000));
	}

	@Test
	void oneOwnerTitlesAskTheDatabaseOnceInTenMinutes() {
		var tracker = new MissionPrefixTracker();
		assertTrue(tracker.mayAsk(MissionPrefix.FIRST_DRAGON, 1_000));
		assertFalse(tracker.mayAsk(MissionPrefix.FIRST_DRAGON, 500_000));
		assertTrue(tracker.mayAsk(MissionPrefix.FIRST_WARDEN, 500_000));
		assertTrue(tracker.mayAsk(MissionPrefix.FIRST_DRAGON, 601_000));
	}

	@Test
	void countsSurviveJsonAndOldJsonStartsAtZero() {
		Gson gson = new Gson();
		QuestData data = QuestData.create();
		assertFalse(data.addTitle("X", 4, 10));
		data = gson.fromJson(gson.toJson(data), QuestData.class);
		assertTrue(data.addTitle("X", Integer.MAX_VALUE, 10));
		assertTrue(data.addTitle("X", 1, 10));
		data.forgetTitle("X");
		assertFalse(data.addTitle("X", 9, 10));

		QuestData old = gson.fromJson("{\"starterDone\":[],\"daily\":[]}", QuestData.class);
		old.forgetTitle("X");
		assertFalse(old.addTitle("X", 1, 10));
	}

	/** A misspelled name would be a title nobody can get. */
	@Test
	void everySubjectExists() throws IllegalAccessException {
		Set<String> materials = names(Material.values()), entities = names(EntityType.values()), deaths = new HashSet<>();
		for (var field : DamageTypeKeys.class.getFields()) if (field.get(null) instanceof TypedKey<?> key) deaths.add(key.key().value());
		Set<String> enhance = new HashSet<>();
		for (int i = 0; i <= 10; i++) for (String r : List.of("SUCCEED_", "FAIL_", "BREAK_")) enhance.add(r + i);
		Map<String, Set<String>> known = new HashMap<>();
		for (String t : List.of("break", "place", "harvest", "craft", "smelt", "eat", "fish", "item_break")) known.put(t, materials);
		for (String t : List.of("kill", "kill_monster", "kill_fist", "clutch", "killed_by", "tame", "breed", "shear", "bucket", "shoot", "throw", "hook")) known.put(t, entities);
		known.put("stat", names(Statistic.values()));
		known.put("death", deaths);
		known.put("enhance", enhance);
		known.put("gacha", names(GachaGrade.values()));
		known.put("mastery", names(ServerRoles.values()));
		known.put("casino", Set.of("COIN_LOSE", "SLOT_LOSE", "VERSUS_LOSE"));
		known.put("stock", Set.of("DOUBLE", "HALF", "PROFIT", "LOSS"));
		known.put("pos", Set.of("EAST", "WEST", "SOUTH", "NORTH", "FAR", "HIGH", "DEEP"));

		for (MissionPrefix p : COUNTED) for (String subject : p.getSubjects()) {
			if (subject.equals("*")) continue;
			if (p.getTrigger().equals("adv") || p.getTrigger().equals("moment") || p.getTrigger().equals("cheer")) continue; // everyTriggerIsReported, callingANameGivesItsTitleOnly
			Set<String> all = known.get(p.getTrigger());
			assertNotNull(all, p + " has an unknown trigger with a subject: " + p.getTrigger());
			String part = subject.replace("*", "");
			assertTrue(all.stream().anyMatch(n -> subject.startsWith("*") ? n.endsWith(part) : subject.endsWith("*") ? n.startsWith(part) : n.equals(part)),
					p + " waits for " + subject);
		}
		for (MissionPrefix p : COUNTED) if (p.getTrigger().equals("stat")) for (String s : p.getSubjects())
			assertEquals(Statistic.Type.UNTYPED, Statistic.valueOf(s).getType(), s + " needs a block, item or mob");
	}

	private static Set<String> names(Object[] values) {
		return Arrays.stream(values).map(v -> ((Enum<?>) v).name()).collect(Collectors.toSet());
	}

	/** Reads the source: each trigger, advancement and moment a title waits for is reported somewhere. */
	@Test
	void everyTriggerIsReported() throws IOException {
		String source;
		try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
			source = files.filter(f -> f.toString().endsWith(".java")).map(f -> {
				try { return Files.readString(f); } catch (IOException e) { throw new java.io.UncheckedIOException(e); }
			}).flatMap(String::lines).filter(l -> l.contains("progress(") || l.contains("titles.") || l.contains("grant(")
					|| l.contains("moment(") || l.contains("case ") || l.contains("report(")).collect(Collectors.joining("\n"));
		}
		for (MissionPrefix p : COUNTED) {
			assertTrue(source.contains("\"" + p.getTrigger() + "\""), p + ": nobody reports " + p.getTrigger());
			if (p.getTrigger().equals("adv") && p.getSubjects().getFirst().startsWith("role_")) continue; // built from the mastery's name
			if (p.getTrigger().equals("adv") || p.getTrigger().equals("moment")) for (String id : p.getSubjects())
				assertTrue(source.contains("\"" + id + "\""), p + ": nobody reports " + id);
		}
	}

	@Test
	void specialDaysAndLaughs() {
		assertEquals("christmas", MissionPrefixTask.specialDay(LocalDate.of(2026, 12, 25)));
		assertEquals("new_year", MissionPrefixTask.specialDay(LocalDate.of(2027, 1, 1)));
		assertEquals("april_fool", MissionPrefixTask.specialDay(LocalDate.of(2027, 4, 1)));
		assertNull(MissionPrefixTask.specialDay(LocalDate.of(2027, 11, 1)));
		assertTrue(MissionMomentListener.isLaugh("아 ㅋㅋㅋㅋㅋㅋㅋㅋㅋㅋ"));
		assertFalse(MissionMomentListener.isLaugh("ㅋㅋㅋㅋㅋㅋㅋㅋㅋ"));
	}

	@Test
	void listHasAPageForEveryTitle() {
		assertEquals(1, MissionPrefixGui.pages(0));
		assertEquals(1, MissionPrefixGui.pages(45));
		assertEquals(2, MissionPrefixGui.pages(46));
	}

	@Test
	void hoveringATitleShowsItsCondition() {
		var hover = PrefixHandler.withCondition(MissionPrefix.EMO_LAZY).hoverEvent();
		assertTrue(hover != null && hover.value().toString().contains(MissionPrefix.EMO_LAZY.getDescription()));
		assertEquals(null, PrefixHandler.withCondition(Tier.values()[0]).hoverEvent());
	}
}
