package org.lazberry.xmaslegacy.enchant;

import org.bukkit.entity.EntityType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BleedingManagerTest {
	private static final double E = 1e-9;

	@Test
	void takesShareOfMaxHealth() {
		assertEquals(3.0, BleedingManager.damage(100, 100, 1, false, false), E);
		assertEquals(5.0, BleedingManager.damage(100, 100, 3, false, false), E);
		assertEquals(5.0, BleedingManager.damage(10, 100, 3, false, false), E); // low current health does not weaken it
	}

	@Test
	void neverBelowMinimum() {
		assertEquals(BleedingManager.MIN_DAMAGE, BleedingManager.damage(2, 2, 3, false, false), E);
	}

	@Test
	void bossesAreCapped() {
		assertEquals(BleedingManager.BOSS_CAP, BleedingManager.damage(500, 500, 3, false, true), E);
	}

	@Test
	void frozenIsABossThoughAZombie() {
		assertTrue(BleedingManager.isBoss(EntityType.ZOMBIE, 1000));
		assertTrue(BleedingManager.isBoss(EntityType.ZOMBIE, 900));
		assertTrue(BleedingManager.isBoss(EntityType.WITHER, 300));
		assertFalse(BleedingManager.isBoss(EntityType.ZOMBIE, 60));
	}

	@Test
	void playersTakeHalfAndSurvive() {
		assertEquals(0.5, BleedingManager.damage(20, 20, 3, true, false), E);    // 20 * 5% / 2
		assertEquals(1.0, BleedingManager.damage(40, 40, 3, true, false), E);
		assertEquals(0.5, BleedingManager.damage(5, 20, 3, true, false), E);     // still a share of max
		assertEquals(0.2, BleedingManager.damage(1.2, 20, 3, true, false), E);   // leaves 1 health
		assertEquals(0.0, BleedingManager.damage(1.0, 20, 3, true, false), E);
	}
}
