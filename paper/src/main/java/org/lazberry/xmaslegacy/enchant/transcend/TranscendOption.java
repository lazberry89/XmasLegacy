package org.lazberry.xmaslegacy.enchant.transcend;

import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.balance.Balance;

/** What a transcendence step can add. Every kind of gear has three, so all of them are offered each time, each with its own grade. */
public enum TranscendOption {
	DAMAGE(Kind.WEAPON, "공격력", "+", "%", Material.IRON_SWORD, 1, 1.5, 2.5),
	MOB_DAMAGE(Kind.WEAPON, "몬스터 피해", "+", "%", Material.BONE, 1.5, 2.5, 4),
	ATTACK_SPEED(Kind.WEAPON, "공격 속도", "+", "%", Material.FEATHER, 0.5, 1, 1.5),

	HEALTH(Kind.ARMOR, "최대 체력", "+", "", Material.GOLDEN_APPLE, 0.5, 1, 2),
	REDUCTION(Kind.ARMOR, "받는 피해", "-", "%", Material.IRON_CHESTPLATE, 0.3, 0.5, 1),
	MOVE_SPEED(Kind.ARMOR, "이동 속도", "+", "%", Material.IRON_BOOTS, 0.3, 0.5, 1),

	MINING_SPEED(Kind.TOOL, "채굴 속도", "+", "%", Material.GOLDEN_PICKAXE, 1, 2, 3),
	DURABILITY(Kind.TOOL, "내구도 소모", "-", "%", Material.IRON_INGOT, 2, 3, 5),
	EXPERIENCE(Kind.TOOL, "채굴 경험치", "+", "%", Material.EXPERIENCE_BOTTLE, 2, 3, 5);

	public enum Kind {
		WEAPON, ARMOR, TOOL;

		public static @Nullable Kind of(@NotNull Material type) {
			String name = type.name();
			if (name.endsWith("_SWORD") || name.endsWith("_AXE")) return WEAPON;
			if (name.endsWith("_PICKAXE") || name.endsWith("_SHOVEL")) return TOOL;
			if (name.endsWith("_HELMET") || name.endsWith("_CHESTPLATE") || name.endsWith("_LEGGINGS") || name.endsWith("_BOOTS")) return ARMOR;
			return null;
		}
	}

	final Kind kind;
	final String label, sign, unit;
	final Material icon;
	private final Balance.Num[] amounts;

	TranscendOption(Kind kind, String label, String sign, String unit, Material icon, double... amounts) {
		this.kind = kind;
		this.label = label;
		this.sign = sign;
		this.unit = unit;
		this.icon = icon;
		this.amounts = new Balance.Num[amounts.length];
		for (var grade : TranscendGrade.values())
			this.amounts[grade.ordinal()] = Balance.of("transcendence." + (kind.name() + "." + name()).toLowerCase().replace('_', '-') + "." + grade.name().toLowerCase(), amounts[grade.ordinal()]);
	}

	double amount(TranscendGrade grade) {
		return amounts[grade.ordinal()].getAsDouble();
	}
}
