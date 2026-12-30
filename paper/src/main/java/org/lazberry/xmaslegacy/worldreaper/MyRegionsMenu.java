package org.lazberry.xmaslegacy.worldreaper;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.annotation.ConsumableClass;
import org.lazberry.xmaslegacy.prefix.PrefixInterface;
import org.lazberry.xmaslegacy.region.Region;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ItemBuilder;
import org.lazberry.xmaslegacy.utils.ReadOnlyGui;

import java.util.List;

/** The player's own regions in the order they were bought, page by page; a click goes there. */
@ConsumableClass
public class MyRegionsMenu implements ReadOnlyGui {
	private static final int PAGE = 45;
	static final int BACK_SLOT = 49;

	private final int page;
	private final List<Region> shown;
	private final Inventory inv;

	public MyRegionsMenu(@NotNull Player p, @NotNull List<Region> regions, int page) {
		this.page = page;
		this.shown = regions.stream().skip((long) page * PAGE).limit(PAGE).toList();
		this.inv = PrefixInterface.window(this, p, page > 0, (page + 1) * PAGE < regions.size(), "내 구역 (" + regions.size() + ")");

		var plugin = XmasLegacy.getInstance();
		for (int i = 0; i < shown.size(); i++) {
			Region region = shown.get(i);
			inv.setItem(i, ItemBuilder.of(plugin, Material.GRASS_BLOCK)
					.name(ColorUtils.chat("&a내 구역 " + (page * PAGE + i + 1)))
					.lore(ColorUtils.chat("&7ID: &f" + region.getId()),
							ColorUtils.chat("&7좌표: &f" + ((region.getChunkX() << 4) + 8) + ", " + ((region.getChunkZ() << 4) + 8)),
							ColorUtils.chat("&f클릭 &7- 이동"))
					.build());
		}
		inv.setItem(BACK_SLOT, ItemBuilder.of(plugin, Material.OAK_DOOR).name(ColorUtils.chat("&7&l뒤로 가기")).build());
	}

	int page() {
		return page;
	}

	@Nullable Region at(int rawSlot) {
		return rawSlot >= 0 && rawSlot < shown.size() ? shown.get(rawSlot) : null;
	}

	@Override
	public @NotNull Inventory getInventory() {
		return inv;
	}
}
