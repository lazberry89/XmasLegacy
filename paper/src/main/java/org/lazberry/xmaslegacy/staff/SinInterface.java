package org.lazberry.xmaslegacy.staff;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.annotation.ConsumableClass;
import org.lazberry.xmaslegacy.sin.SinLevel;
import org.lazberry.xmaslegacy.sin.SinManager;
import org.lazberry.xmaslegacy.user.User;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ItemBuilder;

/** Shows a player's sin points with buttons to raise, lower and reset them. */
@ConsumableClass
public class SinInterface implements InventoryHolder {
	private static final int INFO = 13;
	private static final int RESET = 22;

	private final XmasLegacy plugin;
	private final SinManager sinManager;
	private final Player target;
	private final User user;
	private final Inventory inv;

	public SinInterface(@NotNull XmasLegacy plugin, @NotNull SinManager sinManager, @NotNull Player target, @NotNull User user) {
		this.plugin = plugin;
		this.sinManager = sinManager;
		this.target = target;
		this.user = user;
		this.inv = Bukkit.createInventory(this, 27, ColorUtils.chat("&8" + target.getName() + "의 벌점"));
		for (int slot = 0; slot < inv.getSize(); slot++) {
			int step = step(slot);
			if (step > 0) inv.setItem(slot, button(Material.RED_DYE, "&c벌점 +" + step));
			else if (step < 0) inv.setItem(slot, button(Material.LIME_DYE, "&a벌점 " + step));
		}
		inv.setItem(RESET, button(Material.BARRIER, "&f벌점 초기화"));
		render();
	}

	/** Points a slot's button adds; 0 if it is no such button. */
	private static int step(int slot) {
		return switch (slot) {
			case 10 -> -10;
			case 11 -> -1;
			case 15 -> 1;
			case 16 -> 10;
			default -> 0;
		};
	}

	private ItemStack button(Material material, String name) {
		return ItemBuilder.of(plugin, material).name(ColorUtils.chat(name)).build();
	}

	private void render() {
		int points = user.getSinPoints();
		inv.setItem(INFO, ItemBuilder.of(plugin, Material.PAPER)
				.name(ColorUtils.chat("&e" + target.getName()))
				.lore(ColorUtils.chat("&7벌점: &c" + points + "&7 / 100"),
						ColorUtils.chat("&7단계: &f" + SinLevel.getLevelByAmount(Math.clamp(points, 0, 100))))
				.build());
	}

	/** @return whether the slot was a button */
	public boolean click(int slot) {
		int step = step(slot);
		if (step > 0) sinManager.addSinPoints(target, step);
		else if (step < 0) user.reduceSinPoints(-step);
		else if (slot == RESET) sinManager.clearPoints(target.getUniqueId());
		else return false;
		render();
		return true;
	}

	public @NotNull Player target() {
		return target;
	}

	public int points() {
		return user.getSinPoints();
	}

	@Override
	public @NotNull Inventory getInventory() {
		return inv;
	}
}
