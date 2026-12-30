package org.lazberry.xmaslegacy.knockout;

import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.party.PartyManager;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.KeyUtils;
import org.lazberry.xmaslegacy.wild.frozen.FrozenSeal;

import java.util.List;
import java.util.UUID;

@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class KnockoutListener implements Listener {
	private final NamespacedKey key;
    private final KnockoutManager km;
    private final PartyManager pm;
	/** Dying because they left while knocked out, and what they drop. */
	private @Nullable Player leaving;
	private List<ItemStack> leftDrops = List.of();

    @Inject
    public KnockoutListener(KnockoutManager km, PartyManager pm) {
		this.key = KnockoutPlayer.left;
        this.km = km;
        this.pm = pm;
    }

	/** The void and /kill still count. */
	@EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
	public void spareTheRevived(EntityDamageEvent e) {
		if (e.getCause() == EntityDamageEvent.DamageCause.VOID || e.getCause() == EntityDamageEvent.DamageCause.KILL) return;
		if (e.getEntity() instanceof Player p && km.isSafe(p.getUniqueId())) e.setCancelled(true);
	}

	/** After everything that softens the blow: enhanced armour alone takes up to 80% off, and without it a blow they would survive looked lethal. */
	@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
	public void knockdownWhenDeadIfHasParty(EntityDamageEvent e) {
		if (!(e.getEntity() instanceof Player player)) return;
		UUID uuid = player.getUniqueId();

		// The party lookup goes to Redis: only for a lethal hit, not for every bit of damage.
		if (player.getHealth() - e.getFinalDamage() > 0) return;
		if (KnockoutPlayer.isKnockedOut(player) || !hasHelper(uuid)) return;
		e.setCancelled(true);
		km.knockdownPlayer(player);
	}

	/** Somebody of the party on this server: those on another one cannot revive. */
	private boolean hasHelper(UUID uuid) {
		var party = pm.getParty(uuid);
		return party != null && party.getMembers().stream().anyMatch(m -> !m.equals(uuid) && Bukkit.getPlayer(m) != null);
	}

	@EventHandler
	public void banInteractionWhileKnockout(PlayerInteractEvent e) {
		var player = e.getPlayer();
		if (KnockoutPlayer.isKnockedOut(player)) {
			e.setCancelled(true);
			InfoUtils.error(player, "기절한 상태에서는 불가합니다.");
		}
	}

	/** Dropping anything gives up. A tick later: the item goes back into the inventory first, so it is left with the rest. */
	@EventHandler(priority = EventPriority.LOWEST)
	public void giveUp(PlayerDropItemEvent e) {
		Player p = e.getPlayer();
		if (km.getKnockoutPlayer(p.getUniqueId()).isEmpty()) return;
		e.setCancelled(true);
		Bukkit.getScheduler().runTask(XmasLegacy.getInstance(), () -> {
			if (p.isOnline() && !p.isDead() && km.getKnockoutPlayer(p.getUniqueId()).isPresent()) p.setHealth(0.0);
		});
	}

    @EventHandler
    public void revivePartyPlayer(PlayerInteractEntityEvent e) {
		if (e.getHand() == EquipmentSlot.OFF_HAND) return;

        Player helper = e.getPlayer();
        UUID uuid = helper.getUniqueId();

		if (KnockoutPlayer.isKnockedOut(helper)) {
			InfoUtils.error(helper, "당신도 기절한 상태입니다!");
			e.setCancelled(true);
			return;
		}
        if (!(e.getRightClicked() instanceof Player downed)) return;
        if (!KnockoutPlayer.isKnockedOut(downed)) return;
		if (FrozenSeal.between(helper.getLocation(), downed.getLocation())) return;

        e.setCancelled(true);

        if (pm.isParty(uuid, downed.getUniqueId())) {
            km.clickProcess(helper, downed);
        }
    }

	@EventHandler
	public void ifDeadWhenKnockedDown(PlayerDeathEvent e) {
		if (e.isCancelled()) return;
		Player player = e.getPlayer();
		UUID uuid = player.getUniqueId();

		if (KnockoutPlayer.isKnockedOut(player)) {
			km.getKnockoutPlayer(uuid).ifPresent(km::removeKnockoutPlayer);
		}
	}

	@EventHandler
	public void playerQuitServerWhileKnockout(PlayerQuitEvent e) {
		Player p = e.getPlayer();
		// Not by the key alone: one left over from a crash may belong to somebody whose items are not synced yet.
		if (km.getKnockoutPlayer(p.getUniqueId()).isEmpty()) return;
		km.removeKnockoutPlayer(p);
		leaving = p;
		try {
			p.setHealth(0.0);
		} finally {
			leaving = null;
			leftDrops = List.of();
		}
		KeyUtils.set(p, key, true);
	}

	/**
	 * HuskSync locks whoever quits (LOWEST) and empties the drops of the locked (NORMAL), but saves the inventory only
	 * at MONITOR, when this death has already emptied it: the items were gone. So they are put back for the death box.
	 */
	@EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
	public void rememberDropsOfLeaving(PlayerDeathEvent e) {
		if (e.getPlayer().equals(leaving)) leftDrops = List.copyOf(e.getDrops());
	}

	@EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
	public void returnDropsOfLeaving(PlayerDeathEvent e) {
		if (e.getPlayer().equals(leaving) && e.getDrops().isEmpty()) e.getDrops().addAll(leftDrops);
	}

	@EventHandler
	public void informPlayerIfLeftWhileKnockout(PlayerJoinEvent e) {
		Player p = e.getPlayer();
		// Left over from a crash: they would stay blind, withering and unable to interact forever.
		if (KnockoutPlayer.isKnockedOut(p) && km.getKnockoutPlayer(p.getUniqueId()).isEmpty()) KnockoutPlayer.clear(p);
		if (KeyUtils.hasKey(p, KnockoutPlayer.left)) {
			KeyUtils.remove(p, key);
			InfoUtils.warn(p, "기절 도중 퇴장하여 사망처리되었습니다.");
		}
	}
}
