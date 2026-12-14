package org.lazberry.xmaslegacy.gacha;

import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.annotation.ConsumableClass;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ItemBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * The prizes of one bundle (one grade), editable: admins put items in or take them out, 45 per page.
 * The bottom row holds the page arrows. {@link GachaListener} saves the whole list when the window closes.
 */
@ConsumableClass
public class GachaStockInterface implements InventoryHolder {
	public static final int PAGE_SIZE = 45;
	public static final int PREV_SLOT = 45;
	public static final int NEXT_SLOT = 53;

	private final @NotNull XmasLegacy plugin;
	private final @NotNull Inventory inv;
	private final @NotNull @Getter BundleType bundleType;
	/** Every item of this bundle across all pages, in order. */
	private final @NotNull @Getter List<ItemStack> items;
	private int page;

	public GachaStockInterface(@NotNull XmasLegacy plugin, @NotNull BundleType type, @NotNull GachaManager gm) {
		this.plugin = plugin;
		this.bundleType = type;
		this.items = new ArrayList<>(gm.getAllSorted(type).stream().map(Gacha::getItem).toList());
		this.inv = Bukkit.createInventory(this, 54, ColorUtils.chat(type.isSeparate() ? "&8" + type.getKor()
				: String.format("&8%s · %s%s", type.getKor(), type.getGrade().getColor(), type.getGrade().getKey())));
		render();
	}

	/** The last page is one past the full ones, so a full last page always leaves an empty page to add to. */
	private int lastPage() {
		return items.size() / PAGE_SIZE;
	}

	/** Copies the visible page back into {@link #items}. Call before turning the page and on close. */
	public void commitPage() {
		int from = Math.min(page * PAGE_SIZE, items.size());
		int to = Math.min(from + PAGE_SIZE, items.size());
		List<ItemStack> shown = new ArrayList<>();
		for (int slot = 0; slot < PAGE_SIZE; slot++) {
			ItemStack it = inv.getItem(slot);
			if (it != null && !it.getType().isAir()) shown.add(it.clone());
		}
		items.subList(from, to).clear();
		items.addAll(from, shown);
		page = Math.min(page, lastPage());
	}

	public boolean isFirstPage() {
		return page == 0;
	}

	public void turn(int delta) {
		commitPage();
		int target = Math.clamp(page + delta, 0, lastPage());
		if (target == page) return;
		page = target;
		render();
	}

	private void render() {
		inv.clear();
		for (int i = 0; i < PAGE_SIZE && page * PAGE_SIZE + i < items.size(); i++)
			inv.setItem(i, items.get(page * PAGE_SIZE + i));

		ItemStack filler = ItemBuilder.of(plugin, Material.BLACK_STAINED_GLASS_PANE).setName(ColorUtils.chat(" ")).hideAllFlags().build();
		for (int slot = PAGE_SIZE; slot < 54; slot++) inv.setItem(slot, filler);
		String where = String.format("&7(%d / %d 페이지 · 총 %d개)", page + 1, lastPage() + 1, items.size());
		inv.setItem(PREV_SLOT, ItemBuilder.of(plugin, Material.ARROW)
				.setName(ColorUtils.chat(page > 0 ? "&f&l◀ 이전 페이지" : "&f&l◀ 번들 선택으로")).setLore(ColorUtils.chat(where)).hideAllFlags().build());
		inv.setItem(NEXT_SLOT, ItemBuilder.of(plugin, Material.ARROW)
				.setName(ColorUtils.chat(page < lastPage() ? "&f&l다음 페이지 ▶" : "&8마지막 페이지예요 ▶")).setLore(ColorUtils.chat(where)).hideAllFlags().build());
	}

	@Override
	public @NotNull Inventory getInventory() {
		return this.inv;
	}
}
