package org.lazberry.xmaslegacy.knockout;

import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityDamageEvent;
import org.junit.jupiter.api.Test;
import org.lazberry.xmaslegacy.enchant.listener.enchantments.BleedingListener;
import org.lazberry.xmaslegacy.enchant.listener.xmaslegacy.ArmorDamageListener;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Party members with +10 armour were knocked out by blows that would have taken a few hearts. */
class KnockoutOrderTest {
	private static int slot(Class<?> listener, String method) throws Exception {
		return listener.getMethod(method, EntityDamageEvent.class).getAnnotation(EventHandler.class).priority().getSlot();
	}

	@Test
	void asksWhetherItKillsAfterTheArmour() throws Exception {
		int armour = slot(ArmorDamageListener.class, "onPlayerDamage"), bleed = slot(BleedingListener.class, "keepTickDamage");
		assertTrue(armour < bleed);
		assertTrue(bleed < slot(KnockoutListener.class, "knockdownWhenDeadIfHasParty"));
	}
}
