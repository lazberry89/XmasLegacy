package org.lazberry.xmaslegacy.blueprint.shop;

import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.blueprint.BluePrint;
import org.lazberry.xmaslegacy.blueprint.BluePrintManager;
import org.lazberry.xmaslegacy.blueprint.BlueprintGrade;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.Dialogs;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.InventoryHelper;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** The blueprint shop as dialogs: a page per grade, a detail window per blueprint with buy and the 3D model link. */
public final class BlueprintDialogs {
	public static final String MODEL_URL = "https://xmaslegacy.xyz/ingame?search=";

	private BlueprintDialogs() {}

	public static void openList(@NotNull Player p, @NotNull BluePrintManager bm, @NotNull UserManager um, @NotNull BlueprintGrade page) {
		List<BluePrint> prints = bm.getBluePrints().stream()
				.filter(Objects::nonNull)
				.filter(b -> b.getGrade() == page)
				.sorted(Comparator.comparingInt(BluePrint::getPrice).thenComparing(BluePrint::getStructureName))
				.toList();

		// First row: the grade tabs. Then the blueprints of the chosen grade.
		List<ActionButton> buttons = new ArrayList<>();
		for (BlueprintGrade grade : BlueprintGrade.values()) {
			Component label = grade == page ? Component.text("▶ ").append(grade.getDisplayName()) : grade.getDisplayName();
			buttons.add(ActionButton.builder(label)
					.width(120)
					.action(Dialogs.onClick(p, view -> {
						openList(p, bm, um, grade);
						p.playSound(p, Sound.BLOCK_LEVER_CLICK, 1.0f, 1.0f);
					}))
					.build());
		}
		for (BluePrint b : prints) {
			String name = b.getStructureName();
			buttons.add(ActionButton.builder(ColorUtils.chat("&f" + name))
					.tooltip(ColorUtils.chat("&7제작자: &f" + b.getBuilder() + "\n&7클릭해서 상세 정보 보기"))
					.width(120)
					.action(Dialogs.onClick(p, view -> openDetail(p, bm, um, name, null)))
					.build());
		}
		var close = ActionButton.builder(ColorUtils.chat("&f닫기")).build(); // the dialog closes on any click

		String intro = prints.isEmpty() ? "&7이 등급의 도면이 아직 없습니다." : "&f도면을 누르면 상세 정보와 구매 버튼이 나옵니다.";
		Dialogs.show(p, Dialogs.base(ColorUtils.chat("&9&l도면 상점"))
						.body(List.of(DialogBody.plainMessage(ColorUtils.chat(intro), 380)))
						.build(),
				DialogType.multiAction(buttons, close, 3));
	}

	/** @param error shown in red after a refused purchase; null otherwise */
	static void openDetail(@NotNull Player p, @NotNull BluePrintManager bm, @NotNull UserManager um,
						   @NotNull String name, @Nullable String error) {
		BluePrint b = bm.getBluePrint(name).orElse(null);
		if (b == null) {
			InfoUtils.error(p, "삭제된 도면입니다.");
			openList(p, bm, um, BlueprintGrade.LOW);
			return;
		}
		var user = um.getUser(p.getUniqueId());
		long dollars = user == null ? 0 : user.getDollars();
		int[] size = b.getDimensions();

		List<Component> info = new ArrayList<>();
		info.add(ColorUtils.chat("&f▪ 건축물 : &6" + b.getStructureName()));
		info.add(Component.text("▪ 등급 : ").append(b.getGrade().getDisplayName()));
		info.add(ColorUtils.chat("&f▪ 제작자 : &f" + b.getBuilder()));
		info.add(ColorUtils.chat(String.format("&f▪ 가격 : &6%,d원", b.getPrice())));
		info.add(ColorUtils.chat(String.format("&f▪ 크기 : &b%d x %d x %d &7(가로 x 높이 x 세로)", size[0], size[1], size[2])));
		info.add(ColorUtils.chat(String.format("&f▪ 블록 수 : &b%,d개", b.getMaxProcess())));
		info.addAll(b.getChunkMapLore());

		var body = new ArrayList<DialogBody>();
		body.add(DialogBody.item(b.getItem()).build());
		body.add(DialogBody.plainMessage(Component.join(JoinConfiguration.newlines(), info), 300));
		body.add(DialogBody.plainMessage(ColorUtils.chat(String.format("&7보유 금액: &e%,d원", dollars)), 300));
		if (error != null) body.add(DialogBody.plainMessage(ColorUtils.chat("&c&l" + error), 300));

		var buy = ActionButton.builder(ColorUtils.chat("&f구매하기"))
				.action(Dialogs.onClick(p, view -> buy(p, bm, um, name)))
				.build();
		var model = ActionButton.builder(ColorUtils.chat("&f모델 보기"))
				.tooltip(ColorUtils.chat("&7웹사이트에서 3D 모델을 봅니다."))
				.action(DialogAction.staticAction(ClickEvent.openUrl(MODEL_URL + URLEncoder.encode(name, StandardCharsets.UTF_8).replace("+", "%20"))))
				.build();
		var back = ActionButton.builder(ColorUtils.chat("&f뒤로 가기"))
				.action(Dialogs.onClick(p, view -> openList(p, bm, um, b.getGrade())))
				.build();

		Dialogs.show(p, Dialogs.base(ColorUtils.chat("&9&l건축물 도면")).body(body).build(),
				DialogType.multiAction(List.of(buy, model), back, 2));
	}

	private static void buy(@NotNull Player p, @NotNull BluePrintManager bm, @NotNull UserManager um, @NotNull String name) {
		BluePrint b = bm.getBluePrint(name).orElse(null);
		if (b == null) {
			openDetail(p, bm, um, name, null); // tells it was deleted and goes back
			return;
		}
		if (!um.withdraw(p.getUniqueId(), b.getPrice())) {
			p.playSound(p, Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
			openDetail(p, bm, um, name, "잔액이 부족하여 구매에 실패하였습니다.");
			return;
		}
		InventoryHelper.giveItemOrDrop(p, b.getItem());
		p.closeDialog();
		p.playSound(p, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f);
		InfoUtils.info(p, "도면 &6{}&f을(를) 구매했습니다. &7({}원)", name, String.format("%,d", b.getPrice()));
	}
}
