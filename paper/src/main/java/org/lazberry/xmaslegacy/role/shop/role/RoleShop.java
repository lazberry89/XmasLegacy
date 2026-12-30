package org.lazberry.xmaslegacy.role.shop.role;

import org.bukkit.inventory.Inventory;
import org.lazberry.xmaslegacy.utils.ItemBuilder;
import org.lazberry.xmaslegacy.XmasLegacy;
import java.util.Locale;
import org.lazberry.xmaslegacy.balance.Balance;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.prefix.RoleMastery;
import org.lazberry.xmaslegacy.roles.ServerRoles;
import org.lazberry.xmaslegacy.utils.ColorUtils;

import org.bukkit.inventory.ItemStack;
import org.lazberry.xmaslegacy.advancement.Advancements;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.user.User;
import org.lazberry.xmaslegacy.utils.UserHandler;

public abstract class RoleShop {
	private final ShopRecord[] records = new ShopRecord[54];

	private record ShopRecord(Material material, Balance.Num price) {}

	public abstract @NotNull Inventory getInventory();

	/** Puts {@code material} up for sale at the price in balance.yml, {@code price} until it is changed there. */
	protected void goods(int slot, Material material, int price) {
		records[slot] = new ShopRecord(material, Balance.of("role-shop." + role().name().toLowerCase(Locale.ROOT) + "." + material.name(), price));
	}

	/** What this shop pays for {@code material} without any bonus. */
	public int price(@NotNull Material material) {
		for (var record : records) if (record != null && record.material == material) return record.price.getAsInt();
		throw new IllegalArgumentException(material + " is not sold here");
	}

	protected void drawGoods(Inventory inv) {
		for (int slot = 0; slot < records.length; slot++) {
			if (records[slot] == null) continue;
			inv.setItem(slot, ItemBuilder.of(XmasLegacy.getInstance(), records[slot].material)
					.lore(
							ColorUtils.chat("&7클릭하여 판매하세요!"),
							ColorUtils.chat(String.format("&7가격: &6%,d$", records[slot].price.getAsInt()))
					)
					.hideAllFlags()
					.build());
		}
	}

	/** The job whose own goods this shop buys; that job sells here with a bonus (see {@link #sellValue}). */
	protected abstract ServerRoles role();

	/**
	 * What {@code user} gets for goods worth {@code base}: the shop's own job earns +10%, and +2.5% more per mastery
	 * step above BEGINNER (up to +30% at INFINITE). This is what makes job mastery pay.
	 */
	public static long sellValue(@NotNull User user, @NotNull ServerRoles shopRole, long base) {
		if (user.getRole() != shopRole) return base;
		return Math.round(base * (1 + bonus(user)));
	}

	/** The most {@link #sellValue} pays for goods worth {@code base}. */
	public static long maxSellValue(long base) {
		return Math.round(base * (1 + bonus(RoleMastery.values()[RoleMastery.values().length - 1])));
	}

	private static double bonus(User user) {
		return bonus(user.getMastery());
	}

	private static double bonus(RoleMastery mastery) {
		return Balance.ROLE_BONUS.getAsDouble() + Balance.ROLE_BONUS_PER_MASTERY.getAsDouble() * mastery.ordinal();
	}

	/** Tells the seller when the job bonus applied. */
	public static void showBonus(@NotNull Player p, @NotNull User user, @NotNull ServerRoles shopRole) {
		if (user.getRole() != shopRole) return;
		int percent = (int) Math.round(bonus(user) * 100);
		p.sendActionBar(ColorUtils.chat("&a" + shopRole.getKor() + " 직업 보너스 &f+" + percent + "% &7(" + user.getMastery().name() + ")"));
	}

	/** Custom items share their material with ordinary ones; they must not be sold as those. */
	public static boolean isPlain(@Nullable ItemStack item, Material material) {
		return item != null && item.getType() == material && item.getPersistentDataContainer().isEmpty();
	}

	private static int countPlain(Player p, Material material) {
		int count = 0;
		for (ItemStack item : p.getInventory().getStorageContents())
			if (isPlain(item, material)) count += item.getAmount();
		return count;
	}

	private static boolean removePlain(Player p, Material material, int amount) {
		if (countPlain(p, material) < amount) return false;
		var contents = p.getInventory().getStorageContents();
		for (int i = 0; i < contents.length && amount > 0; i++) {
			if (!isPlain(contents[i], material)) continue;
			int taken = Math.min(amount, contents[i].getAmount());
			amount -= taken;
			contents[i] = taken == contents[i].getAmount() ? null : contents[i].asQuantity(contents[i].getAmount() - taken);
		}
		p.getInventory().setStorageContents(contents);
		return true;
	}

	public void tryPurchase(@Nullable Player p, @Nullable User user, int slot, boolean shift) {
		if (p == null) return;
		if (user == null) {
			UserHandler.loadUser(p, true);
			return;
		}
		var record = records[slot];
		if (record == null) return;

		Material material = record.material;
		int price = record.price.getAsInt();
		int amount = 1;

		if (shift) amount = countPlain(p, material);
		if (amount <= 0) return;
		if (removePlain(p, material, amount)) {
			p.playSound(p, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f);
			user.addDollars(sellValue(user, role(), (long) price * amount));
			showBonus(p, user, role());
			Advancements.grant(p, "earn_money");
			if (user.hasRole()) Advancements.grant(p, "use_role_shop");
		} else p.playSound(p, Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
	}
}
