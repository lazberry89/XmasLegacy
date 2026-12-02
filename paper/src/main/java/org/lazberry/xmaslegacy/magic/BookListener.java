package org.lazberry.xmaslegacy.magic;

import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.lazberry.xmaslegacy.location.DestinationType;
import org.lazberry.xmaslegacy.location.SpawnRepository;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.KeyUtils;
import org.lazberry.xmaslegacy.utils.ServerTransfer;
import org.lazberry.xmaslegacy.utils.UserHandler;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.role.selection.RoleSelectionListener;

@Components.Include(type = ServerType.MAIN)
public class BookListener implements Listener {
	private final SpawnRepository repository;
	private final UserManager um;
	private final RoleSelectionListener roles;

	@Inject
	public BookListener(SpawnRepository repository, UserManager um, RoleSelectionListener roles) {
		this.repository = repository;
		this.um = um;
		this.roles = roles;
	}

	@EventHandler
	public void onBookClick(PlayerInteractEntityEvent e) {
		if (e.getHand() != EquipmentSlot.HAND) return; // once per hand otherwise
		var player = e.getPlayer();
		var target = e.getRightClicked();

		if (KeyUtils.hasKey(target, MagicBook.key)) {
			var user = um.getUser(player.getUniqueId());
			if (user == null) {
				UserHandler.sendReloadNotice(player);
				return;
			}
			if (!user.hasRole()) { // first pick a job, then the book sends them off
				roles.open(player);
				return;
			}
			Location destination = repository.get(DestinationType.PORT).getSpawn();
			if (destination == null) {
				InfoUtils.error(player, "위치가 설정되지 않았습니다. 관리자에게 문의해주세요.");
				return;
			}
			ServerTransfer.dramaticTeleport(player, destination);
		}
	}
}
