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
	private static final int CENTER = 13;
	/** Ticks between flips, slowest last. About 4.5 seconds in all. */
	private static final int[] FLIP_DELAYS = {1, 1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 3, 3, 3, 4, 4, 5, 6, 7, 9, 11, 14};
	private static final Map<GachaGrade, Material> PANES = Map.of(
			GachaGrade.NORMAL, Material.LIGHT_GRAY_STAINED_GLASS_PANE,
			GachaGrade.RARE, Material.LIME_STAINED_GLASS_PANE,
			GachaGrade.MYTHIC, Material.RED_STAINED_GLASS_PANE,
			GachaGrade.LEGENDARY, Material.YELLOW_STAINED_GLASS_PANE,
			GachaGrade.ULTIMATE, Material.PURPLE_STAINED_GLASS_PANE);

	private final @NotNull XmasLegacy plugin;
	private final @NotNull Inventory inv;
	private final @NotNull BundleType type;
	private final @NotNull Gacha result;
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
		this.inv = Bukkit.createInventory(this, 27, ColorUtils.chat(type.getGrade().getColor() + type.getKor() + " &8개봉 중..."));
	}

	public void open(@NotNull Player player) {
		wave(0, type.getGrade());
		inv.setItem(CENTER, randomShown());
		player.openInventory(inv);

		int[] nextFlipAt = {FLIP_DELAYS[0]};
		int[] flip = {0};
		int[] tick = {0};
		task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
			tick[0]++;
			if (tick[0] % 2 == 0) wave(tick[0] / 2, type.getGrade());
			if (tick[0] < nextFlipAt[0]) return;

			flip[0]++;
			if (flip[0] >= FLIP_DELAYS.length) {
				finish(player);
				return;
			}
			inv.setItem(CENTER, randomShown());
			float pitch = 0.6f + 1.2f * flip[0] / FLIP_DELAYS.length; // rises as it slows
			player.playSound(player, Sound.BLOCK_NOTE_BLOCK_HAT, 0.7f, pitch);
			nextFlipAt[0] = tick[0] + FLIP_DELAYS[flip[0]];
		}, 1, 1);
	}

	/** Lands on the result and pays out. Safe to call more than once; only the first does anything. */
	public void finish(@NotNull Player player) {
		if (finished) return;
		finished = true;
		if (task != null) task.cancel();

		inv.setItem(CENTER, result.getShowItem());
		ItemStack pane = pane(result.getGrade());
		for (int slot = 0; slot < inv.getSize(); slot++) if (slot != CENTER) inv.setItem(slot, pane);
		player.playSound(player, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 1f, 1.2f);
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

	private @NotNull ItemStack randomShown() {
		return pool.get(ThreadLocalRandom.current().nextInt(pool.size())).getShowItem();
	}

	private @NotNull ItemStack pane(@NotNull GachaGrade grade) {
		return paneOf(PANES.get(grade));
	}

	private @NotNull ItemStack paneOf(@NotNull Material material) {
		return ItemBuilder.of(plugin, material).setName(ColorUtils.chat(" ")).hideAllFlags().build();
	}

	@Override
	public @NotNull Inventory getInventory() {
		return inv;
	}
}
