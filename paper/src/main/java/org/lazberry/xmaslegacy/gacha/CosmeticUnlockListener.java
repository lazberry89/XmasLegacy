package org.lazberry.xmaslegacy.gacha;

import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.api.PermissionHandler;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.utils.InfoUtils;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Right-clicking a cosmetic item unlocks the cosmetic and uses the item up, unless the player already has it. */
@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class CosmeticUnlockListener implements Listener {
	private final XmasLegacy plugin;
	private final CosmeticTags tags;
	/** Players whose unlock is still being saved, so a double click cannot use two items for one cosmetic. */
	private final Set<UUID> pending = new HashSet<>();

	@Inject
	public CosmeticUnlockListener(XmasLegacy plugin, CosmeticTags tags) {
		this.plugin = plugin;
		this.tags = tags;
	}

	@EventHandler(priority = EventPriority.LOW)
	public void unlock(PlayerInteractEvent e) {
		if (e.getHand() != EquipmentSlot.HAND) return;
		if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
		Player p = e.getPlayer();
		ItemStack item = p.getInventory().getItemInMainHand();
		String id = tags.cosmeticOf(item);
		if (id == null) return;
		e.setCancelled(true);

		String node = CosmeticTags.permission(id);
		if (p.hasPermission(node) || PermissionHandler.hasPermission(p.getUniqueId(), node)) {
			InfoUtils.error(p, "이미 보유한 아이템입니다.");
			return;
		}
		if (!pending.add(p.getUniqueId())) return;

		ItemStack used = item.asOne();
		item.subtract(); // taken now; given back below if saving fails
		PermissionHandler.addPermission(p.getUniqueId(), node).whenComplete((ok, err) ->
				p.getScheduler().run(plugin, task -> {
					pending.remove(p.getUniqueId());
					if (Boolean.TRUE.equals(ok)) {
						InfoUtils.info(p, "치장을 획득했어요! 치장 메뉴에서 장착할 수 있어요.");
						p.playSound(p, Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.4f);
					} else {
						p.getInventory().addItem(used).values().forEach(left -> p.getWorld().dropItem(p.getLocation(), left));
						InfoUtils.error(p, "치장 지급에 실패했어요. 잠시 후 다시 시도해주세요.");
					}
				}, () -> pending.remove(p.getUniqueId())));
	}
}
