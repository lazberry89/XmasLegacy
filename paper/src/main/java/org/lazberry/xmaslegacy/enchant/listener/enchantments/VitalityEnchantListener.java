package org.lazberry.xmaslegacy.enchant.listener.enchantments;

import com.destroystokyo.paper.event.player.PlayerArmorChangeEvent;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;

/**
 * Vitality (xmaslegacy:vitality, registered by XmasEnchants): each worn armor piece adds max health by its level,
 * so a full set at level 3 gives 20 + 4 x 10 = 60 (three rows of hearts). Kept as one player modifier, recomputed
 * whenever armor changes, on join and on respawn.
 */
@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class VitalityEnchantListener implements Listener {
	// Per instance, not static: the registry exists only on a running server, so tests can load this class.
	private final Enchantment vitality = RegistryAccess.registryAccess()
			.getRegistry(RegistryKey.ENCHANTMENT)
			.get(Key.key("xmaslegacy", "vitality"));
	private static final NamespacedKey MODIFIER = new NamespacedKey("xmaslegacy", "vitality");

	/** Health one armor piece adds at levels 1..3. */
	static final double[] PER_PIECE = {0, 4, 7, 10};

	static double bonus(int level) {
		return PER_PIECE[Math.clamp(level, 0, PER_PIECE.length - 1)];
	}

	@EventHandler
	public void onArmorChange(PlayerArmorChangeEvent e) {
		update(e.getPlayer());
	}

	@EventHandler
	public void onJoin(PlayerJoinEvent e) {
		update(e.getPlayer());
	}

	@EventHandler
	public void onRespawn(PlayerRespawnEvent e) {
		// The respawned player's attributes are set up after this event.
		Bukkit.getScheduler().runTask(XmasLegacy.getInstance(), () -> update(e.getPlayer()));
	}

	private void update(Player p) {
		if (vitality == null || !p.isOnline()) return; // XmasEnchants is not installed
		var maxHealth = p.getAttribute(Attribute.MAX_HEALTH);
		if (maxHealth == null) return;

		double total = 0;
		for (ItemStack armor : p.getInventory().getArmorContents())
			if (armor != null) total += bonus(armor.getEnchantmentLevel(vitality));

		var current = maxHealth.getModifier(MODIFIER);
		if (current != null && current.getAmount() == total) return;
		if (current != null) maxHealth.removeModifier(MODIFIER);
		if (total > 0) maxHealth.addTransientModifier(new AttributeModifier(MODIFIER, total,
				AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.ANY));
		// No clamping of health here: any hit fires this event while the worn pieces' own max health is briefly off. The game clamps at the end of the tick.
	}
}
