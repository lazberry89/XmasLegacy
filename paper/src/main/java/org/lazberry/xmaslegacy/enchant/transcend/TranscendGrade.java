package org.lazberry.xmaslegacy.enchant.transcend;

import org.bukkit.Material;
import org.lazberry.xmaslegacy.balance.Balance;

import java.util.random.RandomGenerator;

/** How good one offered option is. */
public enum TranscendGrade {
	COMMON("일반", "&#8FD3FF", Material.LIGHT_BLUE_STAINED_GLASS_PANE, 70),
	ADVANCED("고급", "&#C822FF", Material.MAGENTA_STAINED_GLASS_PANE, 25),
	RARE("희귀", "&#FFC23D", Material.YELLOW_STAINED_GLASS_PANE, 5);

	final String label, color;
	/** Its bar without the resource pack. */
	final Material pane;
	private final Balance.Num weight;

	TranscendGrade(String label, String color, Material pane, int weight) {
		this.label = label;
		this.color = color;
		this.pane = pane;
		this.weight = Balance.of("transcendence.weight." + name().toLowerCase(), weight);
	}

	static TranscendGrade roll(RandomGenerator random) {
		double sum = 0;
		for (var grade : values()) sum += grade.weight.getAsDouble();
		double at = random.nextDouble() * sum;
		for (var grade : values()) if ((at -= grade.weight.getAsDouble()) < 0) return grade;
		return COMMON;
	}
}
