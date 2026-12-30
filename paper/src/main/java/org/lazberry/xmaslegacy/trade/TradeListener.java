package org.lazberry.xmaslegacy.trade;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;

@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class TradeListener implements Listener, Initiator {
	private final XmasLegacy plugin;

	@Inject
	public TradeListener(XmasLegacy plugin) {
		this.plugin = plugin;
	}

	@Override
	public void init() {}

	/** Our close listener no longer runs when the server stops. */
	@Override
	public void close() {
		for (Player p : Bukkit.getOnlinePlayers())
			if (p.getOpenInventory().getTopInventory().getHolder() instanceof TradeGui gui) gui.cancel();
	}

	@EventHandler
	public void click(InventoryClickEvent e) {
		var top = e.getView().getTopInventory();
		if (!(top.getHolder() instanceof TradeGui gui)) return;
		if (gui.isOver() || e.getAction() == InventoryAction.COLLECT_TO_CURSOR) { // collecting would also take the other side's pictures
			e.setCancelled(true);
			return;
		}
		if (e.getClickedInventory() == top) {
			if (TradeGui.isOwn(e.getSlot())) {
				gui.changed();
				return;
			}
			e.setCancelled(true);
			if (e.getSlot() == TradeGui.CONFIRM) gui.confirm();
			if (e.getSlot() == TradeGui.CANCEL) Bukkit.getScheduler().runTask(plugin, gui::cancel);
		} else if (e.getAction() == InventoryAction.MOVE_TO_OTHER_INVENTORY && e.getClickedInventory() != null) {
			e.setCancelled(true);
			gui.put(e.getClickedInventory(), e.getSlot());
			gui.changed();
		}
	}

	@EventHandler
	public void drag(InventoryDragEvent e) {
		if (!(e.getView().getTopInventory().getHolder() instanceof TradeGui gui)) return;
		if (gui.isOver() || e.getRawSlots().stream().anyMatch(s -> s < 54 && !TradeGui.isOwn(s))) e.setCancelled(true);
		else gui.changed();
	}

	/** Also when they leave the server, or open something else. */
	@EventHandler
	public void closed(InventoryCloseEvent e) {
		if (e.getInventory().getHolder() instanceof TradeGui gui) gui.cancel();
	}

	/** Before the blow lands: their things must be back on them if it kills. */
	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void hurt(EntityDamageEvent e) {
		if (e.getEntity() instanceof Player p && p.getOpenInventory().getTopInventory().getHolder() instanceof TradeGui gui) gui.cancel();
	}
}
