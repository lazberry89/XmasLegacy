package org.lazberry.xmaslegacy.worldreaper;

import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.DependencyContainer;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.casino.versus.VersusManager;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.join.PlayerDataReadyEvent;
import org.lazberry.xmaslegacy.utils.ColorUtils;

@Listeners
@Components.Include(type = {ServerType.MAIN, ServerType.WILD})
public class WorldReaperListener implements Listener {
	private final WorldReaperManager manager;

	@Inject
	public WorldReaperListener(WorldReaperManager manager) {
		this.manager = manager;
	}

	/** Joined fighters, waiting room included: leaving by teleport would strand the match. Versus is main only, so looked up, not injected. */
	private boolean inVersus(Player p) {
		VersusManager versus = DependencyContainer.getBean(VersusManager.class);
		return versus != null && versus.getField().map(f -> f.isFighter(p.getUniqueId())).orElse(false);
	}

	@EventHandler(priority = EventPriority.LOWEST)
	public void use(PlayerInteractEvent e) {
		if (!e.getAction().isRightClick() || e.getHand() != EquipmentSlot.HAND) return;
		Player p = e.getPlayer();
		if (!WorldReaper.is(p.getInventory().getItemInMainHand())) return;
		e.setCancelled(true);
		if (inVersus(p)) {
			p.sendActionBar(ColorUtils.chat("&c1대1 대전 중에는 월드리퍼를 쓸 수 없습니다."));
			return;
		}
		p.openInventory(new WorldReaperMenu(manager, p).getInventory());
	}

	@EventHandler
	public void choose(InventoryClickEvent e) {
		var top = e.getView().getTopInventory();
		if (!(top.getHolder(false) instanceof WorldReaperMenu menu) || e.getClickedInventory() != top) return;
		Player p = (Player) e.getWhoClicked();
		var waypoint = menu.at(e.getRawSlot());
		if (waypoint == null) return;
		if (!manager.unlocked(p).contains(waypoint.id())) {
			p.playSound(p, Sound.BLOCK_NOTE_BLOCK_BASS, 0.6f, 0.8f);
			return;
		}
		p.closeInventory();
		if (inVersus(p)) return; // joined while the menu was open
		manager.teleport(p, waypoint);
	}

	@EventHandler(ignoreCancelled = true)
	public void unlock(PlayerMoveEvent e) {
		if (e.hasChangedBlock()) manager.checkNearby(e.getPlayer());
	}

	/** Not on join: HuskSync overwrites the inventory a moment after. */
	@EventHandler
	public void giveOnJoin(PlayerDataReadyEvent e) {
		manager.give(e.getPlayer());
	}

	@EventHandler
	public void giveOnRespawn(PlayerRespawnEvent e) {
		manager.give(e.getPlayer());
	}

	@EventHandler
	public void keepOnDeath(PlayerDeathEvent e) {
		e.getDrops().removeIf(WorldReaper::is);
	}

	@EventHandler(ignoreCancelled = true)
	public void noDrop(PlayerDropItemEvent e) {
		if (!WorldReaper.is(e.getItemDrop().getItemStack())) return;
		e.setCancelled(true);
		e.getPlayer().sendActionBar(ColorUtils.chat("&c월드리퍼는 버릴 수 없습니다."));
	}
}
