package org.lazberry.xmaslegacy.inquiry;

import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.TextDialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.Dialogs;

import java.util.ArrayList;
import java.util.List;

/** The inquiry form: a text box and send / cancel. A refused send reopens it with the reason in red and the text kept. */
public final class InquiryDialog {
	private static final String KEY = "message";
	private static final int MAX_LENGTH = 300;

	private InquiryDialog() {}

	public static void open(@NotNull Player p, @NotNull ServerInquiryManager inquiries) {
		open(p, inquiries, "", null);
	}

	private static void open(@NotNull Player p, @NotNull ServerInquiryManager inquiries, @NotNull String typed, @Nullable String error) {
		var body = new ArrayList<DialogBody>();
		body.add(DialogBody.plainMessage(ColorUtils.chat(
				"&f관리자에게 보낼 문의 내용을 적어주세요.\n&7답변은 접속 중이면 바로, 아니면 다음 접속 때 알려드립니다."), 300));
		if (error != null) body.add(DialogBody.plainMessage(ColorUtils.chat("&c&l" + error), 300));

		var send = ActionButton.builder(ColorUtils.chat("&f보내기"))
				.action(Dialogs.onClick(p, view -> {
					String raw = view.getText(KEY);
					// One line: the message is shown in chat and stored as one entry.
					String message = raw == null ? "" : raw.replaceAll("\\s+", " ").trim();
					if (message.isEmpty()) {
						open(p, inquiries, "", "문의할 내용을 입력해주세요!");
						return;
					}
					long wait = inquiries.cooldownSeconds(p);
					if (wait > 0) {
						open(p, inquiries, message, "아직 문의할 수 없습니다. (" + wait + "초 남음)");
						return;
					}
					inquiries.sendInquiry(p, message);
				}))
				.build();
		var cancel = ActionButton.builder(ColorUtils.chat("&f취소")).build(); // the dialog closes on any click

		Dialogs.show(p, Dialogs.base(ColorUtils.chat("&e&l문의하기"))
						.body(body)
						.inputs(List.of(DialogInput.text(KEY, ColorUtils.chat("문의 내용"))
								.initial(typed)
								.maxLength(MAX_LENGTH)
								.width(300)
								.multiline(TextDialogInput.MultilineOptions.create(6, 100))
								.build()))
						.build(),
				DialogType.confirmation(send, cancel));
	}
}
