package org.lazberry.xmaslegacy.wild.frozen;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.AreaEffectCloudApplyEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;

/** Nothing reaches through a {@link FrozenSeal}, from either side. Walking and flying through it is up to the seal itself. */
@Listeners
@Components.Include(type = {ServerType.MAIN, ServerType.WILD})
public class FrozenSealListener implements Listener {
	private static void part(Cancellable e, Player by, Location there) {
		if (FrozenSeal.plays(by) && FrozenSeal.between(by.getLocation(), there)) e.setCancelled(true);
	}

	/** Pearls, chorus fruit, commands and menus. */
	@EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
	public void teleport(PlayerTeleportEvent e) {
		stay(e);
	}

	@EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
	public void portal(PlayerPortalEvent e) {
		stay(e);
	}

	private static void stay(PlayerTeleportEvent e) {
		if (e.getPlayer().isDead() || e.getTo() == null) return;
		FrozenSeal seal = FrozenSeal.forbidding(e.getPlayer(), e.getTo());
		if (seal == null) return;
		e.setCancelled(true);
		seal.refuse(e.getPlayer());
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void died(PlayerDeathEvent e) {
		FrozenSeal.leave(e.getPlayer());
	}

	@EventHandler
	public void quit(PlayerQuitEvent e) {
		FrozenSeal.leave(e.getPlayer());
	}

	@EventHandler(priority = EventPriority.LOWEST)
	public void use(PlayerInteractEvent e) {
		if (e.getClickedBlock() != null) part(e, e.getPlayer(), e.getClickedBlock().getLocation().toCenterLocation());
	}

	@EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
	public void use(PlayerInteractEntityEvent e) {
		part(e, e.getPlayer(), e.getRightClicked().getLocation());
	}

	@EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
	public void use(PlayerInteractAtEntityEvent e) {
		part(e, e.getPlayer(), e.getRightClicked().getLocation());
	}

	@EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
	public void dig(BlockBreakEvent e) {
		part(e, e.getPlayer(), e.getBlock().getLocation().toCenterLocation());
	}

	@EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
	public void build(BlockPlaceEvent e) {
		part(e, e.getPlayer(), e.getBlock().getLocation().toCenterLocation());
	}

	@EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
	public void pour(PlayerBucketEmptyEvent e) {
		part(e, e.getPlayer(), e.getBlock().getLocation().toCenterLocation());
	}

	@EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
	public void scoop(PlayerBucketFillEvent e) {
		part(e, e.getPlayer(), e.getBlock().getLocation().toCenterLocation());
	}

	@EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
	public void fish(PlayerFishEvent e) {
		if (e.getCaught() != null) part(e, e.getPlayer(), e.getCaught().getLocation());
	}

	@EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
	public void pickUp(EntityPickupItemEvent e) {
		if (e.getEntity() instanceof Player p) part(e, p, e.getItem().getLocation());
	}

	@EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
	public void hurt(EntityDamageByEntityEvent e) {
		Entity by = e.getDamageSource().getCausingEntity();
		if (by instanceof Player p && !FrozenSeal.plays(p)) return;
		Location victim = e.getEntity().getLocation();
		if (FrozenSeal.between(e.getDamager().getLocation(), victim) || by != null && FrozenSeal.between(by.getLocation(), victim)) e.setCancelled(true);
	}

	@EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
	public void splash(PotionSplashEvent e) {
		Location from = e.getPotion().getShooter() instanceof Entity by ? by.getLocation() : e.getPotion().getLocation();
		e.getAffectedEntities().forEach(a -> { if (FrozenSeal.between(from, a.getLocation())) e.setIntensity(a, 0); });
	}

	@EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
	public void cloud(AreaEffectCloudApplyEvent e) {
		e.getAffectedEntities().removeIf(a -> FrozenSeal.between(e.getEntity().getLocation(), a.getLocation()));
	}
}
