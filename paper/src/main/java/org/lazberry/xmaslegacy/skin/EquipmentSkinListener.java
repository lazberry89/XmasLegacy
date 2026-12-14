package org.lazberry.xmaslegacy.skin;

import io.th0rgal.oraxen.api.OraxenItems;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.KeyUtils;

import java.util.Locale;

/**
 * Clicking a set's ticket onto a tool in the player's own inventory gives the tool that set's look and uses one ticket up.
 * The ticket's "equipment_skin" tag (set in Oraxen's xmaslegacy_equipment.yml) names the set. A tool can be changed if the
 * set has an Oraxen item for it, e.g. aurora_pickaxe, so new sets and tool kinds need no code.
 */
@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class EquipmentSkinListener implements Listener {
	public static final String TAG = "equipment_skin";

	@EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
	public void apply(InventoryClickEvent e) {
		if (e.getClick() != ClickType.LEFT && e.getClick() != ClickType.RIGHT) return;
		if (!(e.getClickedInventory() instanceof PlayerInventory)) return;
		ItemStack tool = e.getCurrentItem();
		if (tool == null || tool.getType().isAir()) return;
		ItemStack ticket = e.getCursor();
		if (ticket.getType().isAir()) return;
		String set = ticket.getPersistentDataContainer().get(KeyUtils.get(TAG), PersistentDataType.STRING);
		if (set == null) return;

		String skin = skinId(set, tool.getType());
		if (!OraxenItems.exists(skin)) return;
		Player p = (Player) e.getWhoClicked();
		// A creative client moves the items itself, so the ticket and the tool would both be duplicated.
		if (p.getGameMode() == GameMode.CREATIVE) return;

		e.setCancelled(true);
		// Oraxen puts its own model back on its items, which would waste the ticket.
		if (OraxenItems.getIdByItem(tool) != null) {
			InfoUtils.warn(p, "이 장비에는 스킨을 입힐 수 없어요.");
			return;
		}
		NamespacedKey model = new NamespacedKey("oraxen", skin);
		ItemStack skinned = tool.clone();
		if (skinned.getItemMeta().hasItemModel() && model.equals(skinned.getItemMeta().getItemModel())) {
			InfoUtils.warn(p, "이미 같은 스킨이 입혀진 장비예요.");
			return;
		}
		skinned.editMeta(meta -> meta.setItemModel(model));
		e.setCurrentItem(skinned);
		e.getView().setCursor(ticket.getAmount() > 1 ? ticket.asQuantity(ticket.getAmount() - 1) : null);
		InfoUtils.info(p, "장비에 스킨을 입혔어요!");
	}

	/** The set's item for this kind of tool: aurora + DIAMOND_PICKAXE is aurora_pickaxe. */
	static @NotNull String skinId(@NotNull String set, @NotNull Material tool) {
		String name = tool.name();
		return set + "_" + name.substring(name.lastIndexOf('_') + 1).toLowerCase(Locale.ROOT);
	}
}
