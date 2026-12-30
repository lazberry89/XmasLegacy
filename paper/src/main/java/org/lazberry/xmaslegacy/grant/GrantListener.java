package org.lazberry.xmaslegacy.grant;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.ItemStack;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.bags.BagMailbox;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ProxyBukkit;

@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class GrantListener implements Listener, Initiator {
	private final XmasLegacy plugin;
	private final BagMailbox mailbox;

	@Inject
	public GrantListener(XmasLegacy plugin, BagMailbox mailbox) {
		this.plugin = plugin;
		this.mailbox = mailbox;
	}

	@Override
	public void init() {}

	/** Our close listener no longer runs when the server stops. */
	@Override
	public void close() {
		for (Player p : Bukkit.getOnlinePlayers())
			if (p.getOpenInventory().getTopInventory().getHolder() instanceof GrantItemsGui gui) gui.giveBack(p);
	}

	@EventHandler
	public void click(InventoryClickEvent e) {
		var top = e.getView().getTopInventory();
		Player p = (Player) e.getWhoClicked();
		if (top.getHolder() instanceof GrantTargetsGui gui && e.getClickedInventory() == top) gui.click(p, e.getSlot());
		if (!(top.getHolder() instanceof GrantItemsGui gui)) return;
		if (e.getAction() == InventoryAction.COLLECT_TO_CURSOR) e.setCancelled(true); // could pick up the buttons
		if (e.getClickedInventory() != top || e.getSlot() < GrantItemsGui.SPACE) return;
		e.setCancelled(true);
		if (e.getSlot() == GrantItemsGui.CANCEL) Bukkit.getScheduler().runTask(plugin, () -> p.closeInventory());
		if (e.getSlot() != GrantItemsGui.NEXT) return;
		ItemStack[] items = gui.items();
		if (items.length == 0) {
			p.sendMessage(ColorUtils.chat("&c지급할 아이템을 먼저 올려주세요."));
			p.playSound(p, Sound.BLOCK_NOTE_BLOCK_BASS, 1f, 1f);
			return;
		}
		Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
			var players = ProxyBukkit.getPlayers();
			Bukkit.getScheduler().runTask(plugin, () -> {
				if (e.getView().getTopInventory() == p.getOpenInventory().getTopInventory()) // closes the first window: the samples go back
					p.openInventory(new GrantTargetsGui(p, mailbox, items, players).getInventory());
			});
		});
	}

	@EventHandler
	public void drag(InventoryDragEvent e) {
		if (e.getView().getTopInventory().getHolder() instanceof GrantItemsGui
				&& e.getRawSlots().stream().anyMatch(s -> s >= GrantItemsGui.SPACE && s < 54)) e.setCancelled(true);
	}

	@EventHandler
	public void giveSamplesBack(InventoryCloseEvent e) {
		if (e.getInventory().getHolder() instanceof GrantItemsGui gui) gui.giveBack((Player) e.getPlayer());
	}
}
