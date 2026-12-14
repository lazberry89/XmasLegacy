package org.lazberry.xmaslegacy.shop.showcase;

import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.annotation.ConsumableClass;
import org.lazberry.xmaslegacy.shop.goods.Goods;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ItemBuilder;
import org.lazberry.xmaslegacy.utils.ReadOnlyGui;

import java.util.List;

/** The goods of a set to pick from; a click opens the purchase window of the one picked. */
@ConsumableClass
public class ShowCaseSetInterface implements ReadOnlyGui {
	/** One window without pages. */
	public static final int MAX_GOODS = 54;

	private final @NotNull Inventory inventory;
	private final @NotNull List<Goods> choices;
	/** Bedrock players sneak to buy instead of seeing the info; kept from the click on the showcase. */
	private final @Getter boolean sneaking;

	public ShowCaseSetInterface(@NotNull ShowCase showCase, boolean sneaking) {
		this.choices = showCase.getChoices();
		this.sneaking = sneaking;
		int rows = Math.min(6, (choices.size() + 8) / 9);
		this.inventory = Bukkit.createInventory(this, rows * 9, ColorUtils.chat("&0" + showCase.getId().replace('_', ' ') + " 선택"));
		for (int i = 0; i < Math.min(choices.size(), inventory.getSize()); i++) {
			Goods g = choices.get(i);
			if (g.getItem().isEmpty()) continue;
			inventory.setItem(i, ItemBuilder.of(XmasLegacy.getInstance(), g.getItem())
					.name(ColorUtils.chat("&f" + g.getDisplayName()))
					.lore(
							ColorUtils.chat(g.isOnSale() ? String.format("&7가격: &a%,d원", g.getPrice()) : "&c판매 중지"),
							ColorUtils.chat("&e클릭하여 선택"))
					.build());
		}
	}

	public @Nullable Goods goodsAt(int slot) {
		return slot >= 0 && slot < Math.min(choices.size(), inventory.getSize()) ? choices.get(slot) : null;
	}

	@Override
	public @NotNull Inventory getInventory() {
		return inventory;
	}
}
