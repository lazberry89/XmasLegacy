package org.lazberry.xmaslegacy.enchant.listener.enchantments;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.key.Key;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.icing.PlayerIcingStateReduceEvent;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Warmth (xmaslegacy:warmth, registered by XmasEnchants): like Protection, the levels on every worn armor piece add up,
 * and the total cuts how much the icing state drops each time.
 */
@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class WarmthEnchantListener implements Listener {
	// Per instance, not static: the registry exists only on a running server, so tests can load this class.
	private final Enchantment warmth = RegistryAccess.registryAccess()
			.getRegistry(RegistryKey.ENCHANTMENT)
			.get(Key.key("xmaslegacy", "warmth"));

	static final double PER_LEVEL = 0.10;
	static final double CAP = 0.80; // a full set at level 2 (8 levels) reaches the cap, like Protection's 80%

	@EventHandler(ignoreCancelled = true)
	public void slowIcing(PlayerIcingStateReduceEvent e) {
		if (warmth == null) return; // XmasEnchants is not installed
		int loss = e.getPreviousState() - e.getNextAmount();
		if (loss <= 0) return;

		int levels = 0;
		for (ItemStack armor : e.getPlayer().getInventory().getArmorContents())
			if (armor != null) levels += armor.getEnchantmentLevel(warmth);
		if (levels == 0) return;

		e.setNextAmount(e.getPreviousState() - reducedLoss(loss, levels, ThreadLocalRandom.current().nextDouble()));
	}

	/**
	 * The loss after warmth. The state drops in whole points, so the fraction left over is dropped with that chance:
	 * a loss of 1 cut by 30% is skipped 30% of the time, which averages to the same 0.7.
	 * @param roll a random number in [0, 1)
	 */
	static int reducedLoss(int loss, int levels, double roll) {
		double kept = loss * (1 - Math.min(levels * PER_LEVEL, CAP));
		int whole = (int) kept;
		return whole + (roll < kept - whole ? 1 : 0);
	}
}
