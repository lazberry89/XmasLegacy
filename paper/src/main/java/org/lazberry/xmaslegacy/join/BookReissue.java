package org.lazberry.xmaslegacy.join;

import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.role.selection.RoleGuideBook;
import org.lazberry.xmaslegacy.roles.ServerRoles;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.Documents;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.InventoryHelper;
import org.lazberry.xmaslegacy.utils.KeyUtils;
import org.lazberry.xmaslegacy.wild.WildGuideBook;
import org.lazberry.xmaslegacy.wild.WildGuideListener;

import java.util.ArrayList;
import java.util.List;

/** Written books never change once given: whoever has an outdated one gets the corrected one, once. Change {@link #DONE} to do it again. */
@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class BookReissue implements Listener {
	private static final NamespacedKey DONE = KeyUtils.get("books_2026_12_26"), SURVIVAL_GIVEN = KeyUtils.get("foodKey"); // AbstractNpc's

	private final XmasLegacy plugin;
	private final UserManager um;

	@Inject
	public BookReissue(XmasLegacy plugin, UserManager um) {
		this.plugin = plugin;
		this.um = um;
	}

	/** Five seconds later, like RoleToolListener: the user and their job may still be loading. */
	@EventHandler(priority = EventPriority.LOWEST)
	public void onReady(PlayerDataReadyEvent e) {
		var p = e.getPlayer();
		if (KeyUtils.hasKey(p, DONE)) return;
		boolean hadWildGuide = KeyUtils.hasKey(p, WildGuideListener.GIVEN); // read before that listener gives the first one
		Bukkit.getScheduler().runTaskLater(plugin, () -> give(p, hadWildGuide), 100);
	}

	private void give(Player p, boolean hadWildGuide) {
		var user = um.getUser(p.getUniqueId());
		if (user == null || !p.isOnline() || p.isDead() || KeyUtils.hasKey(p, DONE)) return; // next join
		KeyUtils.set(p, DONE, true);

		List<ItemStack> books = new ArrayList<>();
		if (KeyUtils.hasKey(p, SURVIVAL_GIVEN)) books.add(Documents.IcingDocument());
		if (hadWildGuide) books.add(WildGuideBook.create());
		if (user.getRole() == ServerRoles.HUNTER) books.add(RoleGuideBook.of(ServerRoles.HUNTER));
		if (books.isEmpty()) return;
		InventoryHelper.giveItemOrKeep(p, books.toArray(ItemStack[]::new));
		InfoUtils.info(p, "내용이 바뀐 안내서를 새로 드렸습니다. 예전 책 대신 새 책을 읽어 주세요.");
	}
}
