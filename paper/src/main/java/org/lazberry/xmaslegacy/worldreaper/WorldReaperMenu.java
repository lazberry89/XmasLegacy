package org.lazberry.xmaslegacy.worldreaper;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.annotation.ConsumableClass;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ItemBuilder;
import org.lazberry.xmaslegacy.utils.ReadOnlyGui;
import org.lazberry.xmaslegacy.worldreaper.WorldReaperManager.Waypoint;

import java.util.ArrayList;
import java.util.List;

/** Every waypoint in order: unlocked ones as beacons to click, the rest hidden. */
@ConsumableClass
public class WorldReaperMenu implements ReadOnlyGui {
	private final List<Waypoint> slots = new ArrayList<>();
	private final Inventory inv;

	public WorldReaperMenu(@NotNull WorldReaperManager manager, @NotNull Player p) {
		List<String> unlocked = manager.unlocked(p);
		// shortcut: one page of 54, add paging if more waypoints are ever registered
		manager.waypoints().stream().limit(54).forEach(slots::add);
		long found = slots.stream().filter(w -> unlocked.contains(w.id())).count();
		int rows = Math.max(1, (slots.size() + 8) / 9);
		this.inv = Bukkit.createInventory(this, rows * 9, ColorUtils.chat("&8월드리퍼 &7(" + found + "/" + slots.size() + ")"));

		var plugin = XmasLegacy.getInstance();
		for (int i = 0; i < slots.size(); i++) {
			Waypoint w = slots.get(i);
			if (unlocked.contains(w.id())) {
				Location loc = w.beacon();
				inv.setItem(i, ItemBuilder.of(plugin, Material.BEACON)
						.name(ColorUtils.chat("&b" + w.name()))
						.lore(ColorUtils.chat("&7" + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ()),
								ColorUtils.chat("&f클릭 &7- 이동"))
						.build());
			} else {
				inv.setItem(i, ItemBuilder.of(plugin, Material.GRAY_DYE)
						.name(ColorUtils.chat("&8???"))
						.lore(ColorUtils.chat("&7이 장소의 신호기 근처에 가면 해금됩니다."))
						.build());
			}
		}
	}

	/** The waypoint at a slot of this window, unlocked or not. */
	public @Nullable Waypoint at(int rawSlot) {
		return rawSlot >= 0 && rawSlot < slots.size() ? slots.get(rawSlot) : null;
	}

	@Override
	public @NotNull Inventory getInventory() {
		return inv;
	}
}
