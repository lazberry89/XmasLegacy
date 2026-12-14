package org.lazberry.xmaslegacy.staff;

import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.Perms;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class GodStaffListener implements Listener {
	private static final int RANGE = 30;
	/** One click on a player can arrive as two events, and a held button repeats every 4 ticks. */
	private static final int SAME_CLICK_TICKS = 5;

	private final GodStaffManager manager;
	private final Map<UUID, Integer> lastClick = new HashMap<>();

	@Inject
	public GodStaffListener(GodStaffManager manager) {
		this.manager = manager;
	}

	@EventHandler(priority = EventPriority.LOWEST)
	public void nextAction(PlayerSwapHandItemsEvent e) {
		Player p = e.getPlayer();
		StaffAction action = GodStaff.actionOf(p.getInventory().getItemInMainHand());
		if (action == null || !Perms.admin(p, GodStaffManager.PERMISSION)) return;
		e.setCancelled(true);
		StaffAction next = action.next();
		p.getInventory().setItemInMainHand(GodStaff.create(next));
		p.sendActionBar(ColorUtils.chat("&6신의 지팡이 &7» " + next.getKor()));
		p.playSound(p, Sound.UI_BUTTON_CLICK, 0.4f, 1.6f);
	}

	@EventHandler(priority = EventPriority.LOWEST)
	public void useInAir(PlayerInteractEvent e) {
		if (!e.getAction().isRightClick() || e.getHand() != EquipmentSlot.HAND) return;
		if (use(e.getPlayer(), null)) e.setCancelled(true);
	}

	@EventHandler(priority = EventPriority.LOWEST)
	public void useOnEntity(PlayerInteractEntityEvent e) {
		if (e.getHand() != EquipmentSlot.HAND) return;
		if (use(e.getPlayer(), e.getRightClicked())) e.setCancelled(true);
	}

	/** @return whether the player used a god staff */
	private boolean use(Player p, @Nullable Entity clicked) {
		StaffAction action = GodStaff.actionOf(p.getInventory().getItemInMainHand());
		if (action == null || !Perms.admin(p, GodStaffManager.PERMISSION)) return false;

		int now = Bukkit.getCurrentTick();
		Integer before = lastClick.put(p.getUniqueId(), now);
		if (before != null && now - before <= SAME_CLICK_TICKS) return true;
		if (action == StaffAction.LEASH && manager.release(p)) return true;

		Entity entity = clicked instanceof Player ? clicked : p.getTargetEntity(RANGE);
		// The lookup leaves out NPCs, which are Player entities too.
		if (entity instanceof Player target && target.equals(Bukkit.getPlayer(target.getUniqueId()))) manager.run(p, target, action);
		else p.sendActionBar(ColorUtils.chat("&c바라보는 곳에 플레이어가 없습니다."));
		return true;
	}

	@EventHandler(priority = EventPriority.LOWEST)
	public void onClick(InventoryClickEvent e) {
		var holder = e.getView().getTopInventory().getHolder(false);
		if (holder instanceof InventoryMirror mirror) {
			mirror.sync();
			if (isFiller(e.getRawSlot())) e.setCancelled(true);
		} else if (holder instanceof SinInterface sin) {
			e.setCancelled(true);
			Player staff = (Player) e.getWhoClicked();
			if (!sin.target().isOnline()) {
				staff.closeInventory();
				InfoUtils.error(staff, "플레이어가 서버를 나갔습니다.");
			} else if (sin.click(e.getRawSlot())) {
				staff.playSound(staff, Sound.UI_BUTTON_CLICK, 0.4f, 1.0f);
				log.info("[GodStaff] {} set the sin points of {} to {}", staff.getName(), sin.target().getName(), sin.points());
			}
		}
	}

	@EventHandler(priority = EventPriority.LOWEST)
	public void onDrag(InventoryDragEvent e) {
		var holder = e.getView().getTopInventory().getHolder(false);
		if (holder instanceof InventoryMirror mirror) {
			mirror.sync();
			if (e.getRawSlots().stream().anyMatch(GodStaffListener::isFiller)) e.setCancelled(true);
		} else if (holder instanceof SinInterface) {
			e.setCancelled(true);
		}
	}

	private static boolean isFiller(int rawSlot) {
		return rawSlot >= 0 && rawSlot < InventoryMirror.SIZE && InventoryMirror.realSlot(rawSlot) < 0;
	}

	@EventHandler
	public void onClose(InventoryCloseEvent e) {
		if (e.getInventory().getHolder(false) instanceof InventoryMirror mirror) manager.onClose(mirror);
	}

	/** Servers without allow-flight would kick a player the leash holds in the air. */
	@EventHandler
	public void keepLeashed(PlayerKickEvent e) {
		if (e.getCause() == PlayerKickEvent.Cause.FLYING_PLAYER && manager.isLeashed(e.getPlayer())) e.setCancelled(true);
	}

	@EventHandler(priority = EventPriority.LOWEST)
	public void onQuit(PlayerQuitEvent e) {
		lastClick.remove(e.getPlayer().getUniqueId());
		manager.onQuit(e.getPlayer());
	}
}
