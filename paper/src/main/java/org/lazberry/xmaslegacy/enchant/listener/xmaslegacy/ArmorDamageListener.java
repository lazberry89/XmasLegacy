package org.lazberry.xmaslegacy.enchant.listener.xmaslegacy;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.lazberry.xmaslegacy.icing.FrostCurse;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.enchant.EnchantManager;
import org.lazberry.xmaslegacy.enchant.transcend.TranscendOption;
import org.lazberry.xmaslegacy.enchant.transcend.Transcendence;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.wild.frozen.FrozenBoss;

@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class ArmorDamageListener implements Listener {
	private static final double CURSE_SHARE = 0.25; // a full set at +10 takes 80% off a blow and 20% off the frost curse and Frozen's magic

	private final EnchantManager enchantManager;

	@Inject
	public ArmorDamageListener(EnchantManager enchantManager) {
		this.enchantManager = enchantManager;
	}

	@EventHandler(ignoreCancelled = true) // before BleedingListener sets its ticks back, and KnockoutListener asks whether it kills
	public void onPlayerDamage(EntityDamageEvent event) {
		if (!(event.getEntity() instanceof Player player)) return;

		EntityDamageEvent.DamageCause cause = event.getCause();
		boolean curse = event.getDamageSource().getDamageType() == FrostCurse.TYPE; // Bukkit names it CUSTOM, not FREEZE
		if (cause == EntityDamageEvent.DamageCause.FREEZE ||
				cause == EntityDamageEvent.DamageCause.FALL ||
				cause == EntityDamageEvent.DamageCause.POISON ||
				cause == EntityDamageEvent.DamageCause.STARVATION ||
				curse && event.getDamageSource().getCausingEntity() == null) { // the price of having no warmth left
			return;
		}

		boolean cold = curse || FrozenBoss.isMagic(event.getDamageSource());
		double totalReduction = 0.0;
		double transcended = 1.0; // of what is left after that: adding to the 80% would make each point worth five

		for (ItemStack armor : player.getInventory().getArmorContents()) {
			if (armor == null || armor.getType().isAir()) continue;

			// PDC에서 강화 레벨을 읽어옴
			Integer lvl = enchantManager.getEnchantLevel(armor);
			if (lvl == null || lvl <= 0) continue;

			// 실시간으로 EnchantManager의 계산 메서드 호출
			double reduction = enchantManager.calculateArmorReduction(armor.getType(), lvl);
			totalReduction += reduction;
			transcended *= Math.max(0, 1 - Transcendence.total(armor, TranscendOption.REDUCTION) / 100);
		}

		if (totalReduction > 0.0) {
			totalReduction = Math.min(totalReduction, 95.0) * (cold ? CURSE_SHARE : 1);

			double originalDamage = event.getDamage();
			double finalDamage = originalDamage * (1.0 - (totalReduction / 100.0)) * (cold ? 1 : transcended);

			event.setDamage(finalDamage);
		}
	}
}
