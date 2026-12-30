package org.lazberry.xmaslegacy.quest;

import org.lazberry.xmaslegacy.balance.Balance;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;

/**
 * Easy chores, 3 a day drawn at random per player. The goal is rolled from {@code min..max} in steps when drawn,
 * so the same kind differs from day to day; the money reward grows with it.
 * Subjects are Bukkit enum names: {@code Material} for blocks and items, {@code EntityType} for mobs.
 */
public enum DailyQuest {
	// Logging and digging
	LOGS("원목 {n}개 캐기", Material.SPRUCE_LOG, "break", suffix("_LOG", "_WOOD", "_HYPHAE").or(suffix("CRIMSON_STEM", "WARPED_STEM")), 32, 96, 16, 12_000, reward(Material.APPLE, 4)),
	LEAVES("나뭇잎 {n}개 치우기", Material.SPRUCE_LEAVES, "break", suffix("_LEAVES"), 32, 96, 16, 6_000, reward(Material.STICK, 16)),
	STONE("돌 {n}개 캐기", Material.COBBLESTONE, "break",
			is("STONE", "COBBLESTONE", "DEEPSLATE", "COBBLED_DEEPSLATE", "ANDESITE", "DIORITE", "GRANITE", "TUFF", "CALCITE"),
			64, 192, 32, 12_000, reward(Material.TORCH, 16)),
	DIRT("흙 {n}개 파기", Material.DIRT, "break",
			is("DIRT", "GRASS_BLOCK", "COARSE_DIRT", "PODZOL", "ROOTED_DIRT", "MUD", "MYCELIUM", "DIRT_PATH"),
			64, 160, 32, 8_000, reward(Material.BONE_MEAL, 8)),
	SAND("모래 {n}개 파기", Material.SAND, "break", is("SAND", "RED_SAND", "SUSPICIOUS_SAND"), 32, 96, 16, 8_000, reward(Material.GLASS, 8)),
	GRAVEL("자갈 {n}개 파기", Material.GRAVEL, "break", is("GRAVEL", "SUSPICIOUS_GRAVEL"), 16, 48, 8, 7_000, reward(Material.FLINT, 4)),
	CLAY("점토 {n}개 파기", Material.CLAY, "break", is("CLAY"), 8, 24, 4, 7_000, reward(Material.BRICK, 8)),
	SNOW("눈 {n}개 치우기", Material.SNOW_BLOCK, "break", is("SNOW", "SNOW_BLOCK", "POWDER_SNOW"), 32, 96, 16, 8_000, reward(Material.SNOWBALL, 16)),
	ICE("얼음 {n}개 깨기", Material.PACKED_ICE, "break", is("ICE", "PACKED_ICE", "BLUE_ICE"), 16, 48, 8, 9_000, reward(Material.CAMPFIRE, 1)),

	// Mining
	COAL("석탄 광석 {n}개 캐기", Material.COAL_ORE, "break", suffix("COAL_ORE"), 8, 24, 4, 10_000, reward(Material.TORCH, 16)),
	COPPER("구리 광석 {n}개 캐기", Material.COPPER_ORE, "break", suffix("COPPER_ORE"), 8, 24, 4, 10_000, reward(Material.LIGHTNING_ROD, 1)),
	IRON("철 광석 {n}개 캐기", Material.IRON_ORE, "break", suffix("IRON_ORE"), 6, 16, 2, 14_000, reward(Material.IRON_NUGGET, 18)),
	GOLD("금 광석 {n}개 캐기", Material.GOLD_ORE, "break", suffix("GOLD_ORE"), 3, 8, 1, 14_000, reward(Material.GOLD_NUGGET, 18)),
	REDSTONE("레드스톤 광석 {n}개 캐기", Material.REDSTONE_ORE, "break", suffix("REDSTONE_ORE"), 4, 12, 2, 12_000, reward(Material.REDSTONE, 16)),
	LAPIS("청금석 광석 {n}개 캐기", Material.LAPIS_ORE, "break", suffix("LAPIS_ORE"), 3, 8, 1, 12_000, reward(Material.LAPIS_LAZULI, 8)),
	DIAMOND("다이아몬드 광석 {n}개 캐기", Material.DIAMOND_ORE, "break", suffix("DIAMOND_ORE"), 1, 3, 1, 20_000, reward(Material.IRON_INGOT, 6)),

	// Farming (only fully grown crops count, see QuestListener)
	WHEAT("밀 {n}개 수확하기", Material.WHEAT, "harvest", is("WHEAT"), 16, 48, 8, 8_000, reward(Material.BREAD, 6)),
	POTATO("감자 {n}개 수확하기", Material.POTATO, "harvest", is("POTATOES"), 16, 48, 8, 8_000, reward(Material.BAKED_POTATO, 6)),
	CARROT("당근 {n}개 수확하기", Material.CARROT, "harvest", is("CARROTS"), 16, 48, 8, 8_000, reward(Material.GOLDEN_CARROT, 2)),
	BEETROOT("비트 {n}개 수확하기", Material.BEETROOT, "harvest", is("BEETROOTS"), 16, 48, 8, 8_000, reward(Material.BEETROOT_SOUP, 1)),
	PUMPKIN("호박 {n}개 수확하기", Material.PUMPKIN, "break", is("PUMPKIN"), 8, 24, 4, 8_000, reward(Material.PUMPKIN_PIE, 4)),
	MELON("수박 {n}개 수확하기", Material.MELON, "break", is("MELON"), 8, 24, 4, 8_000, reward(Material.GLISTERING_MELON_SLICE, 2)),
	SUGAR_CANE("사탕수수 {n}개 베기", Material.SUGAR_CANE, "break", is("SUGAR_CANE"), 16, 48, 8, 7_000, reward(Material.PAPER, 8)),
	BERRIES("달콤한 열매 {n}번 따기", Material.SWEET_BERRIES, "harvest", is("SWEET_BERRY_BUSH"), 6, 16, 2, 6_000, reward(Material.HONEY_BOTTLE, 2)),

	// Hunting
	MONSTERS("몬스터 {n}마리 처치하기", Material.IRON_SWORD, "kill_monster", any(), 15, 40, 5, 14_000, reward(Material.ARROW, 16)),
	ZOMBIES("좀비 {n}마리 처치하기", Material.ROTTEN_FLESH, "kill", is("ZOMBIE", "ZOMBIE_VILLAGER", "HUSK", "DROWNED"), 10, 25, 5, 12_000, reward(Material.COOKED_BEEF, 6)),
	SKELETONS("스켈레톤 {n}마리 처치하기", Material.BONE, "kill", is("SKELETON", "STRAY", "BOGGED"), 10, 25, 5, 12_000, reward(Material.ARROW, 24)),
	SPIDERS("거미 {n}마리 처치하기", Material.STRING, "kill", is("SPIDER", "CAVE_SPIDER"), 8, 20, 4, 11_000, reward(Material.STRING, 8)),
	CREEPERS("크리퍼 {n}마리 처치하기", Material.GUNPOWDER, "kill", is("CREEPER"), 5, 12, 1, 13_000, reward(Material.GUNPOWDER, 4)),
	LIVESTOCK("가축 {n}마리 사냥하기", Material.PORKCHOP, "kill", is("COW", "PIG", "SHEEP", "CHICKEN", "RABBIT", "GOAT", "MOOSHROOM"), 6, 16, 2, 8_000, reward(Material.CAMPFIRE, 1)),

	// Fishing
	FISH("물고기 {n}마리 낚기", Material.FISHING_ROD, "fish", any(), 5, 15, 5, 10_000, reward(Material.COOKED_COD, 6)),
	COD("대구 {n}마리 낚기", Material.COD, "fish", is("COD", "COOKED_COD"), 4, 10, 2, 10_000, reward(Material.COOKED_COD, 4)),
	SALMON("연어 {n}마리 낚기", Material.SALMON, "fish", is("SALMON", "COOKED_SALMON"), 3, 8, 1, 10_000, reward(Material.COOKED_SALMON, 4)),

	// Making things
	CRAFT("물건 {n}개 만들기", Material.CRAFTING_TABLE, "craft", any(), 32, 96, 16, 8_000, reward(Material.IRON_INGOT, 2)),
	TORCHES("횃불 {n}개 만들기", Material.TORCH, "craft", is("TORCH", "SOUL_TORCH"), 32, 96, 16, 7_000, reward(Material.COAL, 8)),
	BREAD("빵 {n}개 굽기", Material.BREAD, "craft", is("BREAD"), 8, 24, 4, 8_000, reward(Material.WHEAT_SEEDS, 16)),
	SMELT_IRON("철 주괴 {n}개 제련하기", Material.IRON_INGOT, "smelt", is("IRON_INGOT"), 8, 24, 4, 12_000, reward(Material.COAL, 8)),
	COOK("고기 {n}개 굽기", Material.COOKED_PORKCHOP, "smelt", prefix("COOKED_"), 8, 24, 4, 9_000, reward(Material.CHARCOAL, 4)),
	SMELT("화로에서 {n}개 꺼내기", Material.FURNACE, "smelt", any(), 16, 48, 8, 9_000, reward(Material.COAL, 8)),
	ENCHANT("마법 부여 {n}번 하기", Material.ENCHANTING_TABLE, "enchant", any(), 1, 3, 1, 12_000, reward(Material.LAPIS_LAZULI, 6)),

	// Everyday life
	BUILD("블록 {n}개 설치하기", Material.BRICKS, "place", any(), 64, 192, 32, 8_000, reward(Material.SCAFFOLDING, 8)),
	EAT("음식 {n}번 먹기", Material.COOKED_MUTTON, "eat", any(), 5, 12, 1, 6_000, reward(Material.COOKED_MUTTON, 4)),
	BREED("동물 {n}마리 번식시키기", Material.WHEAT, "breed", any(), 3, 8, 1, 9_000, reward(Material.LEAD, 2)),
	SHEAR("양털 {n}번 깎기", Material.SHEARS, "shear", any(), 3, 8, 1, 7_000, reward(Material.WHITE_WOOL, 4)),
	SNOWBALLS("눈덩이 {n}개 던지기", Material.SNOWBALL, "throw", is("SNOWBALL"), 16, 48, 8, 5_000, reward(Material.CARVED_PUMPKIN, 1)),
	WALK("설원 {n}블록 걷기", Material.LEATHER_BOOTS, "walk", any(), 50_000, 150_000, 25_000, 100, 8_000, reward(Material.COOKED_CHICKEN, 4));

	public static final int MIN_EXP = 40, MAX_EXP = 70;

	public record Reward(@NotNull Material material, int amount) {}

	private final String title;
	private final Material icon;
	private final String trigger;
	private final Predicate<String> subject;
	private final int min, max, step;
	/** Progress is counted in this many units per shown one (walking counts centimetres, shows blocks). */
	private final int scale;
	private final Balance.Num maxMoney;
	private final @Nullable Reward item;

	DailyQuest(String title, Material icon, String trigger, Predicate<String> subject, int min, int max, int step,
			long maxMoney, @Nullable Reward item) {
		this(title, icon, trigger, subject, min, max, step, 1, maxMoney, item);
	}

	DailyQuest(String title, Material icon, String trigger, Predicate<String> subject, int min, int max, int step,
			int scale, long maxMoney, @Nullable Reward item) {
		this.title = title;
		this.icon = icon;
		this.trigger = trigger;
		this.subject = subject;
		this.min = min;
		this.max = max;
		this.step = step;
		this.scale = scale;
		this.maxMoney = Balance.of("quest.daily-max-money." + name(), maxMoney);
		this.item = item;
	}

	public static @Nullable DailyQuest byId(@NotNull String id) {
		try {
			return valueOf(id);
		} catch (IllegalArgumentException e) {
			return null; // a kind removed since it was drawn
		}
	}

	public boolean matches(@NotNull String trigger, @NotNull String subject) {
		return this.trigger.equals(trigger) && this.subject.test(subject);
	}

	/** One of min, min + step, ..., max. */
	public int rollGoal() {
		return min + step * ThreadLocalRandom.current().nextInt((max - min) / step + 1);
	}

	/** Bigger goals pay more: max money at the max goal, rounded to 100. */
	public long money(int goal) {
		return Math.max(100, Math.round(maxMoney.getAsDouble() * goal / (double) max / 100) * 100);
	}

	public int exp(int goal) {
		if (max == min) return MAX_EXP;
		return MIN_EXP + (MAX_EXP - MIN_EXP) * (goal - min) / (max - min);
	}

	/** What the player reads: counts in shown units. */
	public @NotNull String title(int goal) {
		return title.replace("{n}", String.format("%,d", goal / scale));
	}

	public int shown(int value) {
		return value / scale;
	}

	/** Kinds sharing a trigger feel alike; a day's three try to differ in it. */
	public @NotNull String trigger() { return trigger; }
	public @NotNull Material icon() { return icon; }
	public @Nullable Reward item() { return item; }

	private static Reward reward(Material material, int amount) {
		return new Reward(material, amount);
	}

	private static Predicate<String> any() {
		return s -> true;
	}

	private static Predicate<String> is(String... names) {
		return Set.of(names)::contains;
	}

	private static Predicate<String> suffix(String... suffixes) {
		return s -> Arrays.stream(suffixes).anyMatch(s::endsWith);
	}

	private static Predicate<String> prefix(String start) {
		return s -> s.startsWith(start);
	}
}
