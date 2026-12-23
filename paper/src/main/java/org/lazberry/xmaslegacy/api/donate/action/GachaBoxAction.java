package org.lazberry.xmaslegacy.api.donate.action;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.lazberry.xmaslegacy.gacha.BundleType;
import org.lazberry.xmaslegacy.gacha.GachaManager;
import org.lazberry.xmaslegacy.utils.InventoryHelper;

import java.util.Arrays;
import java.util.Collections;

/** Web store gacha products: the same number of each given box. */
public class GachaBoxAction extends ProvideAction {
	private final GachaManager gm;
	private final int amount;
	private final BundleType[] boxes;

	public GachaBoxAction(GachaManager gm, int amount, BundleType... boxes) {
		this.gm = gm;
		this.amount = amount;
		this.boxes = boxes;
	}

	@Override
	public void grantProduct(Player player) {
		// One by one: the top boxes stack only to 4 or 8, and a bigger stack would be an illegal one.
		InventoryHelper.giveItemOrKeep(player, Arrays.stream(boxes)
				.flatMap(box -> Collections.nCopies(amount, gm.bundleItem(box)).stream())
				.toArray(ItemStack[]::new));
	}
}
