package org.lazberry.xmaslegacy.catalog;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.utils.ColorUtils;

public enum CatalogType {
	XMAS("크리스마스 도감", "catalog_xmas", Material.SNOWBALL),
	FARM("농사 도감", "catalog_farm", Material.WHEAT),
	FISH("낚시 도감", "catalog_fish", Material.TROPICAL_FISH),
	MINE("광물 도감", "catalog_mine", Material.DIAMOND),
	HUNT("사냥 도감", "catalog_hunt", Material.BONE);

	private final String displayName;
	/** Oraxen glyph drawn over the window (XmasResourcePack/oraxen/glyphs/xmaslegacy_gui.yml). */
	private final String glyph;
	private final Material icon;

	CatalogType(String displayName, String glyph, Material icon) {
		this.displayName = displayName;
		this.glyph = glyph;
		this.icon = icon;
	}

	public @NotNull String getDisplayName() {
		return displayName;
	}

	public @NotNull Material getIcon() {
		return icon;
	}

	/**
	 * Window title: -8 onto the window edge, the 176px-wide art (advance 176, its last column is empty),
	 * -168 back to the normal title spot (x=8), then the name in the vanilla title color.
	 * Bedrock (Floodgate) viewers have no resource pack: callers should use {@link #getDisplayName()} for them.
	 */
	public @NotNull Component title() {
		if (!Bukkit.getPluginManager().isPluginEnabled("Oraxen"))
			return Component.text(displayName);
		return ColorUtils.minimessage("<white><shift:-8><glyph:" + glyph + "><shift:-168><color:#404040>" + displayName);
	}
}
