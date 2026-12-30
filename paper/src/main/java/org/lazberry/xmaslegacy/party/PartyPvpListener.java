package org.lazberry.xmaslegacy.party;

import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.utils.ColorUtils;

import java.util.UUID;
import java.util.function.BiPredicate;

/** Members of a party cannot hurt each other. */
@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class PartyPvpListener implements Listener {
	private static @Nullable PartyManager pm;
	/** Two who fight a match in the casino arena, which only the main server has: there a party does not count. */
	public static @NotNull BiPredicate<UUID, UUID> duel = (a, b) -> false;

	@Inject
	public PartyPvpListener(PartyManager partyManager) {
		pm = partyManager;
	}

	/** For abilities that push, stun or hurt whoever is near without naming who did it. */
	public static boolean areFriends(@Nullable Entity a, @Nullable Entity b) {
		return pm != null && a instanceof Player && b instanceof Player && !a.equals(b)
				&& !duel.test(a.getUniqueId(), b.getUniqueId()) && pm.isParty(a.getUniqueId(), b.getUniqueId());
	}

	// The causing entity: whoever shot the arrow, threw the potion or lit the TNT.
	@EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
	public void hurt(EntityDamageByEntityEvent e) {
		Entity by = e.getDamageSource().getCausingEntity();
		if (!areFriends(by, e.getEntity())) return;
		e.setCancelled(true);
		by.sendActionBar(ColorUtils.chat("&c파티원은 공격할 수 없습니다."));
	}
}
