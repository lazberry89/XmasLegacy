package org.lazberry.xmaslegacy.role.selection;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.lazberry.xmaslegacy.utils.KeyUtils;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.role.general.RoleTool;
import org.lazberry.xmaslegacy.roles.ServerRoles;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.FloodgateUtils;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.InventoryHelper;
import org.lazberry.xmaslegacy.utils.UserHandler;
import org.lazberry.xmaslegacy.quest.Quests;

@Listeners
@Components.Include(type = ServerType.MAIN)
public class RoleSelectionListener implements Listener {
	private final XmasLegacy plugin;
	private final UserManager um;
	private final RoleTool tools;

	@Inject
	public RoleSelectionListener(XmasLegacy plugin, UserManager um, RoleTool tools) {
		this.plugin = plugin;
		this.um = um;
		this.tools = tools;
	}

	/** Panel art for Java clients; a plain row of icons for Bedrock (no resource pack) or when Oraxen is off. */
	public void open(@NotNull Player p) {
		boolean art = !FloodgateUtils.isFloodgate(p) && Bukkit.getPluginManager().isPluginEnabled("Oraxen");
		p.openInventory(art ? new RolePanelGui(0).getInventory() : new RoleSelectionGui(plugin).getInventory());
	}

	/** The job book from /직업책. */
	@EventHandler
	public void onBookClick(PlayerInteractEntityEvent e) {
		if (e.getHand() != EquipmentSlot.HAND || !KeyUtils.hasKey(e.getRightClicked(), RoleBookCommand.KEY)) return;
		Player p = e.getPlayer();
		var user = um.getUser(p.getUniqueId());
		if (user == null) {
			UserHandler.sendReloadNotice(p);
			return;
		}
		if (user.hasRole()) { // role USER means none yet
			InfoUtils.error(p, "이미 &6{}&f 직업이 있어요.", user.getRole().getKor());
			return;
		}
		open(p);
	}

	@EventHandler
	public void onSelectionGuiClick(InventoryClickEvent e) {
		if (!(e.getWhoClicked() instanceof Player p)) return;
		if (e.getClickedInventory() != e.getView().getTopInventory()) return; // ReadOnlyGuiListener already cancels
		var holder = e.getInventory().getHolder();

		if (holder instanceof RoleSelectionGui) {
			ServerRoles role = RoleSelectionGui.roleOf(e.getCurrentItem());
			if (role != null) select(p, role);
		} else if (holder instanceof RolePanelGui gui) {
			int slot = e.getRawSlot();
			if (slot == RolePanelGui.PREV || slot == RolePanelGui.NEXT) {
				// A new window per page: a window's title, which holds the art, cannot change.
				p.openInventory(new RolePanelGui(gui.page() + (slot == RolePanelGui.NEXT ? 1 : -1)).getInventory());
				p.playSound(p, Sound.ITEM_BOOK_PAGE_TURN, 1f, 1f);
			} else if (slot >= RolePanelGui.SELECT_FROM && slot <= RolePanelGui.SELECT_TO) select(p, gui.role());
		}
	}

	private void select(@NotNull Player p, @NotNull ServerRoles role) {
		p.closeInventory();
		var user = um.getUser(p.getUniqueId());
		if (user == null) {
			UserHandler.sendReloadNotice(p);
			return;
		}
		if (user.hasRole()) { // the window can stay open from before, or be clicked twice
			InfoUtils.error(p, "이미 직업이 있어요.");
			return;
		}
		user.setRole(role);
		Quests.progress(p, "role", role.name(), 1);
		tools.giveIfMissing(p, role);
		InventoryHelper.giveItemOrDrop(p, RoleGuideBook.of(role));
		InfoUtils.info(p, "&6{}&f(이)가 되었어요! 이제 마법책을 눌러 출발하세요.", role.getKor());
		p.playSound(p, Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
	}
}
