package org.lazberry.xmaslegacy.wild.frozen;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.inventory.ItemStack;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.advancement.Advancements;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.KeyUtils;
import org.lazberry.xmaslegacy.utils.Perms;

/** The frozen heart: thrown on the ground of the frozen mist, it wakes Frozen there. */
@Listeners
@Components.Include(type = {ServerType.MAIN, ServerType.WILD})
public class FrozenSummon implements Listener {
	private static final int WAIT = 20 * 5; // for it to land

	private final XmasLegacy plugin;
	private final FrozenBoss boss;

	@Inject
	public FrozenSummon(XmasLegacy plugin, FrozenBoss boss) {
		this.plugin = plugin;
		this.boss = boss;
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void thrown(PlayerDropItemEvent e) {
		Item item = e.getItemDrop();
		if (!KeyUtils.hasKey(item.getItemStack(), FrozenHeart.KEY)) return;
		Player by = e.getPlayer();
		int[] waited = {0};
		item.getScheduler().runAtFixedRate(plugin, t -> {
			item.getWorld().spawnParticle(Particle.SNOWFLAKE, item.getLocation().add(0, 0.3, 0), 3, 0.15, 0.15, 0.15, 0.02);
			if (item.isOnGround()) {
				t.cancel();
				landed(item, by);
			} else if ((waited[0] += 2) >= WAIT) t.cancel();
		}, null, 2, 2);
	}

	private void landed(Item item, Player by) {
		Location at = item.getLocation();
		String why = FrozenMist.isAt(at) || Perms.admin(by, "frozen") ? boss.refuse(at, "프로즌") : "얼어붙은 심장은 안개 낀 땅에서만 반응합니다.";
		if (why != null) {
			InfoUtils.error(by, why);
			return; // it stays there to be picked up again
		}
		ItemStack left = item.getItemStack();
		left.subtract();
		if (left.isEmpty()) item.remove();
		else item.setItemStack(left);
		at.setDirection(by.getWorld() == at.getWorld() ? by.getLocation().toVector().subtract(at.toVector()).setY(0) : at.getDirection()); // he rises facing the one who called
		boss.begin(at, by);
		by.sendMessage(ColorUtils.chat("&b프로즌이 깨어납니다. 소환한 사람과 그 파티원만 싸울 수 있습니다."));
		Advancements.grant(by, "frozen_summon");
	}
}
