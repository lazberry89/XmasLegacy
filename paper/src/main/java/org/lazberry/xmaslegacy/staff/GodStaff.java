package org.lazberry.xmaslegacy.staff;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ItemBuilder;
import org.lazberry.xmaslegacy.utils.KeyUtils;

/** The staff item. It carries its selected action in its "god_staff" tag. */
public final class GodStaff {
	private static final String TAG = "god_staff";

	private GodStaff() {}

	public static @NotNull ItemStack create(@NotNull StaffAction action) {
		return ItemBuilder.of(XmasLegacy.getInstance(), Material.STICK)
				.name(ColorUtils.chat("&6&l신의 지팡이 &7[" + action.getKor() + "&7]"))
				.lore(ColorUtils.chat("&f왼손 들기 키 &7- 액션 변경"),
						ColorUtils.chat("&f우클릭 &7- 바라보는 플레이어에게 실행"))
				.setMaxStackSize(1)
				.glint(true)
				.setTag(KeyUtils.get(TAG), action.name())
				.build();
	}

	/** null if the item is not a god staff. */
	public static @Nullable StaffAction actionOf(@Nullable ItemStack item) {
		String name = KeyUtils.get(item, KeyUtils.get(TAG), String.class);
		if (name == null) return null;
		try {
			return StaffAction.valueOf(name);
		} catch (IllegalArgumentException e) {
			return StaffAction.INVENTORY; // made before an action was renamed
		}
	}
}
