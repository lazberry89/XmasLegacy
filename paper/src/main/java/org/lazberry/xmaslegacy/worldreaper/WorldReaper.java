package org.lazberry.xmaslegacy.worldreaper;

import org.lazberry.xmaslegacy.balance.Balance;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ItemBuilder;
import org.lazberry.xmaslegacy.utils.KeyUtils;

/** The world reaper item, told apart by its "world_reaper" tag. */
public final class WorldReaper {
	private static final String TAG = "world_reaper";

	private WorldReaper() {}

	public static @NotNull ItemStack create() {
		return ItemBuilder.of(XmasLegacy.getInstance(), Material.RECOVERY_COMPASS)
				.name(ColorUtils.chat("&b&l월드리퍼"))
				.lore(ColorUtils.chat("&f우클릭 &7- 해금한 장소로 이동"),
						ColorUtils.chat("&7신호기 근처에 가면 그 장소가 해금됩니다."),
						ColorUtils.chat("&8야생에서는 재사용 대기 " + Balance.REAPER_SECONDS.getAsInt() + "초"))
				.setMaxStackSize(1)
				.glint(true)
				.setTag(KeyUtils.get(TAG), TAG)
				.build();
	}

	public static boolean is(@Nullable ItemStack item) {
		return KeyUtils.get(item, KeyUtils.get(TAG), String.class) != null;
	}
}
