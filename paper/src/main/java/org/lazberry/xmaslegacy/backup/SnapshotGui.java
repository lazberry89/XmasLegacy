package org.lazberry.xmaslegacy.backup;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.backup.Snapshot.Part;
import org.lazberry.xmaslegacy.prefix.PrefixInterface;
import org.lazberry.xmaslegacy.user.User;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ItemBuilder;
import org.lazberry.xmaslegacy.utils.ReadOnlyGui;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/** The snapshots of one player, newest first; a click opens what one holds, with the buttons that restore it. */
public class SnapshotGui implements ReadOnlyGui {
	static final int PAGE = PrefixInterface.PREV;
	private static final int BACK = PrefixInterface.PREV, INVENTORY = 46, ENDER = 47, BAG = 48, USER = 49, ITEMS_BUTTON = 51, USER_BUTTON = 52, ALL_BUTTON = PrefixInterface.NEXT;

	private final Inventory inventory;
	private final SnapshotManager manager;
	private final SqlSnapshotRepository repo;
	private final List<Snapshot> page;
	private final long until;
	private final int offset;
	/** The snapshot this window shows, with its contents; all null in the list. */
	private final Snapshot open;
	private final SnapshotData.Items items;
	private final User user;
	/** The restore button clicked once: the second click does it. */
	private int armed = -1;

	private SnapshotGui(SnapshotManager manager, SqlSnapshotRepository repo, Player viewer, List<Snapshot> page, long until, int offset,
	                    Snapshot open, SnapshotData.Items items, User user) {
		this.manager = manager;
		this.repo = repo;
		this.page = page;
		this.until = until;
		this.offset = offset;
		this.open = open;
		this.items = items;
		this.user = user;
		this.inventory = PrefixInterface.window(this, viewer, open != null || offset > 0, open == null && page.size() > PAGE, "유저 복구 - " + page.getFirst().name());
		if (open == null) drawList();
		else show(items.inventory());
	}

	/** Off the main thread. */
	static void open(SnapshotManager manager, SqlSnapshotRepository repo, Player viewer, Snapshot of, long until, int offset) throws Exception {
		List<Snapshot> page = repo.list(of.uuid(), until, PAGE + 1, offset); // one more tells if there is a next page
		manager.sync(() -> {
			if (page.isEmpty()) {
				viewer.sendMessage(ColorUtils.chat("&c그 시각이나 그 전에 저장된 기록이 없습니다."));
				return;
			}
			viewer.openInventory(new SnapshotGui(manager, repo, viewer, page, until, offset, null, null, null).inventory);
		});
	}

	private void drawList() {
		for (int i = 0; i < Math.min(PAGE, page.size()); i++) {
			Snapshot s = page.get(i);
			inventory.setItem(i, button(s.pending() == null ? Material.PAPER : Material.CLOCK, "&e" + s.when(),
					"&7" + s.cause() + " · " + s.server(), "&f" + s.summary(),
					s.pending() == null ? "&8클릭하면 내용을 봅니다." : "&b다음 접속 때 복구될 예정"));
		}
	}

	void click(Player viewer, int slot) {
		if (open == null) {
			if (slot < PAGE && slot < page.size()) load(viewer, page.get(slot));
			else if (slot == BACK && offset > 0) turn(viewer, offset - PAGE);
			else if (slot == ALL_BUTTON && page.size() > PAGE) turn(viewer, offset + PAGE);
			return;
		}
		switch (slot) {
			case BACK -> show(viewer, null, null, null);
			case INVENTORY -> show(items.inventory());
			case ENDER -> show(items.ender());
			case BAG -> show(items.bag());
			case ITEMS_BUTTON -> restore(viewer, slot, Part.ITEMS);
			case USER_BUTTON -> restore(viewer, slot, Part.USER);
			case ALL_BUTTON -> restore(viewer, slot, Part.ALL);
			default -> { return; }
		}
		viewer.playSound(viewer, Sound.UI_BUTTON_CLICK, 0.5f, 1f);
	}

	private void turn(Player viewer, int to) {
		manager.async(() -> open(manager, repo, viewer, page.getFirst(), until, to));
	}

	private void load(Player viewer, Snapshot s) {
		manager.async(() -> {
			SnapshotData data = repo.load(s.id());
			if (data == null) return;
			var loaded = data.items();
			User saved = User.fromJson(data.user());
			manager.sync(() -> {
				if (viewer.getOpenInventory().getTopInventory() == inventory) show(viewer, s, loaded, saved);
			});
		});
	}

	/** Another window: the title draws the arrows and can't change while open. */
	private void show(Player viewer, Snapshot s, SnapshotData.Items its, User saved) {
		var next = new SnapshotGui(manager, repo, viewer, page, until, offset, s, its, saved);
		manager.sync(() -> viewer.openInventory(next.inventory)); // not inside a click event that is still running
	}

	private void show(ItemStack[] contents) {
		armed = -1;
		for (int i = 0; i < PAGE; i++) inventory.setItem(i, i < contents.length ? contents[i] : null);
		Objects.requireNonNull(inventory.getItem(BACK)).editMeta(meta -> {
			meta.displayName(text("&a&l목록으로"));
			meta.lore(null);
		});
		inventory.setItem(INVENTORY, button(Material.CHEST, "&f인벤토리 보기", "&7마지막 줄은 신발, 바지, 갑옷, 투구, 왼손입니다."));
		inventory.setItem(ENDER, button(Material.ENDER_CHEST, "&f엔더 상자 보기"));
		inventory.setItem(BAG, button(Material.BUNDLE, "&f가방 보기"));
		inventory.setItem(USER, button(Material.PLAYER_HEAD, "&e" + open.name() + " &7(" + open.when() + ")",
				"&7돈: &f" + String.format("%,d$", user.getDollars()),
				"&7레벨: &f" + user.getLevel() + " &7(경험치 " + user.getExp() + ")",
				"&7직업: &f" + user.getRole().getKor() + " &7(숙련 경험치 " + user.getRoleExp() + ")",
				"&7등급: &f" + user.getTier().name(),
				"&7칭호: &f" + user.getAvailablePrefix().size() + "개",
				"&7별칭: &f" + (user.isAliasSet() ? user.getAlias() : "없음")));
		drawRestore(ITEMS_BUTTON, Material.IRON_CHESTPLATE, Part.ITEMS, "&7인벤토리, 엔더 상자, 가방, 경험치 바, 체력, 배고픔");
		drawRestore(USER_BUTTON, Material.NAME_TAG, Part.USER, "&7돈, 레벨, 직업, 칭호, 별칭, 퀘스트");
		drawRestore(ALL_BUTTON, Material.TOTEM_OF_UNDYING, Part.ALL, "&7아이템과 유저 정보 모두");
	}

	private void drawRestore(int slot, Material icon, Part part, String what) {
		boolean waiting = open.pending() != null && open.pending().startsWith(part + ":");
		inventory.setItem(slot, button(armed == slot ? Material.LIME_CONCRETE : icon, (waiting ? "&b복구 예약 취소: " : "&a복구: ") + part.label, what,
				armed == slot ? "&e한 번 더 클릭하면 실행합니다." : "&8두 번 클릭해야 실행됩니다."));
	}

	private void restore(Player viewer, int slot, Part part) {
		if (armed != slot) {
			armed = -1;
			show(items.inventory()); // puts the other buttons back
			armed = slot;
			drawRestore(slot, Material.LIME_CONCRETE, part, "&c" + open.name() + "님의 지금 상태를 덮어씁니다. &7(지금 상태도 기록에 남습니다)");
			return;
		}
		Snapshot s = open;
		boolean cancel = s.pending() != null && s.pending().startsWith(part + ":");
		viewer.closeInventory();
		manager.async(() -> {
			try {
				if (cancel) repo.setPending(s, null);
				else manager.request(s, part, viewer.getName());
				manager.sync(() -> viewer.sendMessage(ColorUtils.chat(cancel ? "&a복구 예약을 취소했습니다."
						: "&a" + s.name() + "님의 복구를 요청했습니다. &7접속 중이면 바로, 아니면 다음 접속 때 적용됩니다.")));
			} catch (Exception e) {
				manager.sync(() -> viewer.sendMessage(ColorUtils.chat("&c복구 요청 중 오류가 났습니다. 서버 로그를 확인해주세요.")));
				throw e;
			}
		});
	}

	private static ItemStack button(Material icon, String name, String... lore) {
		return ItemBuilder.of(XmasLegacy.getInstance(), icon).name(text(name)).lore(Arrays.stream(lore).map(SnapshotGui::text).toList()).hideAllFlags().build();
	}

	private static Component text(String s) {
		return ColorUtils.chat(s).decoration(TextDecoration.ITALIC, false);
	}

	@Override
	public @NotNull Inventory getInventory() {
		return inventory;
	}
}
