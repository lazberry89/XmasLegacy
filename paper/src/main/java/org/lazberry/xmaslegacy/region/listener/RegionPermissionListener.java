package org.lazberry.xmaslegacy.region.listener;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Container;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.region.Region;
import org.lazberry.xmaslegacy.region.RegionManager;
import org.lazberry.xmaslegacy.region.RegionPermission;
import org.lazberry.xmaslegacy.utils.Perms;

@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class RegionPermissionListener implements Listener {
	private final @NotNull RegionManager rm;

	@Inject
	public RegionPermissionListener(@NotNull RegionManager rm) {
		this.rm = rm;
	}

	/** True when the player may not do this here; the owner and admins always may. */
	private boolean denied(@Nullable Player p, @Nullable Location loc, RegionPermission permission) {
		if (p == null || loc == null) return false;
		Region region = rm.getRegionAt(loc);
		if (region == null || region.isAllowed(permission)) return false;
		return !(Perms.admin(p, "region") || region.getOwner().equals(p.getUniqueId()));
	}

	private void check(Player p, Location loc, RegionPermission permission, Cancellable e) {
		if (denied(p, loc, permission)) e.setCancelled(true);
	}

	@EventHandler(ignoreCancelled = true)
	public void regionEnterEvent(PlayerMoveEvent e) {
		if (!e.hasChangedBlock()) return;
		if (!denied(e.getPlayer(), e.getTo(), RegionPermission.ENTRY)) return;
		// Someone already inside must be able to walk out.
		Region to = rm.getRegionAt(e.getTo());
		if (to != null && to.equals(rm.getRegionAt(e.getFrom()))) return;
		e.setCancelled(true);
	}

	@EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
	public void onBreak(BlockBreakEvent e) {
		check(e.getPlayer(), e.getBlock().getLocation(), RegionPermission.BREAK, e);
	}

	@EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
	public void onPlace(BlockPlaceEvent e) {
		check(e.getPlayer(), e.getBlock().getLocation(), RegionPermission.PLACE, e);
	}

	@EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
	public void onBucketEmpty(PlayerBucketEmptyEvent e) {
		check(e.getPlayer(), e.getBlock().getLocation(), RegionPermission.BUCKET, e);
	}

	@EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
	public void onBucketFill(PlayerBucketFillEvent e) {
		check(e.getPlayer(), e.getBlock().getLocation(), RegionPermission.BUCKET, e);
	}

	@EventHandler(priority = EventPriority.LOW)
	public void onInteract(PlayerInteractEvent e) {
		var block = e.getClickedBlock();
		if (block == null) return;
		var permission = blockPermission(e, block.getType(), block.getState(false) instanceof Container);
		if (permission != null && denied(e.getPlayer(), block.getLocation(), permission)) {
			e.setCancelled(true);
		}
	}

	/** Breaking, placing and buckets have their own events; this covers the rest of block clicks. */
	static @Nullable RegionPermission blockPermission(PlayerInteractEvent e, Material type, boolean container) {
		if (e.getAction() == Action.PHYSICAL) {
			return type == Material.FARMLAND ? RegionPermission.BREAK : RegionPermission.USE;
		}
		if (e.getAction() != Action.RIGHT_CLICK_BLOCK) return null;
		if (container) return RegionPermission.CONTAINER;
		var item = e.getItem();
		boolean sneakingWithItem = e.getPlayer().isSneaking() && item != null;
		if (type.isInteractable() && !sneakingWithItem) return RegionPermission.USE;
		if (item == null || item.getType().isBlock() || item.getType().name().endsWith("_BUCKET") || item.getType() == Material.BUCKET) {
			return null;
		}
		return RegionPermission.PLACE; // bone meal, hoes, flint and steel, spawn eggs, armor stands
	}

	@EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
	public void onEntityInteract(PlayerInteractEntityEvent e) {
		check(e.getPlayer(), e.getRightClicked().getLocation(), RegionPermission.ENTITY_INTERACT, e);
	}

	@EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
	public void onEntityDamage(EntityDamageByEntityEvent e) {
		Player attacker = attacker(e.getDamager());
		if (attacker == null || attacker.equals(e.getEntity())) return;
		var permission = e.getEntity() instanceof Player ? RegionPermission.PVP : RegionPermission.ENTITY_DAMAGE;
		check(attacker, e.getEntity().getLocation(), permission, e);
	}

	@EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
	public void onHangingBreak(HangingBreakByEntityEvent e) {
		check(attacker(e.getRemover()), e.getEntity().getLocation(), RegionPermission.ENTITY_DAMAGE, e);
	}

	@EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
	public void onPickup(EntityPickupItemEvent e) {
		if (e.getEntity() instanceof Player p) check(p, e.getItem().getLocation(), RegionPermission.ITEM_PICKUP, e);
	}

	private static @Nullable Player attacker(@Nullable Entity damager) {
		if (damager instanceof Player p) return p;
		if (damager instanceof Projectile proj && proj.getShooter() instanceof Player p) return p;
		return null;
	}
}
