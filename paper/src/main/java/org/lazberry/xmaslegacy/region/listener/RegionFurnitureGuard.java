package org.lazberry.xmaslegacy.region.listener;

import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.region.Region;
import org.lazberry.xmaslegacy.region.RegionManager;
import org.lazberry.xmaslegacy.region.RegionPermission;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.Perms;
import org.lazberry.xmaslegacy.wild.WildWorlds;

/**
 * MyFurniture places and breaks without the block events, so the region rules never see it.
 * Its own events are used by name: its API is in no repository we build from.
 */
@Slf4j
@Components.Include(type = ServerType.WILD)
public class RegionFurnitureGuard implements Initiator {
	private static final String EVENTS = "com.ssomar.score.api.myfurniture.events.";

	private static final String PERMISSION = "mf.furniture.*";

	private final XmasLegacy plugin;
	private final RegionManager rm;

	@Inject
	public RegionFurnitureGuard(XmasLegacy plugin, RegionManager rm) {
		this.plugin = plugin;
		this.rm = rm;
	}

	@Override
	public void init() {
		Plugin score = Bukkit.getPluginManager().getPlugin("SCore");
		if (score == null) return;
		try {
			guard(score, "FurniturePlaceEvent", RegionPermission.PLACE);
			guard(score, "FurnitureBreakEvent", RegionPermission.BREAK);
			// Without it only ops may touch furniture. Opened after the guard stands, and only on this server.
			if (Bukkit.getPluginManager().getPermission(PERMISSION) == null) {
				Bukkit.getPluginManager().addPermission(new Permission(PERMISSION, PermissionDefault.TRUE));
			}
		} catch (ReflectiveOperationException e) {
			log.error("[Region] Furniture is NOT protected: the events of MyFurniture have changed.", e);
		}
	}

	private void guard(Plugin score, String name, RegionPermission permission) throws ReflectiveOperationException {
		var type = Class.forName(EVENTS + name, true, score.getClass().getClassLoader()).asSubclass(Event.class);
		var player = type.getMethod("getPlayer");
		var furniture = type.getMethod("getFurniturePlaced");
		var location = furniture.getReturnType().getMethod("getLocation");
		Bukkit.getPluginManager().registerEvent(type, new Listener() {}, EventPriority.LOW, (l, e) -> {
			if (!type.isInstance(e)) return;
			try {
				Player p = (Player) player.invoke(e);
				if (p == null || allowed(p, (Location) location.invoke(furniture.invoke(e)), permission)) return;
			} catch (ReflectiveOperationException ex) {
				log.error("[Region] Could not check furniture, so it is refused.", ex);
			}
			((Cancellable) e).setCancelled(true);
		}, plugin, true);
	}

	private boolean allowed(@NotNull Player p, @Nullable Location loc, RegionPermission permission) {
		if (Perms.admin(p, "region")) return true;
		Region region = rm.getRegionAt(loc);
		boolean ok = region != null
				? region.allows(p.getUniqueId(), permission)
				// What stays behind when a region is deleted must not stand there for ever.
				: permission == RegionPermission.BREAK && loc != null && loc.getWorld().getName().equals(WildWorlds.WILDERNESS);
		if (!ok) InfoUtils.error(p, permission == RegionPermission.PLACE ? "가구는 내 구역 안에서만 설치할 수 있습니다!" : "다른 사람의 가구는 부술 수 없습니다!");
		return ok;
	}
}
