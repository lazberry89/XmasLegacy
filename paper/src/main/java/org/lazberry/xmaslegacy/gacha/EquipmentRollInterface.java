package org.lazberry.xmaslegacy.gacha;

import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.annotation.ConsumableClass;

import java.util.List;

/**
 * The equipment skin box's opening. The tickets run through the middle row like a conveyor belt, right to left, and the
 * result rolls in with them and stops under the marks. An aurora of glass drifts along above and below; on landing it
 * lights up with a smith's hammer and sparks around the player.
 */
@ConsumableClass
public class EquipmentRollInterface extends GachaRollInterface {
	private static final int ROW_START = 9;
	private static final int ROW_END = 17;
	/** The result enters at the right end on this flip, so the last shift, on landing, puts it in the middle. */
	static final int RESULT_FLIP = FLIP_DELAYS.length - (ROW_END - CENTER);
	private static final Material[] AURORA = {
			Material.LIME_STAINED_GLASS_PANE, Material.CYAN_STAINED_GLASS_PANE, Material.LIGHT_BLUE_STAINED_GLASS_PANE,
			Material.BLUE_STAINED_GLASS_PANE, Material.PURPLE_STAINED_GLASS_PANE, Material.MAGENTA_STAINED_GLASS_PANE,
			Material.PINK_STAINED_GLASS_PANE};

	public EquipmentRollInterface(@NotNull XmasLegacy plugin, @NotNull BundleType type, @NotNull Gacha result,
								  @NotNull List<Gacha> pool, @NotNull Runnable reward) {
		super(plugin, type, result, pool, reward);
	}

	@Override
	protected @NotNull String title(@NotNull BundleType type) {
		return "&3&l" + type.getKor() + " &8개봉 중...";
	}

	@Override
	protected void background(int step) {
		for (int column = 0; column < 9; column++) {
			// The marks over and under the middle stay still, so the eye has where the belt will stop.
			boolean mark = column == 4;
			inv.setItem(column, paneOf(mark ? Material.WHITE_STAINED_GLASS_PANE : aurora(column + step / 2)));
			inv.setItem(18 + column, paneOf(mark ? Material.WHITE_STAINED_GLASS_PANE : aurora(column + step / 2 + 3)));
		}
	}

	private static @NotNull Material aurora(int i) {
		return AURORA[Math.floorMod(i, AURORA.length)];
	}

	@Override
	protected void flip(int flip) {
		if (flip == 0) {
			for (int slot = ROW_START; slot <= ROW_END; slot++) inv.setItem(slot, random().getItem());
			return;
		}
		shift(flip == RESULT_FLIP ? result.getItem() : random().getItem());
	}

	private void shift(@NotNull ItemStack entering) {
		for (int slot = ROW_START; slot < ROW_END; slot++) inv.setItem(slot, inv.getItem(slot + 1));
		inv.setItem(ROW_END, entering);
	}

	@Override
	protected void flipSound(@NotNull Player player, float progress) {
		player.playSound(player, Sound.BLOCK_NOTE_BLOCK_CHIME, 0.6f, 0.7f + 0.9f * progress);
	}

	@Override
	protected void land(@NotNull Player player) {
		shift(random().getItem());
		inv.setItem(CENTER, result.getItem()); // already there, unless the window was closed early
		for (int column = 0; column < 9; column++) {
			ItemStack pane = paneOf(column % 2 == 0 ? Material.WHITE_STAINED_GLASS_PANE : Material.LIGHT_BLUE_STAINED_GLASS_PANE);
			inv.setItem(column, pane);
			inv.setItem(18 + column, pane);
		}
		player.playSound(player, Sound.BLOCK_SMITHING_TABLE_USE, 1f, 1f);
		player.playSound(player, Sound.ENTITY_FIREWORK_ROCKET_TWINKLE, 0.8f, 1.2f);
		player.getWorld().spawnParticle(Particle.END_ROD, player.getLocation().add(0, 1.2, 0), 40, 0.5, 0.7, 0.5, 0.06);
		player.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, player.getLocation().add(0, 1.2, 0), 25, 0.6, 0.6, 0.6, 0.1);
	}
}
