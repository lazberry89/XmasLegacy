package org.lazberry.xmaslegacy.region.screen;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.prefix.PrefixInterface;
import org.lazberry.xmaslegacy.region.Region;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ItemBuilder;
import org.lazberry.xmaslegacy.utils.ProxyBukkit;
import org.lazberry.xmaslegacy.utils.ReadOnlyGui;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** The friends of a region to remove, or with {@code adding} the players on this server to add, page by page. */
public class RegionFriendInterface implements ReadOnlyGui {
	private static final int PAGE = 45;
	public static final int BACK_SLOT = 48, ADD_SLOT = 50;

	private final Region region;
	private final boolean adding;
	private final int page;
	private final List<UUID> shown;
	private final Inventory inv;

	public RegionFriendInterface(@NotNull Player viewer, @NotNull Region region, boolean adding, int page) {
		this.region = region;
		this.adding = adding;
		this.page = page;
		List<UUID> all = adding ? candidates(viewer, region) : region.getFriends();
		this.shown = all.stream().skip((long) page * PAGE).limit(PAGE).toList();
		this.inv = PrefixInterface.window(this, viewer, page > 0, (page + 1) * PAGE < all.size(), adding ? "친구 추가" : "구역 친구");

		var plugin = XmasLegacy.getInstance();
		for (int i = 0; i < shown.size(); i++) {
			OfflinePlayer friend = Bukkit.getOfflinePlayer(shown.get(i));
			String name = ProxyBukkit.nameOf(shown.get(i));
			inv.setItem(i, ItemBuilder.of(plugin, Material.PLAYER_HEAD)
					.setHeadOwner(friend)
					.name(ColorUtils.chat("&f" + (name != null ? name : "알 수 없음")))
					.lore(ColorUtils.chat(adding ? "&a클릭하여 친구로 추가" : "&c클릭하여 친구에서 삭제"))
					.build());
		}
		inv.setItem(BACK_SLOT, ItemBuilder.of(plugin, Material.OAK_DOOR).name(ColorUtils.chat("&7&l뒤로 가기")).build());
		if (!adding) inv.setItem(ADD_SLOT, ItemBuilder.of(plugin, Material.LIME_DYE)
				.name(ColorUtils.chat("&a&l친구 추가"))
				.lore(ColorUtils.chat("&7지금 야생에 있는 플레이어 중에서 고릅니다."),
						ColorUtils.chat("&7없는 사람은 &f/구역 " + region.getId() + " 친구추가 (닉네임)"))
				.build());
	}

	private static List<UUID> candidates(Player viewer, Region region) {
		return Bukkit.getOnlinePlayers().stream()
				.filter(p -> viewer.canSee(p) && !p.getUniqueId().equals(region.getOwner()) && !region.isFriend(p.getUniqueId()))
				.sorted(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER))
				.<UUID>map(Player::getUniqueId).toList();
	}

	public @Nullable UUID playerAt(int rawSlot) {
		return rawSlot >= 0 && rawSlot < shown.size() ? shown.get(rawSlot) : null;
	}

	public @NotNull Region getRegion() {
		return region;
	}

	public boolean isAdding() {
		return adding;
	}

	public int getPage() {
		return page;
	}

	@Override
	public @NotNull Inventory getInventory() {
		return inv;
	}
}
