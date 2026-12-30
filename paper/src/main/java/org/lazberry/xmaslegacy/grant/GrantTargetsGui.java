package org.lazberry.xmaslegacy.grant;

import com.destroystokyo.paper.profile.ProfileProperty;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.bags.BagMailbox;
import org.lazberry.xmaslegacy.prefix.PrefixInterface;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ItemBuilder;
import org.lazberry.xmaslegacy.utils.ProxyBukkit.OnlinePlayer;
import org.lazberry.xmaslegacy.utils.ReadOnlyGui;

import java.util.*;
import java.util.concurrent.CompletableFuture;

/** Second window: everyone on the network; a click picks or drops a player. */
@Slf4j
public class GrantTargetsGui implements ReadOnlyGui {
	private static final int PAGE = PrefixInterface.PREV, TOGGLE_ALL = 47, CLEAR = 48, INFO = 49, GIVE = 51;

	@Getter
	private final @NotNull Inventory inventory;
	private final BagMailbox mailbox;
	private final ItemStack[] items;
	private final List<OnlinePlayer> players;
	/** Shared by the windows of all pages. */
	private final Set<OnlinePlayer> picked;
	private final int page;
	/** The give button was clicked once; any other click takes that back. */
	private boolean armed = false;

	GrantTargetsGui(Player viewer, BagMailbox mailbox, ItemStack[] items, List<OnlinePlayer> players) {
		this(viewer, mailbox, items, players, new LinkedHashSet<>(), 0);
	}

	private GrantTargetsGui(Player viewer, BagMailbox mailbox, ItemStack[] items, List<OnlinePlayer> players, Set<OnlinePlayer> picked, int page) {
		this.mailbox = mailbox;
		this.items = items;
		this.players = players;
		this.picked = picked;
		this.page = page;
		this.inventory = PrefixInterface.window(this, viewer, page > 0, (page + 1) * PAGE < players.size(), "특수지급 - 받을 사람 고르기");
		draw();
	}

	private void draw() {
		for (int i = 0; i < PAGE && page * PAGE + i < players.size(); i++) inventory.setItem(i, head(players.get(page * PAGE + i)));
		boolean all = picked.size() == players.size();
		inventory.setItem(TOGGLE_ALL, button(all ? Material.LIME_DYE : Material.GRAY_DYE, all ? "&a전체 선택됨" : "&f전체 선택",
				all ? "&7클릭하면 모두 취소합니다." : "&7클릭하면 모두 선택합니다."));
		inventory.setItem(CLEAR, button(Material.BARRIER, "&c전체 취소"));
		inventory.setItem(INFO, button(Material.CHEST, "&e아이템 " + items.length + "종류, " + picked.size() + "명 선택", "&7접속자 " + players.size() + "명"));
		inventory.setItem(GIVE, button(armed ? Material.LIME_CONCRETE : Material.EMERALD, "&a" + picked.size() + "명에게 지급",
				armed ? "&e한 번 더 클릭하면 지급합니다. 되돌릴 수 없습니다." : "&8두 번 클릭해야 지급됩니다."));
	}

	/** Heads show no enchantment glint, so a picked player turns into a green block. */
	private ItemStack head(OnlinePlayer who) {
		boolean on = picked.contains(who);
		ItemStack item = button(on ? Material.LIME_CONCRETE : Material.PLAYER_HEAD, (on ? "&a" : "&f") + who.name(),
				"&7서버: &f" + who.server(), on ? "&a선택됨 &7(클릭하면 취소)" : "&7클릭하면 선택");
		if (!on && who.texture() != null) item.editMeta(SkullMeta.class, meta -> {
			var profile = Bukkit.createProfile(who.uuid());
			profile.setProperty(new ProfileProperty("textures", who.texture()));
			meta.setPlayerProfile(profile);
		});
		return item;
	}

	void click(Player admin, int slot) {
		boolean give = slot == GIVE && !picked.isEmpty(), sure = armed;
		armed = false;
		if (slot < PAGE) {
			int i = page * PAGE + slot;
			if (i < players.size() && !picked.remove(players.get(i))) picked.add(players.get(i));
		} else if (slot == PrefixInterface.PREV && page > 0) turn(admin, -1);
		else if (slot == PrefixInterface.NEXT && (page + 1) * PAGE < players.size()) turn(admin, 1);
		else if (slot == CLEAR || slot == TOGGLE_ALL && picked.size() == players.size()) picked.clear();
		else if (slot == TOGGLE_ALL) picked.addAll(players);
		else if (give && sure) {
			give(admin);
			return;
		} else if (give) armed = true;
		draw();
		admin.playSound(admin, Sound.UI_BUTTON_CLICK, 0.5f, 1f);
	}

	private void turn(Player admin, int by) {
		var next = new GrantTargetsGui(admin, mailbox, items, players, picked, page + by);
		// next tick: Bukkit forbids opening a window inside the click event that is still running
		Bukkit.getScheduler().runTask(XmasLegacy.getInstance(), () -> admin.openInventory(next.inventory));
	}

	/** Through the mailbox for everyone: it waits until the player is on main or wild with their inventory loaded. */
	private void give(Player admin) {
		List<OnlinePlayer> to = List.copyOf(picked);
		picked.clear(); // a third click must not give again
		admin.closeInventory();
		log.warn("[Grant] {} gives {} to {}", admin.getName(), Arrays.toString(items), to.stream().map(OnlinePlayer::name).toList());
		var sent = to.stream().map(t -> mailbox.send(t.uuid(), items)).toList();
		CompletableFuture.allOf(sent.toArray(CompletableFuture[]::new)).thenRun(() -> {
			List<String> failed = new ArrayList<>();
			for (int i = 0; i < to.size(); i++) if (!sent.get(i).join()) failed.add(to.get(i).name());
			admin.sendMessage(ColorUtils.chat("&a" + (to.size() - failed.size()) + "명에게 지급했습니다. &7로비에 있는 유저는 메인이나 야생에 들어올 때 받습니다."));
			if (!failed.isEmpty()) admin.sendMessage(ColorUtils.chat("&c지급 실패: " + String.join(", ", failed) + " &7(서버 로그를 확인해주세요)"));
		});
	}

	static ItemStack button(Material icon, String name, String... lore) {
		return ItemBuilder.of(XmasLegacy.getInstance(), icon).name(text(name)).lore(Arrays.stream(lore).map(GrantTargetsGui::text).toList()).hideAllFlags().build();
	}

	private static Component text(String s) {
		return ColorUtils.chat(s).decoration(TextDecoration.ITALIC, false);
	}
}
