package org.lazberry.xmaslegacy.prefix;

import org.lazberry.xmaslegacy.utils.ReadOnlyGui;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.FloodgateUtils;
import org.lazberry.xmaslegacy.user.User;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.ItemBuilder;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.annotation.ConsumableClass;

import java.util.HashMap;
import java.util.Map;

/**
 * Java: plain vanilla window with the bottom row painted grey and square arrow buttons at both ends, drawn by Oraxen
 * glyphs in the title (design/cosmetics_gui, same buttons as the cosmetics menu); the button slots hold invisible items
 * for the tooltip. The title can't change while open, so the buttons are drawn only when there is more than one page.
 * Bedrock gets no Java pack: grey panes and visible arrows instead.
 */
@ConsumableClass
public class PrefixInterface implements ReadOnlyGui {
	public static final int PREV = 45, NEXT = 53;
	private final @NotNull Inventory inv;
	private final @NotNull XmasLegacy plugin;
	private final @NotNull UserManager um;
	private final int MAX_SLOTS = 45;
	private final @NotNull Map<Integer, ServerPrefix> slotMap = new HashMap<>();
	private int page = 0;
	private int MAX_PAGE = 0;

	public PrefixInterface(@NotNull Player p, @NotNull UserManager um) {
		this.plugin = XmasLegacy.getInstance();
		this.um = um;
		boolean mobile = FloodgateUtils.isFloodgate(p);
		User user = um.getUser(p.getUniqueId());
		boolean paged = user != null && user.getAvailablePrefix().size() > MAX_SLOTS;
		this.inv = Bukkit.createInventory(this, 54, mobile ? ColorUtils.chat("&c&l칭호관리") : ColorUtils.minimessage(title(paged, "칭호관리")));
		if (mobile) for (int i = 45; i < 54; i++) this.inv.setItem(i, bg());
		if (mobile || paged) {
			this.inv.setItem(PREV, button(previous(), mobile));
			this.inv.setItem(NEXT, button(next(), mobile));
		}

		update(p);
	}

	public void update(@NotNull Player p) {
		for (int i = 0; i < MAX_SLOTS; i++) inv.setItem(i, null);
		this.slotMap.clear();
		User user = um.getUser(p.getUniqueId());
		if (user == null) return;

		var allPrefixes = user.getAvailablePrefix();

		// 정교한 최대 페이지 계산 (칭호가 0개일 때 0페이지가 되는 것도 방지)
		if (allPrefixes.isEmpty()) {
			this.MAX_PAGE = 1;
		} else {
			this.MAX_PAGE = (int) Math.ceil((double) allPrefixes.size() / MAX_SLOTS);
		}

		ServerPrefix equippedPrefix = user.getEquipPrefix();

		int start = page * MAX_SLOTS;
		int end = Math.min(start + MAX_SLOTS, allPrefixes.size());

		for (int i = start; i < end; i++) {
			var prefix = allPrefixes.get(i);
			boolean isEquipped = (equippedPrefix != null && equippedPrefix.equals(prefix));
			int currentSlot = i - start;

			ItemBuilder builder = ItemBuilder.of(plugin, Material.NAME_TAG)
					.setName(prefix.prefix())
					.setGlint(isEquipped);

			if (isEquipped) {
				builder.setLore(ColorUtils.chat("&a▶ 현재 장착 중"), ColorUtils.chat("&7클릭하여 해제"));
			} else {
				builder.setLore(ColorUtils.chat("&7클릭하여 장착"));
			}
			builder.build();

			this.slotMap.put(currentSlot, prefix);
			inv.setItem(currentSlot, builder.build());
		}
	}

	public @Nullable ServerPrefix getPrefix(int slot) {
		return this.slotMap.get(slot);
	}

	@Contract(pure = true)
	public void nextPage(@NotNull Player p) {
		if (this.page + 1 < this.MAX_PAGE) {
			this.page++;
			update(p);
			p.playSound(p, Sound.ENTITY_ARROW_HIT_PLAYER, 1.0f, 1.0f);
			p.updateInventory();
		} else {
			p.playSound(p, Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
		}
	}

	@Contract(pure = true)
	public void prevPage(@NotNull Player p) {
		if (this.page > 0) {
			this.page--;
			update(p);
			p.playSound(p, Sound.ENTITY_ARROW_HIT_PLAYER, 1.0f, 1.0f);
			p.updateInventory();
		} else {
			p.playSound(p, Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
		}
	}

	/**
	 * paged_menu glyph at the window edge, then the 18 px buttons over slots 45 (window x 7) and 53 (x 151),
	 * then back to the title start (window x 8) for the text. A glyph advances its width + 1, and Minecraft measures
	 * the width up to the last opaque column: paged_menu's is x=168, so it counts as 169 px, not 176.
	 */
	static @NotNull String title(boolean paged, @NotNull String name) {
		return title(paged, paged, name);
	}

	/** Like the cosmetics menu: each button only when there is a page that way. */
	static @NotNull String title(boolean prev, boolean next, @NotNull String name) {
		StringBuilder title = new StringBuilder("<white><shift:-8><glyph:paged_menu>");
		int x = 170; // where the cursor is now, in window px
		if (prev) {
			title.append("<shift:").append(7 - x).append("><glyph:cosmetics_prev>");
			x = 7 + 19;
		}
		if (next) {
			title.append("<shift:").append(151 - x).append("><glyph:cosmetics_next>");
			x = 151 + 19;
		}
		return title.append("<shift:").append(8 - x).append("><color:#404040>").append(name).toString();
	}

	@Override
	public @NotNull Inventory getInventory() {
		return this.inv;
	}

	static @NotNull ItemStack previous() {
		return ItemBuilder.of(XmasLegacy.getInstance(), Material.ARROW)
				.setName(ColorUtils.chat("&a&l이전 페이지"))
				.setLore(ColorUtils.chat("&7이전 페이지로 이동합니다."))
				.hideAllFlags()
				.build();
	}

	static @NotNull ItemStack next() {
		return ItemBuilder.of(XmasLegacy.getInstance(), Material.ARROW)
				.setName(ColorUtils.chat("&a&l다음 페이지"))
				.setLore(ColorUtils.chat("&7다음 페이지로 이동합니다."))
				.hideAllFlags()
				.build();
	}

	/**
	 * An empty 54-slot window in the paged look; the arrows go to {@link #PREV} and {@link #NEXT}. The title draws them and
	 * can't change while open, so a new page needs a new window.
	 */
	public static @NotNull Inventory window(@NotNull InventoryHolder holder, @NotNull Player viewer, boolean prev, boolean next, @NotNull String name) {
		boolean mobile = FloodgateUtils.isFloodgate(viewer);
		Inventory inv = Bukkit.createInventory(holder, 54, mobile ? ColorUtils.chat("&8" + name) : ColorUtils.minimessage(title(prev, next, name)));
		if (mobile) for (int i = PREV; i < 54; i++) inv.setItem(i, bg());
		if (prev) inv.setItem(PREV, button(previous(), mobile));
		if (next) inv.setItem(NEXT, button(next(), mobile));
		return inv;
	}

	/** On Java the glyph in the title draws the button; vanilla air renders nothing and keeps the tooltip. */
	public static @NotNull ItemStack button(@NotNull ItemStack arrow, boolean mobile) {
		if (!mobile) arrow.editMeta(meta -> meta.setItemModel(NamespacedKey.minecraft("air")));
		return arrow;
	}

	public static @NotNull ItemStack bg() {
		return ItemBuilder.of(XmasLegacy.getInstance(), Material.GRAY_STAINED_GLASS_PANE)
				.setName(ColorUtils.chat(""))
				.setLore(ColorUtils.chat(""))
				.hideAllFlags()
				.build().clone();
	}
}
