package org.lazberry.xmaslegacy.staff;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.annotation.ConsumableClass;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ItemBuilder;

import java.util.Objects;

/**
 * A player's whole inventory in a chest window, kept equal to the real one in both directions by {@link #sync()}.
 * Rows 1-3 are the storage, row 4 the hotbar, row 6 helmet, chestplate, leggings, boots and (slot 50) the off hand.
 */
@ConsumableClass
public class InventoryMirror implements InventoryHolder {
	static final int SIZE = 54;
	static final int REAL_SIZE = 41;

	private final Player target;
	private final Inventory inv;
	/** What both sides held after the last sync, by real slot. */
	private final ItemStack[] last = new ItemStack[REAL_SIZE];

	public InventoryMirror(@NotNull XmasLegacy plugin, @NotNull Player target) {
		this.target = target;
		this.inv = Bukkit.createInventory(this, SIZE, ColorUtils.chat("&8" + target.getName() + "의 인벤토리"));
		ItemStack filler = filler(plugin, Material.GRAY_STAINED_GLASS_PANE, " ");
		for (int slot = 0; slot < SIZE; slot++) if (realSlot(slot) < 0) inv.setItem(slot, filler);
		inv.setItem(40, filler(plugin, Material.WHITE_STAINED_GLASS_PANE, "&f▲ 핫바  &7|  &f▼ 투구·갑옷·바지·신발, 왼손"));
		sync();
	}

	private static ItemStack filler(XmasLegacy plugin, Material material, String name) {
		return ItemBuilder.of(plugin, material).name(ColorUtils.chat(name)).build();
	}

	/** The PlayerInventory slot shown in a window slot, or -1 for a filler. */
	static int realSlot(int slot) {
		if (slot < 0 || slot >= SIZE) return -1;
		if (slot < 27) return slot + 9; // storage
		if (slot < 36) return slot - 27; // hotbar
		if (slot >= 45 && slot < 49) return 39 - (slot - 45); // 39 helmet .. 36 boots
		return slot == 50 ? 40 : -1; // off hand
	}

	/** If the window changed since the last sync the staff's edit wins, else whatever the player has now. */
	static <T> @Nullable T merge(@Nullable T last, @Nullable T shown, @Nullable T real) {
		return Objects.equals(shown, last) ? real : shown;
	}

	/**
	 * Runs every tick and right before each click, so a click always acts on what the player really has.
	 * shortcut: a click reaches the player on the next tick; if the player moves that same item within that tick it
	 * can double. Closing the gap needs a server-internals container instead of a Bukkit inventory.
	 */
	public void sync() {
		PlayerInventory real = target.getInventory();
		for (int slot = 0; slot < SIZE; slot++) {
			int r = realSlot(slot);
			if (r < 0) continue;
			ItemStack shown = orNull(inv.getItem(slot));
			ItemStack now = orNull(real.getItem(r));
			ItemStack result = merge(last[r], shown, now);
			boolean toReal = !Objects.equals(result, now);
			boolean toWindow = !Objects.equals(result, shown);
			if (!toReal && !toWindow && Objects.equals(result, last[r])) continue;
			// getItem hands out live views of the slot, so keep a copy.
			ItemStack copy = result == null ? null : result.clone();
			if (toReal) real.setItem(r, copy);
			if (toWindow) inv.setItem(slot, copy);
			last[r] = copy;
		}
	}

	private static @Nullable ItemStack orNull(@Nullable ItemStack item) {
		return item == null || item.isEmpty() ? null : item;
	}

	@Override
	public @NotNull Inventory getInventory() {
		return inv;
	}
}
