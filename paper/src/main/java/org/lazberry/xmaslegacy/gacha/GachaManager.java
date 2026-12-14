package org.lazberry.xmaslegacy.gacha;

import lombok.Setter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import io.th0rgal.oraxen.api.OraxenItems;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ItemBuilder;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.ServerType;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.ToDoubleFunction;

@Setter
@Components.Exclude(type = ServerType.LOBBY)
public class GachaManager {
	private final @NotNull XmasLegacy plugin;
	/** Each bundle's items; they all have the bundle's grade. */
	private final @NotNull Map<BundleType, Map<String, Gacha>> gachas = new EnumMap<>(BundleType.class);
	/** Grade weights; GachaConfig fills this from gacha-settings.yml, falling back to each grade's default. */
	private final @NotNull Map<GachaGrade, Double> gradeChances = new EnumMap<>(GachaGrade.class);
	/** How much more often a bundle lands on its own grade than the plain weights say. */
	private double ownGradeBoost = 1.5;

	@Inject
	public GachaManager(@NotNull XmasLegacy plugin) {
		this.plugin = plugin;
		for (BundleType type : BundleType.values()) gachas.put(type, new ConcurrentHashMap<>());
	}

	/** Adds the item to each bundle, taking that bundle's grade. */
	public void addGacha(@NotNull String key, @NotNull ItemStack item, @NotNull BundleType... types) {
		BundleType[] targetTypes = (types.length == 0) ? new BundleType[]{BundleType.NORMAL} : types;
		for (BundleType type : targetTypes) getGachaMaps(type).put(key, new Gacha(item, key, type.getGrade()));
	}

	public boolean removeGacha(@NotNull String key, @NotNull BundleType type) {
		return getGachaMaps(type).remove(key) != null;
	}

	public double getGradeChance(@NotNull GachaGrade grade) {
		return gradeChances.getOrDefault(grade, grade.getDefaultChance());
	}

	public void setGradeChance(@NotNull GachaGrade grade, double chance) {
		gradeChances.put(grade, chance);
	}

	/** Weight of a grade when opening this bundle: its own grade is boosted, higher grades never come out. */
	public double weightIn(@NotNull BundleType opened, @NotNull GachaGrade grade) {
		return bundleWeight(opened.getGrade(), grade, getGradeChance(grade), ownGradeBoost);
	}

	static double bundleWeight(@NotNull GachaGrade opened, @NotNull GachaGrade grade, double chance, double boost) {
		if (grade.compareTo(opened) > 0) return 0;
		return grade == opened ? chance * boost : chance;
	}

	/**
	 * Draws the bundle's grade or the one just below by weight, among those that have items, then any item of that grade.
	 * A separate bundle draws straight from its own items.
	 */
	public @Nullable Gacha getRandomItem(@NotNull BundleType type) {
		var random = ThreadLocalRandom.current();
		if (type.isSeparate()) {
			List<Gacha> own = getPool(type);
			return own.isEmpty() ? null : own.get(random.nextInt(own.size()));
		}

		List<GachaGrade> stocked = new ArrayList<>();
		for (BundleType t : BundleType.values())
			if (type.gives(t) && !getGachaMaps(t).isEmpty()) stocked.add(t.getGrade());

		GachaGrade grade = pickGrade(stocked, g -> weightIn(type, g), random.nextDouble());
		if (grade == null) return null;
		List<Gacha> items = List.copyOf(getGachaMaps(BundleType.of(grade)).values());
		return items.isEmpty() ? null : items.get(random.nextInt(items.size()));
	}

	/** Every item this bundle can give: its grade and the one just below, or only its own for a separate bundle. */
	public @NotNull List<Gacha> getPool(@NotNull BundleType type) {
		List<Gacha> pool = new ArrayList<>();
		for (BundleType t : BundleType.values())
			if (type.gives(t) && (type.isSeparate() || weightIn(type, t.getGrade()) > 0)) pool.addAll(getGachaMaps(t).values());
		return pool;
	}

	/**
	 * @param roll uniform in [0, 1)
	 * @return the grade the roll lands on, weighting only the given grades; null when none has a positive weight
	 */
	static @Nullable GachaGrade pickGrade(@NotNull Collection<GachaGrade> grades, ToDoubleFunction<GachaGrade> weight, double roll) {
		double total = 0;
		for (GachaGrade g : grades) total += Math.max(0, weight.applyAsDouble(g));
		if (total <= 0) return null;

		double pivot = roll * total;
		GachaGrade last = null;
		for (GachaGrade g : GachaGrade.values()) { // fixed order, whatever the collection's
			if (!grades.contains(g)) continue;
			double w = Math.max(0, weight.applyAsDouble(g));
			if (w <= 0) continue;
			last = g;
			if (pivot < w) return g;
			pivot -= w;
		}
		return last; // rounding at the very top of the range
	}

	/**
	 * Makes the bundle's items exactly the given stacks, as an admin left them in the bundle window.
	 * A stack that matches an item already there keeps its name; new ones are named after the item.
	 */
	public void replaceBundle(@NotNull BundleType type, @NotNull List<ItemStack> stacks) {
		Map<String, Gacha> map = getGachaMaps(type);
		List<Gacha> old = new ArrayList<>(map.values());
		map.clear();

		for (ItemStack stack : stacks) {
			Gacha same = old.stream().filter(g -> g.getItem().equals(stack)).findFirst().orElse(null);
			String key;
			if (same != null) {
				old.remove(same);
				key = same.getKey();
			} else {
				key = uniqueKey(map, nameOf(stack));
			}
			map.put(key, new Gacha(stack, key, type.getGrade()));
		}
	}

	private static @NotNull String nameOf(@NotNull ItemStack stack) {
		String name = PlainTextComponentSerializer.plainText().serialize(stack.effectiveName()).trim();
		// Keys are YAML paths in gacha-contents.yml, where a dot would start a new section.
		name = name.replace('.', '_').replace(' ', '_');
		return name.isEmpty() ? stack.getType().name().toLowerCase(Locale.ROOT) : name;
	}

	private static @NotNull String uniqueKey(@NotNull Map<String, Gacha> map, @NotNull String base) {
		if (!map.containsKey(base)) return base;
		for (int i = 2; ; i++) if (!map.containsKey(base + "_" + i)) return base + "_" + i;
	}

	@Contract(value = "null, _ -> null", pure = true)
	public @Nullable Gacha getGacha(String key, BundleType type) {
		return getGachaMaps(type).get(key);
	}

	@Contract(pure = true)
	private @NotNull Map<String, Gacha> getGachaMaps(BundleType type) {
		return gachas.get(type);
	}

	@Contract(pure = true)
	public @NotNull Collection<Gacha> getAll() {
		List<Gacha> all = new ArrayList<>();
		gachas.values().forEach(m -> all.addAll(m.values()));
		return Collections.unmodifiableCollection(all);
	}

	/** The bundle's items by name. */
	@Contract(pure = true)
	public @NotNull List<Gacha> getAllSorted(@NotNull BundleType type) {
		return getGachaMaps(type).values().stream().sorted(Comparator.comparing(Gacha::getKey)).toList();
	}

	/** The box's Oraxen model on paper; plain paper where Oraxen or the item is missing (e.g. lobby). */
	private static @NotNull ItemStack box(@NotNull String oraxenId) {
		var item = Bukkit.getPluginManager().isPluginEnabled("Oraxen") ? OraxenItems.getItemById(oraxenId) : null;
		return item != null ? item.build() : new ItemStack(Material.PAPER);
	}

	private static @NotNull Component[] boxLore(@NotNull String contents) {
		return new Component[]{ColorUtils.chat(contents), Component.empty(), ColorUtils.chat("&f우클릭&7으로 열기"), ColorUtils.chat("&8확률형 아이템")};
	}

	public @NotNull ItemStack Bundle() {
		return ItemBuilder.of(plugin, box("gacha_normal"))
				.setName(ColorUtils.chat("&c&l치장 번들"))
				.setLore(boxLore("&7일반 등급 치장이 나와요."))
				.hideAllFlags()
				.setTag("gacha", "NORMAL")
				.setMaxStackSize(16)
				.build().clone();
	}

	public @NotNull ItemStack HighEndBundle() {
		return ItemBuilder.of(plugin, box("gacha_rare"))
				.setName(ColorUtils.chat("&b&l고급 치장 번들"))
				.setLore(boxLore("&a희귀&7 등급 치장까지 나와요."))
				.hideAllFlags()
				.setGlint(true)
				.setTag("gacha", "HIGH_END")
				.setMaxStackSize(16)
				.build().clone();
	}

	public @NotNull ItemStack ChromaticBundle() {
		return ItemBuilder.of(plugin, box("gacha_mythic"))
				.setGlint(true)
				.setTag("gacha", "CHROMATIC_BUNDLE")
				.setName(ColorUtils.chat("&6&l크로마틱 번들"))
				.setLore(boxLore("&c신화&7 등급 치장까지 나와요."))
				.setGlint(true)
				.setMaxStackSize(16)
				.hideAllFlags()
				.build().clone();
	}

	public @NotNull ItemStack ChromaticChest() {
		return ItemBuilder.of(plugin, box("gacha_legendary"))
				.setGlint(true)
				.setTag("gacha", "CHROMATIC_CHEST")
				.setName(ColorUtils.chat("&5&l고급 크로마틱 상자"))
				.setLore(boxLore("&e전설&7 등급 치장까지 나와요."))
				.setMaxStackSize(8)
				.hideAllFlags()
				.build().clone();
	}

	public @NotNull ItemStack ChromaticBox() {
		return ItemBuilder.of(plugin, box("gacha_ultimate"))
				.setMaxStackSize(4)
				.setName(ColorUtils.chat("&6&l크로마틱 히든 꾸러미"))
				.setLore(boxLore("&dULTIMATE&7 등급 한정 치장까지 나와요."))
				.setGlint(true)
				.setTag("gacha", "CHROMATIC_BOX")
				.hideAllFlags()
				.build().clone();
	}

	public @NotNull ItemStack EquipmentSkinBox() {
		return ItemBuilder.of(plugin, box("gacha_equipment"))
				.setName(ColorUtils.chat("&b&l장비 스킨 상자"))
				.setLore(boxLore("&7장비 스킨 획득권이 나와요."))
				.setGlint(true)
				.setTag("gacha", "EQUIPMENT_SKIN")
				.setMaxStackSize(16)
				.hideAllFlags()
				.build().clone();
	}

	public @NotNull ItemStack bundleItem(@NotNull BundleType type) {
		return switch (type) {
			case NORMAL -> Bundle();
			case HIGH_END -> HighEndBundle();
			case CHROMATIC_BUNDLE -> ChromaticBundle();
			case CHROMATIC_CHEST -> ChromaticChest();
			case CHROMATIC_BOX -> ChromaticBox();
			case EQUIPMENT_SKIN -> EquipmentSkinBox();
		};
	}

	public @NotNull List<ItemStack> getBundles() {
		return Arrays.stream(BundleType.values()).map(this::bundleItem).toList();
	}

	public void clear() {
		gachas.values().forEach(Map::clear);
	}
}
