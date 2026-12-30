package org.lazberry.xmaslegacy.role.passive.listeners;

import org.bukkit.entity.EntityType;
import org.lazberry.xmaslegacy.balance.Balance;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.EventPriority;
import org.lazberry.xmaslegacy.advancement.Advancements;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Ghast;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityDeathEvent;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.roles.ServerRoles;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.exp.ExpManager;
import org.lazberry.xmaslegacy.role.general.RoleManager;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.utils.InfoUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class HunterPassiveListener extends PassiveListeners implements Listener {
	public enum Bounty {
		BOSS(150, 300, 50_000, 150_000),
		WARDEN(100, 200, 25_000, 75_000),
		STRONG(20, 35, 2_500, 6_000),
		UNCOMMON(8, 15, 1_000, 2_500),
		COMMON(2, 5, 250, 750);

		private final Balance.Range exp, money;

		Bounty(int minExp, int maxExp, int minMoney, int maxMoney) {
			this.exp = Balance.Range.of("hunter-bounty." + name() + ".exp", minExp, maxExp);
			this.money = Balance.Range.of("hunter-bounty." + name() + ".money", minMoney, maxMoney);
		}

		private static Bounty of(EntityType type) {
			return switch (type) {
				case ENDER_DRAGON, WITHER -> BOSS;
				case WARDEN -> WARDEN;
				case BLAZE, WITHER_SKELETON, RAVAGER -> STRONG;
				case ENDERMAN, WITCH, GHAST -> UNCOMMON;
				default -> COMMON;
			};
		}

		/** For the guide book: "250~750". */
		public String moneyText() {
			return String.format("%,d~%,d", money.min().getAsInt(), money.max().getAsInt());
		}
	}

    private final RoleManager rm;
    private final ExpManager em;
    private final Map<UUID, Long> lastPaid = new HashMap<>();

    @Inject
    public HunterPassiveListener(UserManager um, RoleManager rm, ExpManager em) {
        super(ServerRoles.HUNTER, um);
        this.rm = rm;
        this.em = em;
    }

    // Part of the hit itself: a second hit of its own would leave the victim invulnerable to the real one.
    @EventHandler(ignoreCancelled = true)
    public void critWhenAttack(EntityDamageByEntityEvent e) {
        if (e.getCause() != DamageCause.ENTITY_ATTACK && e.getCause() != DamageCause.PROJECTILE) return;
        if (!(e.getDamageSource().getCausingEntity() instanceof Player p)) return;
        if (!(e.getEntity() instanceof LivingEntity victim) || victim instanceof Player) return;

        canUsePassive(p, u -> {
            if (ThreadLocalRandom.current().nextDouble() >= 0.3) return;
            e.setDamage(e.getDamage() + ThreadLocalRandom.current().nextInt(3, 6));
            victim.getWorld().spawnParticle(Particle.CRIT, victim.getLocation(), 10, 0.2, 0.2, 0.2, 0.01);
            p.sendActionBar(ColorUtils.chat("&6&lCRIT!"));
            p.playSound(p, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f);
        });
    }

    static boolean hasBounty(LivingEntity victim) {
        if (!(victim instanceof Monster || victim instanceof EnderDragon || victim instanceof Ghast)) return false;
        // Spawner mobs come one after another on a timer: an AFK farm would print money.
        var reason = victim.getEntitySpawnReason();
        return reason != CreatureSpawnEvent.SpawnReason.SPAWNER && reason != CreatureSpawnEvent.SpawnReason.SPAWNER_EGG
                && reason != CreatureSpawnEvent.SpawnReason.TRIAL_SPAWNER;
    }

    /** Kills inside the wait do not restart it, so constant hunting still pays once per wait. */
    static boolean claim(Map<UUID, Long> lastPaid, UUID hunter, long now, double waitSeconds) {
        Long last = lastPaid.get(hunter);
        if (last != null && now - last < waitSeconds * 1000) return false;
        lastPaid.put(hunter, now);
        return true;
    }

    // The death itself, so arrows count too. Cancelled: it rose again.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void whenKillEntity(EntityDeathEvent e) {
        LivingEntity victim = e.getEntity();
        Player player = victim.getKiller();
        if (player == null || !hasBounty(victim)) return;

        canUsePassive(player, u -> {
            if (!claim(lastPaid, player.getUniqueId(), System.currentTimeMillis(), Balance.BOUNTY_SECONDS.getAsDouble())) return;
            Bounty bounty = Bounty.of(victim.getType());
            int expToGive = bounty.exp.roll();
            int moneyToGive = bounty.money.roll();

            em.addRoleExp(player, expToGive);
            u.addDollars(moneyToGive);
            Advancements.grant(player, "earn_money");

            sendExpAlert(player, expToGive);
            InfoUtils.info(player, "&a+{}원 &7({} 처치)", moneyToGive, victim.getName());
            player.playSound(player, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.2f);
        });
    }
}
