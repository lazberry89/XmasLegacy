package org.lazberry.xmaslegacy.wild.frozen;

import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EnderDragonChangePhaseEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;

/** What the frost dragon takes, and that its death is played out. */
@Listeners
@Components.Include(type = {ServerType.MAIN, ServerType.WILD})
public class FrostDragonListener implements Listener {
	private static final double BLAST = 0.2; // of beds, end crystals and TNT, which would be over in a minute

	private static final double TOUGH = 1.2; // it takes blows as if it had 1200 health: the server allows no more than 1024

	private final FrostDragon dragons;

	@Inject
	public FrostDragonListener(FrostDragon dragons) {
		this.dragons = dragons;
	}

	@EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
	public void shielded(EntityDamageEvent e) {
		FrostDragonFight fight = dragons.fightOf(e.getEntity());
		if (fight == null || e.getCause() == EntityDamageEvent.DamageCause.KILL) return;
		if (fight.canBeHurt()) {
			if (e.getCause() == EntityDamageEvent.DamageCause.BLOCK_EXPLOSION || e.getCause() == EntityDamageEvent.DamageCause.ENTITY_EXPLOSION) e.setDamage(e.getDamage() * BLAST);
			return;
		}
		e.setCancelled(true);
		if (!(e instanceof EntityDamageByEntityEvent hit)) return;
		var by = hit.getDamager() instanceof Projectile p ? p.getShooter() : hit.getDamager();
		if (by instanceof Player player) fight.shielded(player);
	}

	/** After everything that adds to the blow. */
	@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
	public void tough(EntityDamageEvent e) {
		if (e.getCause() != EntityDamageEvent.DamageCause.KILL && dragons.fightOf(e.getEntity()) != null) e.setDamage(e.getDamage() / TOUGH);
	}

	/** Vanilla keeps the dead dragon at one health until its own way of dying is through. */
	@EventHandler
	public void slain(EnderDragonChangePhaseEvent e) {
		FrostDragonFight fight = dragons.fightOf(e.getEntity());
		if (fight != null && e.getNewPhase() == EnderDragon.Phase.DYING) fight.slain();
	}
}
