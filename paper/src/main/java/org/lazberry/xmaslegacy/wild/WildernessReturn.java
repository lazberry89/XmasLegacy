package org.lazberry.xmaslegacy.wild;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.utils.KeyUtils;

import java.util.List;

/** Remembers where a player last left the wilderness, for the ways back into it. Dying is not leaving: the death box is reached on foot. */
@Listeners
@Components.Include(type = ServerType.WILD)
public class WildernessReturn implements Listener {
	private static final int PORTAL_COOLDOWN_TICKS = 100;

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void teleport(PlayerTeleportEvent e) {
		remember(e);
	}

	/** Has handlers of its own: {@link #teleport} does not hear of portals. */
	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void portal(PlayerPortalEvent e) {
		remember(e);
	}

	private static void remember(PlayerTeleportEvent e) {
		Location from = e.getFrom();
		if (!from.getWorld().getName().equals(WildWorlds.WILDERNESS) || e.getTo() == null || from.getWorld().equals(e.getTo().getWorld())) return;
		e.getPlayer().getPersistentDataContainer().set(key(from.getWorld()), PersistentDataType.LIST.doubles(),
				List.of(from.getX(), from.getY(), from.getZ(), (double) from.getYaw(), (double) from.getPitch()));
	}

	/** Holds x, y, z, yaw, pitch. A regenerated land has a new id: old spots may be inside a hill there. */
	private static NamespacedKey key(World wilderness) {
		return KeyUtils.get("last_wilderness_" + wilderness.getUID());
	}

	/** Where the player last left the wilderness, or null if they never did. */
	public static @Nullable Location spot(@NotNull Player p) {
		World world = Bukkit.getWorld(WildWorlds.WILDERNESS);
		if (world == null) return null;
		List<Double> last = p.getPersistentDataContainer().get(key(world), PersistentDataType.LIST.doubles());
		return last == null || last.size() != 5 ? null
				: new Location(world, last.get(0), last.get(1), last.get(2), last.get(3).floatValue(), last.get(4).floatValue());
	}

	/** Call when sending a player to {@link #spot}: they may have left through a portal, which would take them again. */
	public static void holdPortal(@NotNull Player p) {
		p.setPortalCooldown(PORTAL_COOLDOWN_TICKS);
	}
}
