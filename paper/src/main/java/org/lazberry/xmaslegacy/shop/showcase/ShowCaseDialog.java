package org.lazberry.xmaslegacy.shop.showcase;

import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.shop.goods.Goods;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.Dialogs;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.Perms;

import java.util.ArrayList;
import java.util.List;

/**
 * The window a showcase opens: the item, its price and stock, and buy / cancel.
 * Admins also get an edit button there, which opens the editor (name, price, stock).
 */
public final class ShowCaseDialog {
	private ShowCaseDialog() {}

	private static final String AMOUNT = "amount";
	private static final String NAME = "name";
	private static final String PRICE = "price";
	private static final String STOCK = "stock";
	private static final int MAX_PER_ORDER = 64;
	/** The stock slider's last position, which means unlimited. */
	static final int STOCK_SLIDER_MAX = 1000;

	public static void open(@NotNull Player p, @NotNull ShowCaseManager manager, @NotNull UserManager um, @NotNull String id) {
		open(p, manager, um, id, 1, null);
	}

	/** @param error shown in red after a refused purchase; null otherwise */
	private static void open(@NotNull Player p, @NotNull ShowCaseManager manager, @NotNull UserManager um,
							 @NotNull String id, int amount, @Nullable String error) {
		Goods g = manager.findGoods(id);
		if (g == null) {
			p.closeDialog();
			InfoUtils.error(p, "존재하지 않는 상품입니다.");
			return;
		}
		var user = um.getUser(p.getUniqueId());
		long dollars = user == null ? 0 : user.getDollars();

		var body = new ArrayList<DialogBody>();
		body.add(itemBody(g));
		var cancel = ActionButton.builder(ColorUtils.chat("&f취소")).build(); // the dialog closes on any click
		var base = Dialogs.base(ColorUtils.chat("&e&lSHOP &7상품 정보"));

		if (!g.isOnSale()) {
			body.add(DialogBody.plainMessage(ColorUtils.chat("&c&l판매가 중지된 상품입니다."), 260));
			var edit = editButton(p, manager, um, id);
			Dialogs.show(p, base.body(body).build(), edit == null ? DialogType.notice(cancel)
					: DialogType.multiAction(List.of(edit), cancel, 1));
			p.playSound(p, Sound.ITEM_BOOK_PAGE_TURN, 1.0f, 1.0f);
			return;
		}

		int affordable = g.getPrice() <= 0 ? MAX_PER_ORDER : (int) Math.min(MAX_PER_ORDER, dollars / g.getPrice());
		if (!g.isUnlimited()) affordable = Math.min(affordable, g.getStock());
		int max = Math.max(2, affordable); // a slider needs a range; buying past the balance or stock is refused
		body.add(DialogBody.plainMessage(ColorUtils.chat(String.format("&7보유 금액: &e%,d원 &7(최대 %d개 구매 가능)", dollars, affordable)), 260));
		if (error != null) body.add(DialogBody.plainMessage(ColorUtils.chat("&c&l" + error), 260));

		var buy = ActionButton.builder(ColorUtils.chat("&f구매하기"))
				.action(Dialogs.onClick(p, view -> {
					Float value = view.getFloat(AMOUNT);
					buy(p, manager, um, id, value == null ? 1 : Math.round(value));
				}))
				.build();

		Dialogs.show(p, base.body(body)
						.inputs(List.of(DialogInput.numberRange(AMOUNT, ColorUtils.chat("수량(개)"), 1, max)
								.step(1f)
								.initial((float) Math.clamp(amount, 1, max))
								.width(260)
								.build()))
						.build(),
				actions(buy, editButton(p, manager, um, id), cancel));
		p.playSound(p, Sound.ITEM_BOOK_PAGE_TURN, 1.0f, 1.0f);
	}

	/** Buy and cancel; admins also get an edit button. */
	private static DialogType actions(ActionButton buy, @Nullable ActionButton edit, ActionButton cancel) {
		return edit == null ? DialogType.confirmation(buy, cancel) : DialogType.multiAction(List.of(buy, edit), cancel, 2);
	}

	/** Opens the editor; null for players who are not showcase admins. */
	private static @Nullable ActionButton editButton(Player p, ShowCaseManager manager, UserManager um, String id) {
		if (!Perms.admin(p, "showcase")) return null;
		return ActionButton.builder(ColorUtils.chat("&f편집"))
				.action(Dialogs.onClick(p, view -> openEditor(p, manager, um, id, null, null, null)))
				.build();
	}

	private static DialogBody itemBody(Goods g) {
		String price = g.isDiscounted() || g.isIncreased()
				? String.format("&7&m%,d원&r %s%,d원", g.getInitialPrice(), g.isDiscounted() ? "&9" : "&c", g.getPrice())
				: String.format("&a%,d원", g.getPrice());
		String text = "&f▪ 상품명: &b" + g.getDisplayName() + "\n&f▪ 가격: " + price + "\n&f▪ 수량: " + stockText(g.getStock());
		// The text is centred in its width, so a fixed wide box leaves a gap after the icon: fit it to the text.
		var info = DialogBody.plainMessage(ColorUtils.chat(text), textWidth(text));
		// An empty stack (e.g. a custom item that failed to load) cannot be sent and would block the whole window.
		return g.getItem().isEmpty() ? info : DialogBody.item(g.getItem().clone()).description(info).build();
	}

	/** Rough pixel width of the longest line: Hangul is about 9px in the default font, other glyphs about 6px. */
	static int textWidth(String text) {
		int widest = 0;
		for (String line : text.replaceAll("&[0-9a-fk-or]", "").split("\n")) {
			int w = 0;
			for (char c : line.toCharArray()) w += Character.UnicodeScript.of(c) == Character.UnicodeScript.HANGUL ? 9 : 6;
			widest = Math.max(widest, w);
		}
		return Math.clamp(widest + 4, 40, 260);
	}

	private static String stockText(int stock) {
		if (stock < 0) return "&a무제한";
		if (stock == 0) return "&c판매 중지";
		return String.format("&e%,d개 남음", stock);
	}

	private static void buy(@NotNull Player p, @NotNull ShowCaseManager manager, @NotNull UserManager um, @NotNull String id, int amount) {
		var loc = p.getLocation();
		Goods g = manager.findGoods(id);
		if (g != null && !g.canSell(amount)) { // sold out or stopped while the window was open
			p.spawnParticle(Particle.ANGRY_VILLAGER, loc, 3, 0.3, 0.3, 0.3, 0.01);
			open(p, manager, um, id, amount, g.isOnSale() ? "남은 수량이 부족합니다." : "판매가 중지된 상품입니다.");
			return;
		}
		if (manager.purchase(p, id, amount)) {
			p.closeDialog();
			InfoUtils.info(p, "{}개 구매하였습니다!", amount);
			InfoUtils.warn(p, "아이템이 지급되지 않았을 시 가방을 확인해보세요.");
			p.spawnParticle(Particle.HAPPY_VILLAGER, loc, 7, 0.3, 0.3, 0.3, 0.01);
			p.playSound(p, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f);
		} else {
			p.spawnParticle(Particle.ANGRY_VILLAGER, loc, 3, 0.3, 0.3, 0.3, 0.01);
			open(p, manager, um, id, amount, "잔액이 부족하거나 상품이 존재하지 않습니다.");
		}
	}

	/**
	 * Admin editor. The typed values are kept when it reopens on an error.
	 * @param notice red error (starts with "!") or green confirmation; null for none
	 */
	private static void openEditor(@NotNull Player p, @NotNull ShowCaseManager manager, @NotNull UserManager um, @NotNull String id,
								   @Nullable String typedName, @Nullable String typedPrice, @Nullable String notice) {
		Goods g = manager.findGoods(id);
		if (g == null) {
			p.closeDialog();
			InfoUtils.error(p, "존재하지 않는 상품입니다.");
			return;
		}
		var body = new ArrayList<DialogBody>();
		body.add(itemBody(g));
		body.add(DialogBody.plainMessage(ColorUtils.chat("&7상품 ID: &f" + g.getName()
				+ "\n&7수량 슬라이더: &f0 &7= 판매 중지, &f끝(" + STOCK_SLIDER_MAX + ") &7= 무제한"), 300));
		if (notice != null) body.add(DialogBody.plainMessage(ColorUtils.chat(
				notice.startsWith("!") ? "&c&l" + notice.substring(1) : "&a&l" + notice), 300));

		var save = ActionButton.builder(ColorUtils.chat("&f저장"))
				.action(Dialogs.onClick(p, view -> {
					String name = trim(view.getText(NAME));
					String rawPrice = trim(view.getText(PRICE)).replace(",", "");
					Float slider = view.getFloat(STOCK);
					if (name.isEmpty()) {
						openEditor(p, manager, um, id, name, rawPrice, "!상품명을 입력해주세요.");
						return;
					}
					int price;
					try {
						price = Integer.parseInt(rawPrice);
					} catch (NumberFormatException e) {
						price = -1;
					}
					if (price < 0) {
						openEditor(p, manager, um, id, name, rawPrice, "!가격은 0 이상의 숫자로 입력해주세요.");
						return;
					}
					int stock = slider == null ? g.getStock() : Math.round(slider);
					if (stock >= STOCK_SLIDER_MAX) stock = Goods.UNLIMITED;
					if (!manager.editGoods(id, name, price, stock)) {
						p.closeDialog();
						InfoUtils.error(p, "존재하지 않는 상품입니다.");
						return;
					}
					openEditor(p, manager, um, id, null, null, "저장했습니다.");
				}))
				.build();
		var preview = ActionButton.builder(ColorUtils.chat("&f구매 화면으로"))
				.action(Dialogs.onClick(p, view -> open(p, manager, um, id, 1, null)))
				.build();
		var close = ActionButton.builder(ColorUtils.chat("&f닫기")).build();

		int stockInitial = g.isUnlimited() ? STOCK_SLIDER_MAX : Math.min(g.getStock(), STOCK_SLIDER_MAX - 1);
		Dialogs.show(p, Dialogs.base(ColorUtils.chat("&e&lSHOP &7상품 편집 &8(관리자)"))
						.body(body)
						.inputs(List.of(
								DialogInput.text(NAME, ColorUtils.chat("상품명"))
										.initial(typedName != null ? typedName : g.getDisplayName())
										.maxLength(64).width(300).build(),
								DialogInput.text(PRICE, ColorUtils.chat("가격(원)"))
										.initial(typedPrice != null ? typedPrice : String.valueOf(g.getInitialPrice()))
										.maxLength(10).width(300).build(),
								DialogInput.numberRange(STOCK, ColorUtils.chat("수량"), 0, STOCK_SLIDER_MAX)
										.step(1f).initial((float) stockInitial).width(300).build()))
						.build(),
				DialogType.multiAction(List.of(save, preview), close, 2));
	}

	private static String trim(@Nullable String raw) {
		return raw == null ? "" : raw.trim();
	}
}
