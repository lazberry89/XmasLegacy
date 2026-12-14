package org.lazberry.xmaslegacy.stock.shop;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.stock.Stock;
import org.lazberry.xmaslegacy.stock.StockManager;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.InfoUtils;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * The stock shop as dialogs: a button per stock (details in the tooltip), then a buy window with a quantity slider.
 * Java clients only; Bedrock keeps the chest shop.
 */
public final class StockDialogs {
	/** One stack of certificates; the slider gets too fine to use beyond this. */
	static final int MAX_PER_ORDER = 64;
	private static final String AMOUNT = "amount";
	private static final ClickCallback.Options ONCE = ClickCallback.Options.builder().uses(1).lifetime(Duration.ofMinutes(10)).build();

	/** Who has which window open, to redraw it when prices move. stock == null is the list. */
	private record View(@Nullable String stock, int amount) {}
	private static final Map<UUID, View> VIEWING = new ConcurrentHashMap<>();

	private StockDialogs() {}

	/**
	 * Redraws every open stock window with the new prices. The buy slider goes back to the last amount the server
	 * knows (the one opened with or last submitted): the client does not report it while it is moved.
	 */
	public static void refreshAll(@NotNull StockManager sm) {
		VIEWING.forEach((uuid, view) -> {
			Player p = Bukkit.getPlayer(uuid);
			// An inventory opened over it means the window is gone, and redrawing would cover that inventory.
			if (p == null || p.getOpenInventory().getTopInventory().getType() != InventoryType.CRAFTING) {
				VIEWING.remove(uuid);
				return;
			}
			if (view.stock() == null) openList(p, sm);
			else openBuy(p, sm, view.stock(), view.amount(), null);
		});
	}

	public static void forget(@NotNull UUID uuid) {
		VIEWING.remove(uuid);
	}

	private static void close(@NotNull Player p) {
		VIEWING.remove(p.getUniqueId());
		p.closeDialog();
	}

	public static void openList(@NotNull Player p, @NotNull StockManager sm) {
		List<Stock> stocks = sm.getStocks().stream().sorted(Comparator.comparing(Stock::getName)).toList();
		List<ActionButton> buttons = new ArrayList<>();
		for (Stock stock : stocks) {
			buttons.add(ActionButton.builder(ColorUtils.chat(String.format("&f%s &e%,.0f원 %s", stock.getName(),
							stock.getCurrentPrice(), change(stock))))
					.tooltip(join(stock.getLoreComponents()))
					.width(200)
					.action(onMain(p, view -> openBuy(p, sm, stock.getName(), 1, null)))
					.build());
		}
		var close = ActionButton.builder(ColorUtils.chat("&f닫기")).action(onMain(p, view -> close(p))).build();

		String intro = (sm.isOpen() ? "&a● 개장 중" : "&c● 마감") + " &7(주가가 바뀌면 자동으로 새로고침됩니다)\n"
				+ (stocks.isEmpty() ? "&7상장된 주식이 없습니다."
				: "&f구매할 주식을 고르세요. &7버튼에 마우스를 올리면 상세 정보가 보입니다.\n&7수수료 " + fee(sm) + "%가 붙습니다.");
		VIEWING.put(p.getUniqueId(), new View(null, 1));
		show(p, DialogBase.builder(ColorUtils.chat("&6&l주식 상점"))
				.body(List.of(DialogBody.plainMessage(ColorUtils.chat(intro), 300)))
				.canCloseWithEscape(false) // an ESC close is not reported, and the refresh would bring it back
				.afterAction(DialogBase.DialogAfterAction.CLOSE)
				.build(), stocks.isEmpty() ? DialogType.notice(close) : DialogType.multiAction(buttons, close, 2));
	}

	/** @param error shown in red, after a refused purchase; null otherwise */
	static void openBuy(@NotNull Player p, @NotNull StockManager sm, @NotNull String name, int amount, @Nullable String error) {
		Stock stock = sm.getStock(name).orElse(null);
		if (stock == null) { // delisted while the window was open
			InfoUtils.error(p, "상장폐지된 주식입니다.");
			openList(p, sm);
			return;
		}
		double unit = stock.getCurrentPrice() * (1 + sm.getFeeRate());
		var user = sm.getUm().getUser(p.getUniqueId());
		long dollars = user == null ? 0 : user.getDollars();
		int affordable = (int) Math.min(MAX_PER_ORDER, (long) (dollars / unit));
		int max = Math.max(2, affordable); // a slider needs a range; buying past the balance is refused below

		var body = new ArrayList<DialogBody>();
		if (!sm.isOpen()) body.add(DialogBody.plainMessage(ColorUtils.chat("&c● 주식시장이 마감되었습니다."), 300));
		body.add(DialogBody.plainMessage(stock.getInfoMessage(), 300));
		body.add(DialogBody.plainMessage(ColorUtils.chat(String.format(
				"&f1주 가격(수수료 포함): &e%,.0f원\n&f보유 금액: &e%,d원 &7(최대 %d주 구매 가능)\n&7구매를 누른 시점의 주가로 계산됩니다.",
				unit, dollars, affordable)), 300));
		if (error != null) body.add(DialogBody.plainMessage(ColorUtils.chat("&c&l" + error), 300));

		var buy = ActionButton.builder(ColorUtils.chat("&f구매 확정"))
				.action(onMain(p, view -> {
					Float value = view.getFloat(AMOUNT);
					int want = value == null ? 1 : Math.round(value);
					VIEWING.put(p.getUniqueId(), new View(name, want));
					buy(p, sm, name, want);
				}))
				.build();
		var back = ActionButton.builder(ColorUtils.chat("&f뒤로 가기")).action(onMain(p, view -> openList(p, sm))).build();

		VIEWING.put(p.getUniqueId(), new View(name, amount));
		show(p, DialogBase.builder(ColorUtils.chat("&6&l" + stock.getName() + " 구매"))
				.body(body)
				.inputs(List.of(DialogInput.numberRange(AMOUNT, ColorUtils.chat("수량(주)"), 1, max)
						.step(1f)
						.initial((float) Math.clamp(amount, 1, max))
						.width(300)
						.build()))
				.canCloseWithEscape(false)
				.afterAction(DialogBase.DialogAfterAction.CLOSE)
				.build(), DialogType.confirmation(buy, back));
	}

	private static void buy(@NotNull Player p, @NotNull StockManager sm, @NotNull String name, int amount) {
		Stock stock = sm.getStock(name).orElse(null);
		if (stock == null) {
			openBuy(p, sm, name, amount, null); // shows the delisting and goes back to the list
			return;
		}
		switch (sm.buyStock(p, stock, amount)) {
			case SUCCESS -> {
				close(p);
				p.playSound(p, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f);
				InfoUtils.info(p, "주식 {} {}주 구매에 성공하였습니다.", stock.getName(), amount);
				InfoUtils.warn(p, "유저간 거래가 가능하지만, 분실시 책임은 본인에게 있습니다.");
			}
			case NOT_ENOUGH -> openBuy(p, sm, name, amount, "잔액이 부족합니다!");
			case TIMEOUT -> {
				close(p);
				InfoUtils.error(p, "주식시장이 닫혔습니다. 기다려주세요!");
			}
			default -> openBuy(p, sm, name, amount, "구매에 실패했습니다.");
		}
	}

	private static String change(Stock stock) {
		return switch (stock.defineChange()) {
			case RISE -> String.format("&c▲%.1f%%", stock.getChangeRate());
			case DESCENT -> String.format("&9▼%.1f%%", Math.abs(stock.getChangeRate()));
			case STABLE -> "&7-";
		};
	}

	private static String fee(StockManager sm) {
		return String.format("%.0f", sm.getFeeRate() * 100);
	}

	private static Component join(List<Component> lines) {
		return Component.join(JoinConfiguration.newlines(), lines);
	}

	private static void show(Player p, DialogBase base, DialogType type) {
		p.closeInventory();
		p.showDialog(Dialog.create(factory -> factory.empty().base(base).type(type)));
	}

	/** Callbacks may come off the main thread, and the player may have left meanwhile. */
	private static DialogAction onMain(Player p, Consumer<DialogResponseView> task) {
		return DialogAction.customClick((view, audience) -> Bukkit.getScheduler().runTask(XmasLegacy.getInstance(), () -> {
			if (p.isOnline()) task.accept(view);
		}), ONCE);
	}
}
