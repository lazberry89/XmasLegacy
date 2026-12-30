package org.lazberry.xmaslegacy.grant;

import lombok.Getter;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.prefix.PrefixInterface;
import org.lazberry.xmaslegacy.utils.FloodgateUtils;
import org.lazberry.xmaslegacy.utils.InventoryHelper;

import java.util.Arrays;
import java.util.Objects;

/** First window: the admin puts samples of the items to give in here. They get the samples back when it closes. */
public class GrantItemsGui implements InventoryHolder {
	static final int SPACE = 45, CANCEL = 45, NEXT = 53;

	@Getter
	private final @NotNull Inventory inventory;

	public GrantItemsGui(@NotNull Player viewer) {
		boolean mobile = FloodgateUtils.isFloodgate(viewer);
		inventory = PrefixInterface.window(this, viewer, false, true, "특수지급 - 아이템 올리기");
		for (int i = SPACE; i < 54; i++) inventory.setItem(i, PrefixInterface.button(PrefixInterface.bg(), mobile)); // no room for items here
		inventory.setItem(CANCEL, GrantTargetsGui.button(Material.BARRIER, "&c취소"));
		inventory.setItem(49, GrantTargetsGui.button(Material.BOOK, "&e지급할 아이템을 위 칸에 올려주세요.",
				"&7대상마다 올린 수량 그대로 하나씩 받습니다.", "&7올린 아이템은 창이 닫힐 때 돌려받습니다."));
		inventory.setItem(NEXT, PrefixInterface.button(GrantTargetsGui.button(Material.ARROW, "&a&l등록", "&7다음 창에서 받을 사람을 고릅니다."), mobile));
	}

	ItemStack[] items() {
		return Arrays.stream(inventory.getContents()).limit(SPACE).filter(Objects::nonNull).map(ItemStack::clone).toArray(ItemStack[]::new);
	}

	void giveBack(Player p) {
		ItemStack[] items = items();
		for (int i = 0; i < SPACE; i++) inventory.setItem(i, null);
		InventoryHelper.giveItemOrKeep(p, items);
	}
}
