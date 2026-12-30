package org.lazberry.xmaslegacy.role.passive.listeners;

import org.bukkit.entity.Ghast;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Slime;
import org.bukkit.entity.Zombie;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HunterBountyTest {
	private static LivingEntity mob(Class<? extends LivingEntity> type, SpawnReason reason) {
		return (LivingEntity) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
				(proxy, method, args) -> method.getName().equals("getEntitySpawnReason") ? reason : null);
	}

	@Test
	void naturalMonstersAndGhastsPay() {
		assertTrue(HunterPassiveListener.hasBounty(mob(Zombie.class, SpawnReason.NATURAL)));
		assertTrue(HunterPassiveListener.hasBounty(mob(Ghast.class, SpawnReason.NATURAL)));
	}

	@Test
	void paysOncePerWaitAndSkippedKillsDoNotRestartIt() {
		var paid = new HashMap<UUID, Long>();
		UUID a = UUID.randomUUID(), b = UUID.randomUUID();
		assertTrue(HunterPassiveListener.claim(paid, a, 10_000, 3));
		assertFalse(HunterPassiveListener.claim(paid, a, 12_999, 3));
		assertTrue(HunterPassiveListener.claim(paid, b, 12_999, 3));
		assertTrue(HunterPassiveListener.claim(paid, a, 13_000, 3));
	}

	@Test
	void spawnerMobsAndSplittingSlimesDoNot() {
		assertFalse(HunterPassiveListener.hasBounty(mob(Zombie.class, SpawnReason.SPAWNER)));
		assertFalse(HunterPassiveListener.hasBounty(mob(Zombie.class, SpawnReason.TRIAL_SPAWNER)));
		assertFalse(HunterPassiveListener.hasBounty(mob(Slime.class, SpawnReason.SLIME_SPLIT)));
	}
}
