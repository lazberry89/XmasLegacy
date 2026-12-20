package org.lazberry.xmaslegacy.wild.frozen;

import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityPortalEvent;
import org.bukkit.event.entity.EntityTransformEvent;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;

/** Feeds the game's events to {@link FrozenMob}. */
@Listeners
@Components.Include(type = ServerType.WILD)
public class FrozenListener implements Listener {
	private final FrozenMob frozen;

	@Inject
	public FrozenListener(FrozenMob frozen) {
		this.frozen = frozen;
	}

	@EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
	public void swingFirst(EntityDamageByEntityEvent e) {
		if (e.getDamager() instanceof Zombie mob && frozen.isFrozen(mob)
				&& e.getEntity() instanceof LivingEntity victim && !frozen.swing(mob, victim)) e.setCancelled(true);
	}

	@EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
	public void untouchableWhileChanging(EntityDamageEvent e) {
		if (frozen.isChanging(e.getEntity())) e.setCancelled(true);
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void landed(EntityDamageByEntityEvent e) {
		if (e.getFinalDamage() > 0 && frozen.isFrozen(e.getDamager())) frozen.landed(e.getDamager(), e.getEntity()); // 0: blocked by a shield
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void hurt(EntityDamageEvent e) {
		if (frozen.isFrozen(e.getEntity())) frozen.hurt(e.getEntity());
	}

	/** Early, so that quests and the model plugin only see the death that counts. */
	@EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
	public void riseAgain(EntityDeathEvent e) {
		if (!(e.getEntity() instanceof Zombie mob) || !frozen.isFrozen(mob)) return;
		Double health = frozen.die(mob);
		if (health != null) {
			e.setReviveHealth(health);
			e.setCancelled(true);
			return;
		}
		e.getDrops().clear();
		e.setDroppedExp(frozen.exp());
	}

	/** Daylight only: lava and fire come as subclasses. Paper 1.21.11 ignores setShouldBurnInDay(false). */
	@EventHandler(ignoreCancelled = true)
	public void standDaylight(EntityCombustEvent e) {
		if (e.getClass() == EntityCombustEvent.class && frozen.isFrozen(e.getEntity())) e.setCancelled(true);
	}

	/** A zombie under water would turn into a drowned and leave the model behind. */
	@EventHandler(ignoreCancelled = true)
	public void stayFrozen(EntityTransformEvent e) {
		if (frozen.isFrozen(e.getEntity())) e.setCancelled(true);
	}

	/** Phantoms come from the sky, not from the biome's empty spawn list. */
	@EventHandler(ignoreCancelled = true)
	public void noPhantoms(CreatureSpawnEvent e) {
		if (e.getEntityType() == EntityType.PHANTOM && e.getSpawnReason() == CreatureSpawnEvent.SpawnReason.NATURAL
				&& FrozenMist.isAt(e.getLocation())) e.setCancelled(true);
	}

	@EventHandler(ignoreCancelled = true)
	public void stayHere(EntityPortalEvent e) {
		if (frozen.isFrozen(e.getEntity())) e.setCancelled(true);
	}
}
