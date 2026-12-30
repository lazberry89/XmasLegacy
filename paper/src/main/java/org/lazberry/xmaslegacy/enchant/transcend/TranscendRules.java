package org.lazberry.xmaslegacy.enchant.transcend;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.balance.Balance;
import org.lazberry.xmaslegacy.utils.ColorUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** The numbers and texts of transcendence that need no item. */
public final class TranscendRules {
	public static final int MAX_STAGE = 10;
	static final String[] GRADIENT = {"#C822FF", "#007AE1"};
	/** Stones for each step: 24 for a whole piece of gear. */
	private static final int[] DEFAULT_COSTS = {1, 1, 1, 2, 2, 2, 3, 3, 4, 5};
	private static final List<Balance.Num> COSTS = IntStream.range(0, MAX_STAGE)
			.mapToObj(i -> Balance.of("transcendence.stones." + (i + 1), DEFAULT_COSTS[i])).toList();
	/** The ten stars of 10강 as EnchantManager draws them. */
	private static final String[] STARS = {"&e", "&e", "&e", "&e", "&e", "&e", "&e", "&6", "&6", "&c"};

	private TranscendRules() {}

	/** One option with its grade. Items store these, not the amounts, so changing balance.yml changes gear that already has them. */
	record Pick(@NotNull TranscendOption option, @NotNull TranscendGrade grade) {
		double amount() {
			return option.amount(grade);
		}
	}

	/** For BalanceConfig: these name their numbers when they are first used. */
	public static void loadNumbers() {
		TranscendOption.values();
		TranscendGrade.values();
	}

	/** Stones for the step after {@code stage}. */
	static int cost(int stage) {
		return COSTS.get(stage).getAsInt();
	}

	static @NotNull List<Pick> roll(@NotNull TranscendOption.Kind kind, @NotNull Random random) {
		List<Pick> offers = new ArrayList<>();
		for (var option : TranscendOption.values())
			if (option.kind == kind) offers.add(new Pick(option, TranscendGrade.roll(random)));
		Collections.shuffle(offers, random);
		return offers;
	}

	static @NotNull String write(@NotNull List<Pick> picks) {
		return picks.stream().map(p -> p.option + "." + p.grade).collect(Collectors.joining(","));
	}

	/** Leaves out what no longer exists. */
	static @NotNull List<Pick> read(@Nullable String text) {
		List<Pick> picks = new ArrayList<>();
		if (text == null || text.isEmpty()) return picks;
		for (String part : text.split(",")) {
			String[] names = part.split("\\.");
			try {
				picks.add(new Pick(TranscendOption.valueOf(names[0]), TranscendGrade.valueOf(names[1])));
			} catch (IllegalArgumentException | ArrayIndexOutOfBoundsException ignored) {
			}
		}
		return picks;
	}

	static double total(@NotNull List<Pick> picks, @NotNull TranscendOption option) {
		return picks.stream().filter(p -> p.option == option).mapToDouble(Pick::amount).sum();
	}

	/** One star after another turns from 10강's colors to the gradient. */
	static @NotNull String stars(int stage) {
		String all = ColorUtils.gradient("★".repeat(MAX_STAGE), false, GRADIENT);
		int each = all.length() / MAX_STAGE;
		StringBuilder out = new StringBuilder(all.substring(0, each * stage));
		for (int i = stage; i < MAX_STAGE; i++) out.append(STARS[i]).append('★');
		return out.toString();
	}

	static @NotNull String status(int stage) {
		if (stage >= MAX_STAGE) return ColorUtils.gradient("완전 초월", true, GRADIENT);
		return ColorUtils.gradient("초월 가능", false, GRADIENT) + " &8(" + stage + "/" + MAX_STAGE + ")";
	}

	static @NotNull String describe(@NotNull TranscendOption option, double amount) {
		return option.label + " " + option.sign + number(amount) + option.unit;
	}

	private static String number(double amount) {
		String text = String.format(java.util.Locale.ROOT, "%.2f", amount);
		return text.replaceAll("\\.?0+$", "");
	}
}
