package org.lazberry.xmaslegacy.balance;

import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntSupplier;

/** Prices, rewards and odds that are tuned in balance.yml. Read a {@link Num} each time it is used, so that a reload counts at once. */
public final class Balance {
	private static final Map<String, Num> ALL = Collections.synchronizedMap(new LinkedHashMap<>());
	private static YamlConfiguration loaded = new YamlConfiguration();

	public static final Num ROLE_BONUS = of("role-shop.own-job-bonus.base", 0.10);
	public static final Num ROLE_BONUS_PER_MASTERY = of("role-shop.own-job-bonus.per-mastery", 0.025);
	public static final Num SILVER_STAR = of("role-shop.farmer.crop-multiplier.silver-star", 2);
	public static final Num GOLDEN_STAR = of("role-shop.farmer.crop-multiplier.golden-star", 4);

	/** What a farmer gets for one CustomCrops harvest. These sell for 100-450$ each, so vanilla's 1-3 extra would multiply the income. */
	public static final Range SPECIAL_CROP_EXTRA = Range.of("role-passive.farmer.special-crop.extra-drops", 0, 1);
	public static final Range SPECIAL_CROP_EXP = Range.of("role-passive.farmer.special-crop.exp", 10, 15);

	/** On the exp in roles.yml and the special crops' above. */
	public static final Num FARMING_EXP = of("role-passive.farmer.exp-multiplier", 0.85);

	/** Of the time until a bite. Lure takes its seconds off what is left, so with it the wait shrinks by more than this. */
	public static final Num FISHING_WAIT = of("role-passive.fisherman.bite-wait", 0.75);
	public static final Num FISHING_DOUBLE = of("role-passive.fisherman.double-catch-chance", 0.2);
	/** On the exp in roles.yml. A catch takes many times as long as a crop or an ore. */
	public static final Num FISHING_EXP = of("role-passive.fisherman.exp-multiplier", 3);

	public static final Num INFO_BOOK = of("enchant-shop.info-book", 1);
	public static final Num DOWNGRADE_PROTECTOR = of("enchant-shop.downgrade-protector", 50_000);
	public static final Num BREAK_PROTECTOR = of("enchant-shop.break-protector", 200_000);
	public static final Num PRISM = of("enchant-shop.prism.each", 100);
	/** Of the full durability for each material clicked onto the gear: 60% of what an anvil gives. */
	public static final Num CLICK_REPAIR = of("enchant.click-repair", 0.15);
	public static final Num CLICK_REPAIR_NETHERITE_DIAMOND = of("enchant.click-repair-netherite-by-diamond", 0.075);

	public static final Num AUTO_SMELT_LEVEL = of("enchant.auto-smelt-level", 10);

	public static final Num CASINO_TICKET = of("casino.ticket", 5_200);
	/** One price for every bundle: a discount would let players buy in bulk and sell at a profit. */
	public static final Num CASINO_COIN = of("casino.coin", 13_000);
	public static final Num CASINO_COIN_SELL_FEE = of("casino.coin-sell-fee", 0.015);
	public static final Num COIN_FLIP_WIN = of("casino.coin-flip.win-chance", 0.47);
	// Relative weights for each reel, they need not sum to 100.
	// Three-of-a-kind odds with these: diamond 0.1%, gold 1.56%, silver 16.6%, no-luck 0.1%.
	// Meant for the multipliers 3 / 20 / 100 (silver / gold / diamond) in casino.yml: 91% comes back. Change both together.
	public static final Num SLOT_DIAMOND = of("casino.slot-machine.chance.diamond", 10);
	public static final Num SLOT_GOLD = of("casino.slot-machine.chance.gold", 25);
	public static final Num SLOT_SILVER = of("casino.slot-machine.chance.silver", 55);
	public static final Num SLOT_NO_LUCK = of("casino.slot-machine.chance.no-luck", 10);

	/** The game waits 5 ticks between blocks unless they break instantly, so up to 5 this only slows tools strong enough for that. */
	public static final Num MINE_TICKS_PER_BLOCK = of("port-mine.min-ticks-per-block", 5);
	public static final Num WRAITH_SHARD = of("frozen.wraith-shard-chance", 0.2);
	public static final Range FROZEN_POWER = Range.of("frozen.power-drops", 1, 2);
	public static final Range FROZEN_STONES = Range.of("frozen.transcendence-stone-drops", 1, 2);
	public static final Num BOUNTY_SECONDS = of("hunter-bounty.cooldown-seconds", 3);
	public static final Num REAPER_SECONDS = of("world-reaper.wild-cooldown-seconds", 30);

	public static final Num CATALOG_MONEY = of("catalog.reward.money", 300_000);
	public static final Num CATALOG_CRYSTALS = of("catalog.reward.crystals", 9); // one enchant booster's worth
	public static final Num BLUEPRINT_BASE = of("blueprint.base-price", 50_000);
	public static final Num TRANSFER_TAX = of("money.transfer-tax-percent", 3);
	public static final Num FIRST_JOIN = of("money.first-join", 1_000);
	public static final Num FIRST_JOIN_MOBILE = of("money.first-join-mobile", 5_000);

	private Balance() {}

	/** The number at {@code path}; asking twice gives the same one. */
	public static synchronized @NotNull Num of(@NotNull String path, @NotNull Number def) {
		Num num = ALL.computeIfAbsent(path, p -> new Num(p, def));
		num.read(loaded);
		return num;
	}

	/** Takes the values of {@code file} and writes the missing ones into it. Returns the paths whose value is unusable; those keep their default. */
	static synchronized @NotNull List<String> load(@NotNull YamlConfiguration file) {
		loaded = file;
		List<String> bad = new ArrayList<>();
		for (Num num : ALL.values()) {
			if (!file.isSet(num.path)) file.set(num.path, num.def);
			if (!num.read(file)) bad.add(num.path);
		}
		return bad;
	}

	public static final class Num implements IntSupplier {
		private final String path;
		private final Number def;
		private volatile double value;

		private Num(String path, Number def) {
			this.path = path;
			this.def = def;
		}

		private boolean read(YamlConfiguration file) {
			Object raw = file.get(path);
			// A price below zero would pay the buyer.
			boolean usable = raw instanceof Number n && Double.isFinite(n.doubleValue()) && n.doubleValue() >= 0;
			value = (usable ? (Number) raw : def).doubleValue();
			return usable || raw == null;
		}

		@Override
		public int getAsInt() {
			return (int) Math.min(Integer.MAX_VALUE, Math.round(value));
		}

		public double getAsDouble() {
			return value;
		}
	}

	/** Money and exp for one kill: each time something from min to max. */
	public record Range(@NotNull Num min, @NotNull Num max) {
		public static @NotNull Range of(@NotNull String path, int min, int max) {
			return new Range(Balance.of(path + ".min", min), Balance.of(path + ".max", max));
		}

		public int roll() {
			long from = min.getAsInt(), to = max.getAsInt();
			return (int) (to <= from ? from : ThreadLocalRandom.current().nextLong(from, to + 1));
		}
	}
}
