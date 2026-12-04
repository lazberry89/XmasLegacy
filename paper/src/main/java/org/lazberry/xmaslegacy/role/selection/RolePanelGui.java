package org.lazberry.xmaslegacy.role.selection;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.roles.ServerRoles;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ItemBuilder;
import org.lazberry.xmaslegacy.utils.ReadOnlyGui;

/**
 * Java client job window: the whole top of a 6-row chest is the panel art (design/role_gui), drawn by two Oraxen
 * glyphs in the title. The art already draws the buttons, so the slots under them only hold invisible items for the tooltip.
 */
public class RolePanelGui implements ReadOnlyGui {
	public static final int PREV = 38, NEXT = 42;
	/** The select button spans three slots. */
	public static final int SELECT_FROM = 39, SELECT_TO = 41;

	private final Inventory inventory;
	private final int page;

	public RolePanelGui(int page) {
		this.page = Math.floorMod(page, RoleSelectionGui.SELECTABLE.length);
		ServerRoles role = role();
		// -8 onto the window edge; -1 takes back the 1 px gap Minecraft puts after the left half.
		String id = "role_" + role.name().toLowerCase();
		this.inventory = Bukkit.createInventory(this, 54,
				ColorUtils.minimessage("<white><shift:-8><glyph:" + id + "_l><shift:-1><glyph:" + id + "_r>"));

		var plugin = XmasLegacy.getInstance();
		inventory.setItem(PREV, button(plugin, ColorUtils.chat("&f◀ 이전 직업")));
		inventory.setItem(NEXT, button(plugin, ColorUtils.chat("&f다음 직업 ▶")));
		ItemStack select = button(plugin, ColorUtils.minimessage("<b><color:" + accent(role) + ">" + role.getKor() + "</b> <white>직업 선택하기"));
		for (int i = SELECT_FROM; i <= SELECT_TO; i++) inventory.setItem(i, select);
	}

	/** Each job's accent color in its panel art (design/role_gui/role_panel.py). */
	private static @NotNull String accent(@NotNull ServerRoles role) {
		return switch (role) {
			case FARMER -> "#8FD05A";
			case MINER -> "#C8D0DA";
			case FISHERMAN -> "#6FC8F0";
			case HUNTER -> "#EC7870";
			case BLACKSMITH -> "#EFA646";
			default -> "#FFFFFF";
		};
	}

	public @NotNull ServerRoles role() {
		return RoleSelectionGui.SELECTABLE[page];
	}

	public int page() {
		return page;
	}

	private static @NotNull ItemStack button(@NotNull XmasLegacy plugin, @NotNull Component name) {
		return ItemBuilder.of(plugin, Material.PAPER)
				.name(name.decoration(TextDecoration.ITALIC, false))
				.setItemModel(NamespacedKey.minecraft("air")) // vanilla air renders nothing, the tooltip stays
				.hideAllFlags()
				.build();
	}

	@Override
	public @NotNull Inventory getInventory() {
		return inventory;
	}
}
