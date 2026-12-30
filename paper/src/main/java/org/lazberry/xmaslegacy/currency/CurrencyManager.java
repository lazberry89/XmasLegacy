package org.lazberry.xmaslegacy.currency;

import io.th0rgal.oraxen.api.OraxenItems;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.Constants;
import org.lazberry.xmaslegacy.EconomyManager;
import org.lazberry.xmaslegacy.utils.ItemBuilder;
import org.lazberry.xmaslegacy.utils.KeyUtils;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.ServerType;

import java.util.UUID;

@Components.Exclude(type = ServerType.LOBBY)
public class CurrencyManager {
	private final @NotNull EconomyManager em;

	@Inject
	public CurrencyManager(@NotNull EconomyManager em) {
		this.em = em;
	}

	public static @NotNull ItemStack currency(@NotNull XmasLegacy plugin) {
		return currency(plugin, 100);
	}

	/** One note worth {@code value}. */
	public static @NotNull ItemStack currency(@NotNull XmasLegacy plugin, int value) {
		var builder = OraxenItems.getItemById("money");
		var item = builder == null ? new ItemStack(Material.GOLD_INGOT) : builder.build();

		return ItemBuilder.of(plugin, item)
				.name(ColorUtils.chat("&6&l" + String.format("%,d", value) + "$"))
				.lore(ColorUtils.chat("&7&l현금으로 사용 가능하며, 우클릭시 다시 입금됩니다."))
				.setGlint(true)
				.setTag("money", value)
				.setMaxStackSize(Constants.MAX_CURRENCY_STACK)
				.build().clone();
	}

	/** What the whole stack is worth. */
	public static long worth(@NotNull ItemStack money) {
		Double value = KeyUtils.get(money, KeyUtils.get("money"), PersistentDataType.DOUBLE); // setTag stores an int as a double
		return value == null ? 0 : value.longValue() * money.getAmount();
	}

	public static boolean isMoney(ItemStack item) {
		return KeyUtils.hasKey(item, KeyUtils.get("money"));
	}

	public void currencyToBank(@NotNull UUID uuid, @NotNull ItemStack money) {
		long worth = worth(money);
		if (worth > 0 && em.deposit(uuid, worth)) money.setAmount(0);
	}
}
