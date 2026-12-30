package org.lazberry.xmaslegacy.wild.frozen;

import org.bukkit.Sound;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.exp.ExpManager;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.InventoryHelper;

/** Feeds the game's events to {@link SwordsmanFight}. */
@Listeners
@Components.Include(type = {ServerType.MAIN, ServerType.WILD})
public class SwordsmanListener implements Listener {
	private static final int SHARDS = 1, MONEY = 40_000, EXP = 400, ROLE_EXP = 120, ORBS = 1_200;

	private final FrozenBoss boss;
	private final UserManager um;
	private final ExpManager em;

	@Inject
	public SwordsmanListener(FrozenBoss boss, UserManager um, ExpManager em) {
		this.boss = boss;
		this.um = um;
		this.em = em;
	}

	@EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
	public void onlyRealBlows(EntityDamageByEntityEvent e) {
		SwordsmanFight fight = boss.duelOf(e.getDamager());
		if (fight != null && !fight.isStriking() && e.getCause() != EntityDamageEvent.DamageCause.MAGIC) e.setCancelled(true); // magic: they bleed from him
		if (e.getEntity() instanceof Player victim && boss.returned(e.getDamager(), victim)) e.setCancelled(true);
	}

	@EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
	public void untouchable(EntityDamageEvent e) {
		SwordsmanFight fight = boss.duelOf(e.getEntity());
		if (fight == null) return;
		switch (e.getCause()) {
			case KILL, VOID -> {}
			case SUFFOCATION, FALL, DROWNING, FREEZE, CRAMMING, FLY_INTO_WALL -> e.setCancelled(true);
			default -> { if (!fight.canBeHurt()) e.setCancelled(true); }
		}
	}

	/** Pearls and hooks belong to whoever threw them: sent back they would move him instead. */
	@EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
	public void deflect(ProjectileHitEvent e) {
		if (e.getHitEntity() == null || e.getEntity() instanceof EnderPearl || e.getEntity() instanceof FishHook) return;
		SwordsmanFight fight = boss.duelOf(e.getHitEntity());
		if (fight != null && fight.deflects(e.getEntity())) e.setCancelled(true);
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void hurt(EntityDamageEvent e) {
		SwordsmanFight fight = boss.duelOf(e.getEntity());
		if (fight != null) fight.hurtBy(FrozenListener.attacker(e), e.getFinalDamage());
	}

	/** Early, so that quests and the model plugin only see the death that counts. */
	@EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
	public void die(EntityDeathEvent e) {
		SwordsmanFight fight = boss.duelOf(e.getEntity());
		if (fight == null) return;
		Double health = fight.die();
		if (health != null) {
			e.setReviveHealth(health);
			e.setCancelled(true);
			return;
		}
		e.getDrops().clear();
		e.setDroppedExp(0);
		fight.fighters().forEach(this::reward);
		FrozenBoss.proclaim("서리 검객", fight.names());
	}

	private void reward(Player p) {
		InventoryHelper.giveItemOrKeep(p, FrozenHeart.shard(SHARDS));
		p.giveExp(ORBS, true);
		var user = um.getUser(p.getUniqueId());
		if (user == null) return;
		user.addDollars(MONEY);
		em.addExp(p, EXP);
		em.addRoleExp(p, ROLE_EXP);
		InfoUtils.info(p, "&b서리 검객&f을 쓰러뜨렸습니다! &a+{}원 &b+{} 경험치", String.format("%,d", MONEY), String.format("%,d", EXP));
		p.playSound(p, Sound.UI_TOAST_CHALLENGE_COMPLETE, 1, 0.9f);
	}
}
