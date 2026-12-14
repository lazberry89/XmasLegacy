package org.lazberry.xmaslegacy.gacha;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.annotation.ConsumableClass;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ItemBuilder;
import org.lazberry.xmaslegacy.utils.ReadOnlyGui;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The opening animation. The middle slot flips through what the bundle can give, slowing down until it lands on the
 * result, which was drawn before the window opened. Around it, glass ripples out from the middle in the bundle's
 * grade colour; on landing it turns the result's colour. Closing the window early just skips to the end.
 */
@ConsumableClass
public class GachaRollInterface implements ReadOnlyGui {
	protected static final int CENTER = 13;
	/** Ticks between flips, slowest last. About 4.5 seconds in all. */
	protected static final int[] FLIP_DELAYS = {1, 1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 3, 3, 3, 4, 4, 5, 6, 7, 9, 11, 14};
	private static final Map<GachaGrade, Material> PANES = Map.of(
			GachaGrade.NORMAL, Material.LIGHT_GRAY_STAINED_GLASS_PANE,
			GachaGrade.RARE, Material.LIME_STAINED_GLASS_PANE,
			GachaGrade.MYTHIC, Material.RED_STAINED_GLASS_PANE,
			GachaGrade.LEGENDARY, Material.YELLOW_STAINED_GLASS_PANE,
			GachaGrade.ULTIMATE, Material.PURPLE_STAINED_GLASS_PANE);

	protected final @NotNull XmasLegacy plugin;
	protected final @NotNull Inventory inv;
	private final @NotNull BundleType type;
	protected final @NotNull Gacha result;
	private final @NotNull List<Gacha> pool;
	private final @NotNull Runnable reward;
	private BukkitTask task;
	private boolean finished;

	public GachaRollInterface(@NotNull XmasLegacy plugin, @NotNull BundleType type, @NotNull Gacha result,
							  @NotNull List<Gacha> pool, @NotNull Runnable reward) {
		this.plugin = plugin;
		this.type = type;
		this.result = result;
		this.pool = pool.isEmpty() ? List.of(result) : pool;
		this.reward = reward;
		this.inv = Bukkit.createInventory(this, 27, ColorUtils.chat(title(type)));
	}

	protected @NotNull String title(@NotNull BundleType type) {
		return type.getGrade().getColor() + type.getKor() + " &8개봉 중...";
	}

	/** The glass around the items, redrawn every other tick. */
	protected void background(int step) {
		wave(step, type.getGrade());
	}

	/** Brings the next item in; flip 0 is the window as it opens. */
	protected void flip(int flip) {
		inv.setItem(CENTER, randomShown());
	}

	protected void flipSound(@NotNull Player player, float progress) {
		player.playSound(player, Sound.BLOCK_NOTE_BLOCK_HAT, 0.7f, 0.6f + 1.2f * progress); // rises as it slows
	}

	/** The window and sounds once the result is in the middle. */
	protected void land(@NotNull Player player) {
		inv.setItem(CENTER, result.getShowItem());
		ItemStack pane = pane(result.getGrade());
		for (int slot = 0; slot < inv.getSize(); slot++) if (slot != CENTER) inv.setItem(slot, pane);
		player.playSound(player, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 1f, 1.2f);
	}

	public void open(@NotNull Player player) {
		background(0);
		flip(0);
		player.openInventory(inv);

		int[] nextFlipAt = {FLIP_DELAYS[0]};
		int[] flip = {0};
		int[] tick = {0};
		task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
			tick[0]++;
			if (tick[0] % 2 == 0) background(tick[0] / 2);
			if (tick[0] < nextFlipAt[0]) return;

			flip[0]++;
			if (flip[0] >= FLIP_DELAYS.length) {
				finish(player);
				return;
			}
			flip(flip[0]);
			flipSound(player, (float) flip[0] / FLIP_DELAYS.length);
			nextFlipAt[0] = tick[0] + FLIP_DELAYS[flip[0]];
		}, 1, 1);
	}

	/** Lands on the result and pays out. Safe to call more than once; only the first does anything. */
	public void finish(@NotNull Player player) {
		if (finished) return;
		finished = true;
		if (task != null) task.cancel();

		land(player);
		reward.run();
	}

	/** Rings spread out from the middle: a white crest, then the colour, then dark. */
	private void wave(int step, @NotNull GachaGrade grade) {
		ItemStack crest = paneOf(Material.WHITE_STAINED_GLASS_PANE);
		ItemStack body = pane(grade);
		ItemStack dark = paneOf(Material.BLACK_STAINED_GLASS_PANE);
		for (int slot = 0; slot < inv.getSize(); slot++) {
			if (slot == CENTER) continue;
			int ring = Math.abs(slot % 9 - 4) + Math.abs(slot / 9 - 1);
			int phase = Math.floorMod(step - ring, 5);
			inv.setItem(slot, phase == 0 ? crest : phase <= 2 ? body : dark);
		}
	}

	protected @NotNull Gacha random() {
		return pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
	}

	private @NotNull ItemStack randomShown() {
		return random().getShowItem();
	}

	private @NotNull ItemStack pane(@NotNull GachaGrade grade) {
		return paneOf(PANES.get(grade));
	}

	protected @NotNull ItemStack paneOf(@NotNull Material material) {
		return ItemBuilder.of(plugin, material).setName(ColorUtils.chat(" ")).hideAllFlags().build();
	}

	@Override
	public @NotNull Inventory getInventory() {
		return inv;
	}
}
