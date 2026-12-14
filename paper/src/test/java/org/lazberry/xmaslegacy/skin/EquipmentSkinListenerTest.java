package org.lazberry.xmaslegacy.skin;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EquipmentSkinListenerTest {
	@Test
	void everyMaterialOfAToolSharesTheSetsSkin() {
		assertEquals("aurora_pickaxe", EquipmentSkinListener.skinId("aurora", Material.DIAMOND_PICKAXE));
		assertEquals("aurora_axe", EquipmentSkinListener.skinId("aurora", Material.NETHERITE_AXE));
		assertEquals("aurora_sword", EquipmentSkinListener.skinId("aurora", Material.WOODEN_SWORD));
		assertEquals("aurora_shovel", EquipmentSkinListener.skinId("aurora", Material.GOLDEN_SHOVEL));
		assertEquals("aurora_hoe", EquipmentSkinListener.skinId("aurora", Material.STONE_HOE));
	}

	@Test
	void otherItemsDoNotMatchATool() {
		assertEquals("aurora_paper", EquipmentSkinListener.skinId("aurora", Material.PAPER));
		assertEquals("aurora_apple", EquipmentSkinListener.skinId("aurora", Material.GOLDEN_APPLE));
	}
}
