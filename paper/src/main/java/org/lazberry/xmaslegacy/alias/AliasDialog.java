package org.lazberry.xmaslegacy.alias;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.utils.ColorUtils;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * The alias request window. It closes on submit while the name is checked; a refused name reopens it with the
 * reason in red and the typed text kept.
 */
@SuppressWarnings("UnstableApiUsage")
public final class AliasDialog {
	private static final String KEY = "alias";
	private static final ClickCallback.Options ONCE = ClickCallback.Options.builder().uses(1).lifetime(Duration.ofMinutes(10)).build();

	private AliasDialog() {}

	public static void open(@NotNull Player p, @NotNull AliasManager aliases) {
		open(p, aliases, "", null);
	}

	private static void open(@NotNull Player p, @NotNull AliasManager aliases, @NotNull String typed, @Nullable String error) {
		var body = new ArrayList<DialogBody>();
		body.add(DialogBody.plainMessage(ColorUtils.chat("&f사용할 별칭을 입력해주세요.\n&7한글(완성형)·영어·숫자 2~8자\n&7관리자 승인 후 적용됩니다.")));
		if (error != null) body.add(DialogBody.plainMessage(ColorUtils.chat("&c&l" + error)));

		var submit = ActionButton.builder(ColorUtils.chat("제출"))
				.action(DialogAction.customClick((view, audience) -> {
					String alias = view.getText(KEY);
					// Callbacks may come off the main thread; Bukkit calls below need it.
					Bukkit.getScheduler().runTask(XmasLegacy.getInstance(), () -> {
						if (!p.isOnline()) return;
						String value = alias == null ? "" : alias.trim();
						aliases.submit(p, value,
								problem -> open(p, aliases, value, problem),
								p::closeDialog);
					});
				}, ONCE))
				.build();
		var cancel = ActionButton.builder(ColorUtils.chat("취소")).build(); // the dialog closes on any click

		p.showDialog(Dialog.create(factory -> factory.empty()
				.base(DialogBase.builder(ColorUtils.chat("&6&l별칭 설정"))
						.body(body)
						.inputs(List.of(DialogInput.text(KEY, ColorUtils.chat("별칭"))
								.initial(typed)
								.maxLength(AliasRules.MAX_LENGTH)
								.build()))
						.canCloseWithEscape(true)
						.afterAction(DialogBase.DialogAfterAction.CLOSE)
						.build())
				.type(DialogType.confirmation(submit, cancel))));
	}
}
