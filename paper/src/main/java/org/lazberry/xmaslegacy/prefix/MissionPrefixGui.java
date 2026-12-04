package org.lazberry.xmaslegacy.prefix;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ItemBuilder;
import org.lazberry.xmaslegacy.utils.ReadOnlyGui;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * {@code /미션칭호}: every mission prefix. The condition shows when the prefix is public, when somebody already owns it,
 * or to admins; otherwise it is scrambled. Owned prefixes glint and list their owners.
 */
public class MissionPrefixGui implements ReadOnlyGui {
	private static final int SHOWN_HOLDERS = 5;

	private final Inventory inventory;

	public MissionPrefixGui(@NotNull Map<MissionPrefix, List<String>> holders, @NotNull String viewer, boolean admin) {
		MissionPrefix[] prefixes = MissionPrefix.values();
		inventory = Bukkit.createInventory(this, Math.max(9, (prefixes.length + 8) / 9 * 9), ColorUtils.chat("&8미션 칭호"));
		for (int i = 0; i < prefixes.length && i < inventory.getSize(); i++)
			inventory.setItem(i, item(prefixes[i], holders.getOrDefault(prefixes[i], List.of()), viewer, admin));
	}

	private static ItemStack item(MissionPrefix prefix, List<String> owners, String viewer, boolean admin) {
		List<Component> lore = new ArrayList<>();
		lore.add(c(""));
		lore.add(c("&e획득 조건"));
		lore.add(c(" " + condition(prefix, !owners.isEmpty(), admin)));
		if (admin && !prefix.isPublic()) lore.add(c(" &c(관리자에게만 보이는 숨겨진 조건)"));
		lore.add(c(""));
		lore.add(c(prefix.isReusable() ? "&7여러 명이 얻을 수 있는 칭호" : "&6단 한 명만 얻을 수 있는 칭호"));

		if (owners.isEmpty()) {
			lore.add(c("&8아직 아무도 얻지 못했습니다."));
		} else {
			lore.add(c("&a보유자 &f(" + owners.size() + "명)"));
			owners.stream().limit(SHOWN_HOLDERS).forEach(name -> lore.add(c(" &f" + name)));
			if (owners.size() > SHOWN_HOLDERS) lore.add(c(" &7외 " + (owners.size() - SHOWN_HOLDERS) + "명"));
			if (owners.contains(viewer)) lore.add(c("&a✔ 내가 보유 중"));
		}

		return ItemBuilder.of(XmasLegacy.getInstance(), Material.NAME_TAG)
				.name(prefix.prefix().decoration(TextDecoration.ITALIC, false))
				.lore(lore)
				.setGlint(!owners.isEmpty())
				.hideAllFlags()
				.build();
	}

	/** Public, already won, or an admin looking: readable. Otherwise the same length in magic letters. */
	static @NotNull String condition(@NotNull MissionPrefix prefix, boolean owned, boolean admin) {
		String text = prefix.getDescription().isBlank() ? "알려지지 않은 조건" : prefix.getDescription();
		return prefix.isPublic() || owned || admin ? "&f" + text : "&7&k" + text;
	}

	private static Component c(String text) {
		return ColorUtils.chat(text).decoration(TextDecoration.ITALIC, false);
	}

	@Override
	public @NotNull Inventory getInventory() {
		return inventory;
	}
}
