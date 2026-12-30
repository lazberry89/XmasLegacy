package org.lazberry.xmaslegacy.backup;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.join.PlayerDataReadyEvent;

@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class SnapshotListener implements Listener {
	private final SnapshotManager snapshots;

	@Inject
	public SnapshotListener(SnapshotManager snapshots) {
		this.snapshots = snapshots;
	}

	/** Before the other quit listeners forget the user, the bag and that the data was ready. */
	@EventHandler(priority = EventPriority.LOWEST)
	public void recordWhenLeave(PlayerQuitEvent e) {
		snapshots.record(e.getPlayer(), "퇴장");
	}

	@EventHandler
	public void restoreWhenJoin(PlayerDataReadyEvent e) {
		snapshots.collect(e.getPlayer().getUniqueId());
	}

	/** ReadOnlyGuiListener already keeps the items in place. */
	@EventHandler
	public void click(InventoryClickEvent e) {
		if (e.getView().getTopInventory().getHolder() instanceof SnapshotGui gui
				&& e.getClickedInventory() == e.getView().getTopInventory()) gui.click((Player) e.getWhoClicked(), e.getSlot());
	}
}
