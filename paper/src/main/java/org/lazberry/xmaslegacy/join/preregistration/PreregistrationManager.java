package org.lazberry.xmaslegacy.join.preregistration;

import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.api.ServerApiManager;
import org.lazberry.xmaslegacy.currency.CurrencyManager;
import org.lazberry.xmaslegacy.food.AgeableCrops;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.settings.Alert;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.InventoryHelper;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Components.Include(type = ServerType.MAIN)
public class PreregistrationManager {
	private final ServerApiManager apiManager;
	private final UserManager userManager;
	private final XmasLegacy plugin;

	@Inject
	public PreregistrationManager(ServerApiManager apiManager, UserManager userManager, XmasLegacy plugin) {
		this.apiManager = apiManager;
		this.userManager = userManager;
		this.plugin = plugin;
	}

	public CompletableFuture<Boolean> isPreregistrationRewardPended(UUID uuid) {
		var user = userManager.getUser(uuid);
		if (user == null || user.isPreregRewarded())
			return CompletableFuture.completedFuture(false);

		return apiManager.isServerOpened()
				.thenCompose(open -> open
						? apiManager.isPreregisteredPlayer(uuid)
						: CompletableFuture.completedFuture(false))
				.exceptionally(e -> false);
	}

	public void grantPreregistrationReward(Player player) {
		var user = userManager.getUser(player.getUniqueId());
		// Checked again: the web lookup is async, so this may run after another grant or after the player left.
		if (user == null || user.isPreregRewarded() || !player.isOnline()) return;

		var currency = CurrencyManager.currency(plugin);
		var c99 = currency.clone();
		c99.setAmount(99);

		var c49 = currency.clone();
		c49.setAmount(49);

		var bread = AgeableCrops.SunFlowerBread();
		bread.setAmount(15);

		InventoryHelper.giveItemOrKeep(player, c99, c49, bread);
		user.setPreregRewarded(true);
		
		player.sendMessage(ColorUtils.chat(Alert.XmasLegacy + " 사전예약 보상이 지급되었습니다!"));
		player.playSound(player, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f);
	}
}
