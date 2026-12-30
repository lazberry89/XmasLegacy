package org.lazberry.xmaslegacy.wild.frozen;

import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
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
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.advancement.Advancements;
import org.lazberry.xmaslegacy.balance.Balance;
import org.lazberry.xmaslegacy.enchant.material.EnchantMaterial;
import org.lazberry.xmaslegacy.exp.ExpManager;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.InventoryHelper;

/** Feeds the game's events to {@link FrozenFight} and {@link FrozenWraith}. */
@Listeners
@Components.Include(type = {ServerType.MAIN, ServerType.WILD})
public class FrozenListener implements Listener {
	private static final int MONEY = 100_000, EXP = 1_000, ROLE_EXP = 300, ORBS = 3_000;

	private final FrozenBoss boss;
	private final FrozenWraiths wraiths;
	private final UserManager um;
	private final ExpManager em;

	@Inject
	public FrozenListener(FrozenBoss boss, FrozenWraiths wraiths, UserManager um, ExpManager em) {
		this.boss = boss;
		this.wraiths = wraiths;
		this.um = um;
		this.em = em;
	}

	private boolean isOurs(Entity entity) {
		return boss.fightOf(entity) != null || boss.duelOf(entity) != null || wraiths.of(entity) != null;
	}

	@EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
	public void onlyRealBlows(EntityDamageByEntityEvent e) {
		FrozenFight fight = boss.fightOf(e.getDamager());
		FrozenWraith wraith = wraiths.of(e.getDamager());
		if (fight != null && !fight.isStriking() || wraith != null && !wraith.isStriking()) e.setCancelled(true);
	}

	@EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
	public void untouchable(EntityDamageEvent e) {
		if (!isOurs(e.getEntity()) || boss.duelOf(e.getEntity()) != null || e.getCause() == EntityDamageEvent.DamageCause.KILL || e.getCause() == EntityDamageEvent.DamageCause.VOID) return;
		if (switch (e.getCause()) { case SUFFOCATION, FALL, DROWNING, FREEZE, CRAMMING, FLY_INTO_WALL -> true; default -> false; }) e.setCancelled(true);
		FrozenFight fight = boss.fightOf(e.getEntity());
		if (fight != null && fight.isBoss(e.getEntity()) && !fight.canBeHurt() && !e.isCancelled()) {
			e.setCancelled(true);
			Player by = attacker(e);
			if (by != null) fight.shielded(by);
		}
	}

	/** The game wears a shield down by the whole damage it stops. */
	@EventHandler(ignoreCancelled = true)
	public void spareShield(PlayerItemDamageEvent e) {
		if (e.getItem().getType() == Material.SHIELD && boss.isStriking()) e.setDamage(Math.min(e.getDamage(), FrozenFight.SHIELD_WEAR));
	}

	/** Its heart is bare: twice as much from everything a player does. */
	@EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
	public void bare(EntityDamageEvent e) {
		FrozenWraith wraith = wraiths.of(e.getEntity());
		if (wraith != null && wraith.state() == FrozenWraith.State.EXPOSED && attacker(e) != null) e.setDamage(e.getDamage() * 2);
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void hurt(EntityDamageEvent e) {
		FrozenWraith wraith = wraiths.of(e.getEntity());
		if (wraith != null) wraith.hurt();
		FrozenFight fight = boss.fightOf(e.getEntity());
		if (fight != null && fight.isBoss(e.getEntity())) fight.hurtBy(attacker(e), e.getFinalDamage());
	}

	static @Nullable Player attacker(EntityDamageEvent e) {
		Entity by = e.getDamageSource().getCausingEntity();
		if (by == null && e instanceof EntityDamageByEntityEvent hit) by = hit.getDamager() instanceof Projectile p && p.getShooter() instanceof Entity s ? s : hit.getDamager();
		return by instanceof Player p ? p : null;
	}

	/** Early, so that quests and the model plugin only see the death that counts. */
	@EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
	public void riseAgain(EntityDeathEvent e) {
		FrozenWraith wraith = wraiths.of(e.getEntity());
		if (wraith != null) {
			e.getDrops().clear();
			e.setDroppedExp(wraith.mob.getKiller() == null ? 0 : FrozenWraiths.EXP);
			wraiths.died(wraith);
			return;
		}
		FrozenFight fight = boss.fightOf(e.getEntity());
		if (fight == null || !(e.getEntity() instanceof Zombie mob)) return;
		if (fight.isBoss(mob)) {
			Double health = fight.die();
			if (health != null) {
				e.setReviveHealth(health);
				e.setCancelled(true);
				return;
			}
			e.setDroppedExp(0);
			fight.fighters().forEach(this::reward);
			FrozenBoss.proclaim("프로즌", fight.names());
		} else {
			fight.warriorDied(mob);
			e.setDroppedExp(5);
		}
		e.getDrops().clear();
	}

	/** The same for everybody who fought him, straight to them: on the ground the first one there would take it all. */
	void reward(Player p) {
		InventoryHelper.giveItemOrKeep(p, FrozenHeart.power(Balance.FROZEN_POWER.roll()));
		int stones = Balance.FROZEN_STONES.roll();
		if (stones > 0) InventoryHelper.giveItemOrKeep(p, EnchantMaterial.TranscendenceStone(stones));
		p.giveExp(ORBS, true);
		Advancements.grant(p, "frozen_kill");
		var user = um.getUser(p.getUniqueId());
		if (user == null) return;
		user.addDollars(MONEY);
		em.addExp(p, EXP);
		em.addRoleExp(p, ROLE_EXP);
		InfoUtils.info(p, "&b프로즌&f을 쓰러뜨렸습니다! &a+{}원 &b+{} 경험치", String.format("%,d", MONEY), String.format("%,d", EXP));
		p.playSound(p, Sound.UI_TOAST_CHALLENGE_COMPLETE, 1, 0.8f);
	}

	/** Daylight only: lava and fire come as subclasses. Paper 1.21.11 ignores setShouldBurnInDay(false). */
	@EventHandler(ignoreCancelled = true)
	public void standDaylight(EntityCombustEvent e) {
		if (e.getClass() == EntityCombustEvent.class && isOurs(e.getEntity())) e.setCancelled(true);
	}

	/** A zombie under water would turn into a drowned and leave the model behind. */
	@EventHandler(ignoreCancelled = true)
	public void stayFrozen(EntityTransformEvent e) {
		if (isOurs(e.getEntity())) e.setCancelled(true);
	}

	/** Phantoms come from the sky, not from the biome's empty spawn list. */
	@EventHandler(ignoreCancelled = true)
	public void noPhantoms(CreatureSpawnEvent e) {
		if (e.getEntityType() == EntityType.PHANTOM && e.getSpawnReason() == CreatureSpawnEvent.SpawnReason.NATURAL
				&& FrozenMist.isAt(e.getLocation())) e.setCancelled(true);
	}

	@EventHandler(ignoreCancelled = true)
	public void stayHere(EntityPortalEvent e) {
		if (isOurs(e.getEntity())) e.setCancelled(true);
	}
}
