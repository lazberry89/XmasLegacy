package org.lazberry.xmaslegacy.shop.goods;

import lombok.Data;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.inventory.ItemStack;
import org.lazberry.xmaslegacy.utils.ColorUtils;

@Data
public class Goods {
	/** Unlimited stock; goods saved before stock existed load as this. */
	public static final int UNLIMITED = -1;

	/** The id: config key and the tag on the showcase entities, so it never changes. */
	private final String name;
	private final ItemStack item;
	private int initialPrice;
	private final boolean changeName;
	private int price;
	/** What players see; the id until an admin renames it. */
	private String displayName;
	/** Left to sell: UNLIMITED, 0 = not for sale, or a count. */
	private int stock = UNLIMITED;

	public Goods(String name, ItemStack item, int initialPrice, boolean changeName) {
		this.name = name;
		this.item = item;
		this.initialPrice = initialPrice;
		this.price = initialPrice;
		this.changeName = changeName;
		setDisplayName(name);
	}

	public void setDisplayName(String displayName) {
		this.displayName = displayName;
		if (changeName) item.editMeta(m -> m.displayName(ColorUtils.chat(displayName)));
	}

	/** Sets the base price; any discount on top of it is dropped. */
	public void setBasePrice(int price) {
		this.initialPrice = price;
		this.price = price;
	}

	public boolean isUnlimited() {
		return stock < 0;
	}

	public boolean isOnSale() {
		return stock != 0;
	}

	/** Whether this many can be sold now. */
	public boolean canSell(int amount) {
		return amount > 0 && (isUnlimited() || amount <= stock);
	}

	public void consume(int amount) {
		if (!isUnlimited()) stock = Math.max(0, stock - amount);
	}

	public Goods(String name, ItemStack item, int initialPrice) {
		this(name, item, initialPrice, false);
	}

	public boolean isDiscounted() {
		return initialPrice > price;
	}

	public boolean isIncreased() {
		return price > initialPrice;
	}

	public int changePrice(double percent) {
		price = (int) (percent * price);
		return price;
	}

	public NamedTextColor getColorByRate() {
		if (isDiscounted()) return NamedTextColor.BLUE;
		if (isIncreased()) return NamedTextColor.RED;
		return NamedTextColor.GREEN;
	}
}
