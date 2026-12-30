package org.lazberry.xmaslegacy.prefix;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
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
 * Pages look like the cosmetics menu: a button only where there is a page that way. The title draws the buttons and
 * can't change while open, so turning a page opens a new window.
 */
public class MissionPrefixGui implements ReadOnlyGui {
	private static final int SHOWN_HOLDERS = 5, PAGE_SIZE = PrefixInterface.PREV;

	private final Inventory inventory;
	private final Map<MissionPrefix, List<String>> holders;
	private final Player viewer;
	private final boolean admin;
	private final int page;

	public MissionPrefixGui(@NotNull Map<MissionPrefix, List<String>> holders, @NotNull Player viewer, boolean admin) {
		this(holders, viewer, admin, 0);
	}

	private MissionPrefixGui(Map<MissionPrefix, List<String>> holders, Player viewer, boolean admin, int page) {
		this.holders = holders;
		this.viewer = viewer;
		this.admin = admin;
		this.page = page;
		inventory = PrefixInterface.window(this, viewer, page > 0, page + 1 < pages(MissionPrefix.values().length), "미션 칭호");
		draw();
	}

	static int pages(int titles) {
		return Math.max(1, Math.ceilDiv(titles, PAGE_SIZE));
	}

	/** Opens the page {@code by} pages away. @return false when there is no such page */
	public boolean turn(int by) {
		if (page + by < 0 || page + by >= pages(MissionPrefix.values().length)) return false;
		var next = new MissionPrefixGui(holders, viewer, admin, page + by);
		// next tick: Bukkit forbids opening a window inside the click event that is still running
		Bukkit.getScheduler().runTask(XmasLegacy.getInstance(), () -> viewer.openInventory(next.getInventory()));
		return true;
	}

	private void draw() {
		MissionPrefix[] prefixes = MissionPrefix.values();
		for (int slot = 0; slot < PAGE_SIZE; slot++) {
			int i = page * PAGE_SIZE + slot;
			if (i < prefixes.length) inventory.setItem(slot, item(prefixes[i], holders.getOrDefault(prefixes[i], List.of()), viewer.getName(), admin));
		}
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
