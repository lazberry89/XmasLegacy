package org.lazberry.xmaslegacy.worldreaper;

import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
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
import org.lazberry.xmaslegacy.prefix.PrefixInterface;
import org.lazberry.xmaslegacy.region.RegionManager;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.InfoUtils;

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
		if (menu.isOtherServer(e.getRawSlot())) {
			p.closeInventory();
			if (inVersus(p)) return; // joined while the menu was open
			manager.toOtherServer(p);
			return;
		}
		if (menu.isMyRegions(e.getRawSlot())) {
			openMyRegions(p, 0);
			return;
		}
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

	/** Regions are wild only, so looked up, not injected. */
	private void openMyRegions(Player p, int page) {
		RegionManager rm = DependencyContainer.getBean(RegionManager.class);
		if (rm == null) return;
		var regions = rm.getRegion(p);
		if (regions.isEmpty()) {
			InfoUtils.error(p, "아직 가진 구역이 없습니다.");
			return;
		}
		p.openInventory(new MyRegionsMenu(p, regions, page).getInventory());
		p.playSound(p, Sound.UI_BUTTON_CLICK, 0.6f, 1.0f);
	}

	@EventHandler
	public void chooseRegion(InventoryClickEvent e) {
		var top = e.getView().getTopInventory();
		if (!(top.getHolder(false) instanceof MyRegionsMenu menu) || e.getClickedInventory() != top) return;
		Player p = (Player) e.getWhoClicked();
		int slot = e.getRawSlot();
		if (slot == MyRegionsMenu.BACK_SLOT) {
			p.openInventory(new WorldReaperMenu(manager, p).getInventory());
			return;
		}
		if (slot == PrefixInterface.PREV || slot == PrefixInterface.NEXT) {
			// The arrow is only there when there is such a page.
			if (e.getCurrentItem() != null && e.getCurrentItem().getType() == Material.ARROW) {
				openMyRegions(p, menu.page() + (slot == PrefixInterface.PREV ? -1 : 1));
			}
			return;
		}
		var region = menu.at(slot);
		if (region == null) return;
		p.closeInventory();
		RegionManager rm = DependencyContainer.getBean(RegionManager.class);
		if (rm == null || !rm.getRegion(p).contains(region)) { // deleted while the menu was open
			InfoUtils.error(p, "이미 삭제된 구역입니다.");
			return;
		}
		manager.teleport(p, region);
	}

	@EventHandler(ignoreCancelled = true)
	public void unlock(PlayerMoveEvent e) {
		if (e.hasChangedBlock()) manager.checkNearby(e.getPlayer());
	}

	/** Admins too: a missing beacon would leave the waypoint in the menu. */
	@EventHandler(priority = EventPriority.LOWEST)
	public void keepBeacon(BlockBreakEvent e) {
		if (!manager.isWaypoint(e.getBlock())) return;
		e.setCancelled(true);
		e.getPlayer().sendActionBar(ColorUtils.chat("&c월드리퍼 신호기는 부술 수 없습니다."));
	}

	@EventHandler(priority = EventPriority.LOWEST)
	public void keepBeacon(EntityExplodeEvent e) {
		e.blockList().removeIf(manager::isWaypoint);
	}

	@EventHandler(priority = EventPriority.LOWEST)
	public void keepBeacon(BlockExplodeEvent e) {
		e.blockList().removeIf(manager::isWaypoint);
	}

	/** Withers break blocks without exploding. */
	@EventHandler(priority = EventPriority.LOWEST)
	public void keepBeacon(EntityChangeBlockEvent e) {
		if (manager.isWaypoint(e.getBlock())) e.setCancelled(true);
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

	/** Before KnockoutListener and the death box take the drops. */
	@EventHandler(priority = EventPriority.LOWEST)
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
