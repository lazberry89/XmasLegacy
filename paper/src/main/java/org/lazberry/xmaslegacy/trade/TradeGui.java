package org.lazberry.xmaslegacy.trade;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.bags.BagMailbox;
import org.lazberry.xmaslegacy.prefix.PrefixInterface;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.InventoryHelper;
import org.lazberry.xmaslegacy.utils.ItemBuilder;

import java.util.Arrays;

/**
 * One player's window of a trade: their items on the left, a picture of the other's on the right.
 * The items lie in the window of whoever put them in until both have confirmed.
 */
@Slf4j
public class TradeGui implements InventoryHolder {
	static final int CONFIRM = 47, CANCEL = 49, THEIRS = 51;
	private static final int ACROSS = 5;
	/** After a change nobody can confirm for this long, so that nothing is swapped away under a click. */
	private static final long LOOK_MS = 1000;

	@Getter
	private final @NotNull Inventory inventory;
	private final @NotNull Player owner;
	private final @NotNull BagMailbox mailbox;
	private TradeGui other;
	private boolean confirmed, over;
	private long changedAt;

	private TradeGui(@NotNull Player owner, @NotNull Player with, @NotNull BagMailbox mailbox) {
		this.owner = owner;
		this.mailbox = mailbox;
		inventory = PrefixInterface.window(this, owner, false, false, "거래 - " + with.getName());
		for (int i = 0; i < 54; i++) if (i >= 45 || i % 9 == 4) inventory.setItem(i, PrefixInterface.bg());
		inventory.setItem(CANCEL, button(Material.BARRIER, "&c거래 취소", "&7올린 물건은 돌려받습니다."));
	}

	static void open(@NotNull Player a, @NotNull Player b, @NotNull BagMailbox mailbox) {
		var one = new TradeGui(a, b, mailbox);
		var two = new TradeGui(b, a, mailbox);
		one.other = two;
		two.other = one;
		one.drawButtons();
		two.drawButtons();
		a.openInventory(one.inventory);
		b.openInventory(two.inventory);
		// Another plugin may have refused one of the windows.
		if (a.getOpenInventory().getTopInventory().getHolder() != one || b.getOpenInventory().getTopInventory().getHolder() != two) one.cancel();
	}

	/** The slots the owner may put items in. */
	static boolean isOwn(int slot) {
		return slot >= 0 && slot < 45 && slot % 9 < 4;
	}

	boolean isOver() {
		return over;
	}

	/** Shift-click: vanilla would also use the other side's slots. */
	void put(@NotNull Inventory from, int slot) {
		ItemStack item = from.getItem(slot);
		if (item == null || item.isEmpty()) return;
		for (int i = 0; i < 45; i++) {
			if (!isOwn(i) || inventory.getItem(i) != null) continue;
			inventory.setItem(i, item);
			from.setItem(slot, null);
			return;
		}
	}

	/** Called while a click is still being carried out: the items are where they belong only a tick later. */
	void changed() {
		confirmed = other.confirmed = false;
		changedAt = other.changedAt = System.currentTimeMillis();
		Bukkit.getScheduler().runTask(XmasLegacy.getInstance(), () -> {
			if (over) return;
			for (int i = 0; i < 45; i++) if (isOwn(i)) {
				ItemStack item = inventory.getItem(i);
				other.inventory.setItem(i + ACROSS, item == null ? null : item.clone());
			}
			drawButtons();
			other.drawButtons();
		});
	}

	void confirm() {
		if (over) return;
		if (System.currentTimeMillis() - changedAt < LOOK_MS) {
			owner.sendActionBar(ColorUtils.chat("&e방금 물건이 바뀌었습니다. 확인하고 다시 눌러주세요."));
			return;
		}
		if (items().length == 0 && other.items().length == 0) {
			owner.sendActionBar(ColorUtils.chat("&c거래할 물건을 먼저 올려주세요."));
			return;
		}
		confirmed = !confirmed;
		drawButtons();
		other.drawButtons();
		owner.playSound(owner, Sound.UI_BUTTON_CLICK, 1, 1);
		if (confirmed && other.confirmed) finish();
	}

	private void finish() {
		over = other.over = true;
		ItemStack[] mine = take(), theirs = other.take();
		log.info("[Trade] {} gave {} to {} for {}", owner.getName(), Arrays.toString(mine), other.owner.getName(), Arrays.toString(theirs));
		give(theirs);
		other.give(mine);
		for (TradeGui gui : new TradeGui[]{this, other}) {
			InfoUtils.info(gui.owner, "&6{}&f님과의 거래가 완료되었습니다.", gui.other.owner.getName());
			gui.owner.playSound(gui.owner, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1, 1);
			// Not in the middle of the click.
			Bukkit.getScheduler().runTask(XmasLegacy.getInstance(), gui::close);
		}
	}

	/** Everybody gets back what they put in. */
	void cancel() {
		if (over) return;
		over = other.over = true;
		for (TradeGui gui : new TradeGui[]{this, other}) {
			gui.give(gui.take());
			InfoUtils.warn(gui.owner, "거래가 취소되었습니다. 올린 물건은 돌려받았습니다.");
			gui.close();
		}
	}

	private void close() {
		if (owner.getOpenInventory().getTopInventory().getHolder() == this) owner.closeInventory();
	}

	private void give(ItemStack[] items) {
		if (owner.isDead()) mailbox.send(owner.getUniqueId(), items); // what a dead player is given is lost
		else InventoryHelper.giveItemOrKeep(owner, items);
	}

	private ItemStack[] items() {
		return java.util.stream.IntStream.range(0, 45).filter(TradeGui::isOwn).mapToObj(inventory::getItem)
				.filter(i -> i != null && !i.isEmpty()).map(ItemStack::clone).toArray(ItemStack[]::new);
	}

	private ItemStack[] take() {
		ItemStack[] items = items();
		for (int i = 0; i < 45; i++) if (isOwn(i)) inventory.setItem(i, null);
		return items;
	}

	private void drawButtons() {
		inventory.setItem(CONFIRM, confirmed ? button(Material.LIME_CONCRETE, "&a&l확인함", "&7다시 누르면 취소합니다.")
				: button(Material.YELLOW_CONCRETE, "&e&l거래 확인", "&7둘 다 확인하면 물건이 바뀝니다.", "&7물건이 바뀌면 확인이 풀립니다."));
		inventory.setItem(THEIRS, other.confirmed ? button(Material.LIME_CONCRETE, "&a" + other.owner.getName() + "님이 확인했습니다")
				: button(Material.RED_CONCRETE, "&c" + other.owner.getName() + "님이 아직 확인하지 않았습니다"));
	}

	private static ItemStack button(Material icon, String name, String... lore) {
		return ItemBuilder.of(XmasLegacy.getInstance(), icon).name(ColorUtils.chat(name))
				.lore(Arrays.stream(lore).map(ColorUtils::chat).toList()).hideAllFlags().build();
	}
}
