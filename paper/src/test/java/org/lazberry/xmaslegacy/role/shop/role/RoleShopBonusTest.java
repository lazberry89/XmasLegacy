package org.lazberry.xmaslegacy.role.shop.role;

import org.junit.jupiter.api.Test;
import org.lazberry.xmaslegacy.prefix.RoleMastery;
import org.lazberry.xmaslegacy.roles.ServerRoles;
import org.lazberry.xmaslegacy.user.User;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RoleShopBonusTest {

	private static User user(ServerRoles role, RoleMastery mastery) {
		User user = new User(UUID.randomUUID(), role, "tester");
		user.setMastery(mastery);
		return user;
	}

	@Test
	void ownJobEarnsTenPercentPlusMastery() {
		assertEquals(1100, RoleShop.sellValue(user(ServerRoles.MINER, RoleMastery.BEGINNER), ServerRoles.MINER, 1000));
		assertEquals(1150, RoleShop.sellValue(user(ServerRoles.MINER, RoleMastery.SILVER), ServerRoles.MINER, 1000));
		assertEquals(1300, RoleShop.sellValue(user(ServerRoles.MINER, RoleMastery.INFINITE), ServerRoles.MINER, 1000));
	}

	@Test
	void otherJobsAndNoJobGetTheBasePrice() {
		assertEquals(1000, RoleShop.sellValue(user(ServerRoles.FARMER, RoleMastery.INFINITE), ServerRoles.MINER, 1000));
		assertEquals(1000, RoleShop.sellValue(user(ServerRoles.USER, RoleMastery.BEGINNER), ServerRoles.MINER, 1000));
	}
}
