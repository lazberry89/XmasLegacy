package org.lazberry.xmaslegacy.role.shop.role.miner;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.balance.Balance;
import org.lazberry.xmaslegacy.role.shop.role.RoleShop;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.InventoryHelper;
import org.lazberry.xmaslegacy.utils.ItemBuilder;
import org.lazberry.xmaslegacy.utils.ReadOnlyGui;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Sells minerals for more than the miner shop pays. Raw iron and raw gold are left out: a master miner could get
 * more for the smelted ingot than they cost.
 */
public class MinerBuyingShop implements ReadOnlyGui {
	private static final int STACK = 64;
	private static final Map<Integer, Good> GOODS = new LinkedHashMap<>();

	private record Good(Material material, Balance.Num price) {}

	static {
		good(10, Material.COAL, 195);
		good(11, Material.REDSTONE, 150);
		good(12, Material.LAPIS_LAZULI, 150);
		good(13, Material.QUARTZ, 315);
		good(14, Material.IRON_INGOT, 960);
		good(15, Material.GOLD_INGOT, 1_590);
		good(16, Material.DIAMOND, 8_500);
		good(19, Material.EMERALD, 13_600);
		good(20, Material.NETHERITE_SCRAP, 80_000);
		good(21, Material.NETHERITE_INGOT, 300_000);
	}

	private final MinerSellingShop selling;
	private final Inventory inv;

	public MinerBuyingShop(MinerSellingShop selling) {
		this.selling = selling;
		this.inv = Bukkit.createInventory(this, 36, ColorUtils.chat("광물 구매"));
		var bg = InventoryHelper.background();
		for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, bg);
		inv.setItem(0, InventoryHelper.back());
	}

	private static void good(int slot, Material material, int price) {
		GOODS.put(slot, new Good(material, Balance.of("role-shop.miner-buy." + material.name(), price)));
	}

	public static boolean sells(@NotNull Material material) {
		return GOODS.values().stream().anyMatch(g -> g.material == material);
	}

	/** Never below what a master miner sells it for, whatever balance.yml says. */
	static long price(int sellPrice, int price) {
		return Math.max(price, RoleShop.maxSellValue(sellPrice));
	}

	private long price(Good good) {
		return price(selling.price(good.material), good.price.getAsInt());
	}

	@Override
	public @NotNull Inventory getInventory() {
		GOODS.forEach((slot, good) -> inv.setItem(slot, ItemBuilder.of(XmasLegacy.getInstance(), good.material)
				.lore(ColorUtils.chat("&7클릭하여 1개, 쉬프트+클릭하여 64개 구매하세요."),
						ColorUtils.chat(String.format("&7가격: &6%,d$", price(good))))
				.hideAllFlags().build()));
		return inv;
	}

	void buy(Player p, UserManager users, int slot, boolean stack) {
		Good good = GOODS.get(slot);
		if (good == null) return;
		int amount = stack ? STACK : 1;
		long cost = price(good) * amount;
		if (cost > Integer.MAX_VALUE || !users.withdraw(p.getUniqueId(), (int) cost)) {
			p.playSound(p, Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
			InfoUtils.error(p, String.format("잔액이 부족합니다. (%,d$ 필요)", cost));
			return;
		}
		InventoryHelper.giveItemOrDrop(p, new ItemStack(good.material, amount));
		p.playSound(p, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f);
		InfoUtils.info(p, String.format("%d개를 %,d$에 구매하였습니다.", amount, cost));
	}
}
