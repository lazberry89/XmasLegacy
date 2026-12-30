package org.lazberry.xmaslegacy.icing;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.KeyUtils;
import org.lazberry.xmaslegacy.utils.UserHandler;

import java.util.concurrent.ThreadLocalRandom;

@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class IcingListener implements Listener {
	private final UserManager um;
	private final IcingBossBarManager bm;

	@Inject
	public IcingListener(UserManager um, IcingBossBarManager bm) {
		this.um = um;
		this.bm = bm;
	}

	@EventHandler
	public void resetIcingWhenDead(PlayerDeathEvent e) {
		Player p = e.getPlayer();
		var user = um.getUser(p.getUniqueId());
		if (user != null) user.setIcingState(100);
	}

	/** Like vanilla's freezing death by someone, with the curse as the attacker. */
	@EventHandler(ignoreCancelled = true)
	public void cursedDeathMessage(PlayerDeathEvent e) {
		var type = e.getDamageSource().getDamageType();
		if (type != FrostCurse.TYPE || e.deathMessage() == null) return;
		e.deathMessage(Component.textOfChildren(e.getPlayer().teamDisplayName(), Component.text("님이 빙결 저주에 의해 얼어 죽었습니다.")));
	}

	@EventHandler
	public void removeWhenLeave(PlayerQuitEvent e) {
		bm.removeBar(e.getPlayer());
	}

	@EventHandler
	public void removeImmuneWhenJoin(PlayerJoinEvent e) {
		Player p = e.getPlayer();
		var user = um.getUser(p.getUniqueId());
		if (user == null) return;

		if (user.isImmuneToIcing()) user.setImmuneToIcing(false);
	}

	@EventHandler
	public void rechargeIcingStateWhenConsumeSunFlower(PlayerItemConsumeEvent e) {
		final var key = KeyUtils.get("farmer");
		Player p = e.getPlayer();
		ItemStack item = e.getItem();

		var user = um.getUser(p.getUniqueId());
		if (user == null) {
			UserHandler.sendReloadNotice(p);
			return;
		}

		if (KeyUtils.hasKey(item, key, PersistentDataType.STRING, "sunflower_bread")) {
			user.addIcingState(ThreadLocalRandom.current().nextInt(10, 16));
			p.setFoodLevel(Math.min(20, p.getFoodLevel() + 4));
			p.setSaturation(Math.min(p.getFoodLevel(), p.getSaturation() + 4));
		}
	}
}
