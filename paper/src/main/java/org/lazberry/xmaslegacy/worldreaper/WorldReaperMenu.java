package org.lazberry.xmaslegacy.worldreaper;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.ConsumableClass;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ItemBuilder;
import org.lazberry.xmaslegacy.utils.ReadOnlyGui;
import org.lazberry.xmaslegacy.utils.ServerUtils;
import org.lazberry.xmaslegacy.worldreaper.WorldReaperManager.Waypoint;

import java.util.ArrayList;
import java.util.List;

/** Every waypoint in order: unlocked ones as beacons to click, the rest hidden. The other server (main or wild) comes last, and on wild the player's own regions too, open to all. */
@ConsumableClass
public class WorldReaperMenu implements ReadOnlyGui {
	private final List<Waypoint> slots = new ArrayList<>();
	private final int serverSlot;
	private final boolean wild = ServerUtils.is(ServerType.WILD);
	private final Inventory inv;

	public WorldReaperMenu(@NotNull WorldReaperManager manager, @NotNull Player p) {
		List<String> unlocked = manager.unlocked(p);
		// shortcut: one page of 52, the other server and the own regions, add paging if more waypoints are ever registered
		manager.waypoints().stream().limit(52).forEach(slots::add);
		long found = slots.stream().filter(w -> unlocked.contains(w.id())).count();
		this.serverSlot = slots.size();
		int rows = Math.max(1, (slots.size() + (wild ? 2 : 1) + 8) / 9);
		this.inv = Bukkit.createInventory(this, rows * 9, ColorUtils.chat("&8월드리퍼 &7(" + found + "/" + slots.size() + ")"));

		var plugin = XmasLegacy.getInstance();
		for (int i = 0; i < slots.size(); i++) {
			Waypoint w = slots.get(i);
			if (unlocked.contains(w.id())) {
				Location loc = w.beacon();
				inv.setItem(i, ItemBuilder.of(plugin, Material.BEACON)
						.name(ColorUtils.chat("&b" + w.name()))
						.lore(manager.lastSpot(p, w) != null ? ColorUtils.chat("&7마지막으로 있던 위치로 갑니다")
										: ColorUtils.chat("&7" + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ()),
								ColorUtils.chat("&f클릭 &7- 이동"))
						.build());
			} else {
				inv.setItem(i, ItemBuilder.of(plugin, Material.GRAY_DYE)
						.name(ColorUtils.chat("&8???"))
						.lore(ColorUtils.chat("&7이 장소의 신호기 근처에 가면 해금됩니다."))
						.build());
			}
		}
		inv.setItem(serverSlot, ItemBuilder.of(plugin, wild ? Material.BEACON : Material.GRASS_BLOCK)
				.name(ColorUtils.chat(wild ? "&b메인 서버" : "&a야생 서버"))
				.lore(ColorUtils.chat(wild ? "&7크리아 마을" : "&7야생에서 마지막으로 있던 위치로 갑니다"),
						ColorUtils.chat("&f클릭 &7- 이동"))
				.build());
		if (!wild) return;
		inv.setItem(serverSlot + 1, ItemBuilder.of(plugin, Material.GRASS_BLOCK)
				.name(ColorUtils.chat("&a내 구역"))
				.lore(ColorUtils.chat("&7내가 산 구역 목록에서 골라 이동합니다"),
						ColorUtils.chat("&f클릭 &7- 목록 열기"))
				.build());
	}

	public boolean isMyRegions(int rawSlot) {
		return wild && rawSlot == serverSlot + 1;
	}

	public boolean isOtherServer(int rawSlot) {
		return rawSlot == serverSlot;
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
