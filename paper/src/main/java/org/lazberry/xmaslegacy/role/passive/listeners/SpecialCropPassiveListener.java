package org.lazberry.xmaslegacy.role.passive.listeners;

import net.momirealms.customcrops.api.event.CropPlantEvent;
import net.momirealms.customcrops.api.event.DropItemActionEvent;
import net.momirealms.customcrops.api.event.QualityCropActionEvent;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.balance.Balance;
import org.lazberry.xmaslegacy.exp.ExpManager;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.role.general.RoleManager;
import org.lazberry.xmaslegacy.roles.ServerRoles;
import org.lazberry.xmaslegacy.user.UserManager;

import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The farmer's passives for CustomCrops, whose crops are no vanilla crop blocks. Only a ripe crop drops its produce, so
 * the drop is the harvest, by hand or by breaking.
 */
@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class SpecialCropPassiveListener extends PassiveListeners implements Listener {
	/** Produce without star qualities, which plugins/CustomCrops/contents/crops drops as a plain item. */
	private static final Set<String> PLAIN_PRODUCE = Set.of("redpacket", "golden_tomato", "APPLE");

	private final RoleManager rm;
	private final ExpManager em;

	@Inject
	public SpecialCropPassiveListener(UserManager um, RoleManager rm, ExpManager em) {
		super(ServerRoles.FARMER, um);
		this.rm = rm;
		this.em = em;
	}

	@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
	public void harvest(QualityCropActionEvent e) {
		var items = e.items();
		if (items.isEmpty() || !(e.context().holder() instanceof Player p)) return;
		canUsePassive(p, u -> {
			var extra = items.getFirst();
			for (int i = Balance.SPECIAL_CROP_EXTRA.roll(); i > 0; i--) items.add(extra.asOne());
			giveExp(p, (int) Math.round(Balance.SPECIAL_CROP_EXP.roll() * Balance.FARMING_EXP.getAsDouble()));
		});
	}

	@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
	public void harvestPlain(DropItemActionEvent e) {
		if (!PLAIN_PRODUCE.contains(e.droppedItemID()) || !(e.context().holder() instanceof Player p)) return;
		canUsePassive(p, u -> {
			e.item(e.item().asQuantity(e.item().getAmount() + Balance.SPECIAL_CROP_EXTRA.roll()));
			giveExp(p, (int) Math.round(Balance.SPECIAL_CROP_EXP.roll() * Balance.FARMING_EXP.getAsDouble()));
		});
	}

	@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
	public void plant(CropPlantEvent e) {
		if (e.point() != 0) return; // a vine that regrows after its harvest
		Player p = e.getPlayer();
		canUsePassive(p, u -> {
			var farmer = rm.farmer();
			if (ThreadLocalRandom.current().nextDouble() < farmer.getPlantingExpChance()) giveExp(p, farmer.getPlantingExp());
			int bonus = farmer.rollBonusGrowth(e.cropConfig().maxPoints());
			if (bonus <= 0) return;
			e.point(bonus);
			Location at = e.location().toCenterLocation();
			at.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, at, 5, 0.2, 0.2, 0.2);
			p.playSound(at, Sound.ITEM_BONE_MEAL_USE, 0.5f, 1.2f);
		});
	}

	private void giveExp(Player p, int amount) {
		if (amount <= 0) return;
		em.addRoleExp(p, amount);
		sendExpAlert(p, amount);
	}
}
