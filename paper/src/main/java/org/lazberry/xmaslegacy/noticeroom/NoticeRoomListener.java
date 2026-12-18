package org.lazberry.xmaslegacy.noticeroom;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.*;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.join.PlayerDataReadyEvent;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.Perms;

/** Gets players into the notice room and keeps them seated, safe and quiet while they listen. */
@Listeners
@Components.Include(type = ServerType.MAIN)
public class NoticeRoomListener implements Listener {
	/** Farther than this from the seat means something else moved the player: the session ends. */
	private static final double LEAVE_DISTANCE = 1.5;

	private final NoticeRoomManager room;

	@Inject
	public NoticeRoomListener(@NotNull NoticeRoomManager room) {
		this.room = room;
	}

	@EventHandler
	public void onReady(PlayerDataReadyEvent e) {
		room.onDataReady(e.getPlayer());
	}

	@EventHandler
	public void onPack(PlayerResourcePackStatusEvent e) {
		room.onPackStatus(e.getPlayer(), e.getStatus());
	}

	@EventHandler
	public void onJoin(PlayerJoinEvent e) {
		room.hideFromRoom(e.getPlayer());
	}

	@EventHandler
	public void onQuit(PlayerQuitEvent e) {
		room.abort(e.getPlayer());
	}

	@EventHandler
	public void onSneak(PlayerToggleSneakEvent e) {
		if (e.isSneaking()) room.skip(e.getPlayer());
	}

	@EventHandler(priority = EventPriority.LOWEST)
	public void onMove(PlayerMoveEvent e) {
		if (!room.inRoom(e.getPlayer()) || !e.hasChangedPosition()) return;
		e.setCancelled(true);
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onTeleport(PlayerTeleportEvent e) {
		var seat = room.seat();
		if (!room.inRoom(e.getPlayer()) || seat == null) return;
		if (e.getTo().getWorld() != seat.getWorld() || e.getTo().distance(seat) > LEAVE_DISTANCE) room.abort(e.getPlayer());
	}

	@EventHandler(priority = EventPriority.LOWEST)
	public void onCommand(PlayerCommandPreprocessEvent e) {
		Player p = e.getPlayer();
		if (!room.inRoom(p) || Perms.admin(p, "notice")) return;
		e.setCancelled(true);
		InfoUtils.warn(p, "안내를 듣는 중에는 명령어를 쓸 수 없습니다. 웅크리면 다음 문장으로 넘어갑니다.");
	}

	@EventHandler(priority = EventPriority.LOWEST)
	public void onInteract(PlayerInteractEvent e) {
		if (room.inRoom(e.getPlayer())) e.setCancelled(true);
	}

	@EventHandler(priority = EventPriority.LOWEST)
	public void onInteractEntity(PlayerInteractEntityEvent e) {
		if (room.inRoom(e.getPlayer())) e.setCancelled(true);
	}

	@EventHandler(priority = EventPriority.LOWEST)
	public void onDamage(EntityDamageEvent e) {
		// The guide too: invulnerability alone does not stop creative-mode hits.
		if (e.getEntity() instanceof Player p && room.inRoom(p) || room.isNpc(e.getEntity())) e.setCancelled(true);
	}

	@EventHandler(priority = EventPriority.LOWEST)
	public void onHunger(FoodLevelChangeEvent e) {
		if (e.getEntity() instanceof Player p && room.inRoom(p)) e.setCancelled(true);
	}
}
