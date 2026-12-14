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
import java.util.Comparator;
import java.util.List;

/**
 * The admin inbox: every inquiry in the body (unanswered first), and an id box plus an answer box to reply in place.
 * After an answer it reopens with the updated list; a refused answer reopens with the reason in red and the input kept.
 */
public final class InquiryAdminDialog {
	private static final String ID = "id";
	private static final String ANSWER = "answer";
	/** shortcut: older answered inquiries are left out to keep the window short, add paging if they are needed here. */
	private static final int MAX_ANSWERED = 20;

	private InquiryAdminDialog() {}

	public static void open(@NotNull Player p, @NotNull InquiryManager im, @NotNull ServerInquiryManager sim) {
		open(p, im, sim, "", "", null);
	}

	/** @param notice red error (starts with "!") or green confirmation; null for none */
	private static void open(@NotNull Player p, @NotNull InquiryManager im, @NotNull ServerInquiryManager sim,
							 @NotNull String id, @NotNull String answer, @Nullable String notice) {
		List<Inquiry> all = new ArrayList<>(im.getInquiries());
		List<Inquiry> pending = all.stream().filter(i -> !i.isResolved()).toList();
		List<Inquiry> answered = all.stream().filter(Inquiry::isResolved)
				.sorted(Comparator.comparingLong(Inquiry::getId).reversed()).limit(MAX_ANSWERED).toList();

		StringBuilder list = new StringBuilder("&c&l보류중 " + pending.size() + "건\n");
		if (pending.isEmpty()) list.append("&7없음\n");
		pending.forEach(i -> list.append(line(i)));
		list.append("\n&a&l답변됨 &7(최근 ").append(answered.size()).append("건)\n");
		if (answered.isEmpty()) list.append("&7없음\n");
		answered.forEach(i -> list.append(line(i)).append("&b  ↳ ").append(i.getAnswer()).append('\n'));

		var body = new ArrayList<DialogBody>();
		body.add(DialogBody.plainMessage(ColorUtils.chat(list.toString().stripTrailing()), 400));
		if (notice != null) body.add(DialogBody.plainMessage(ColorUtils.chat(
				notice.startsWith("!") ? "&c&l" + notice.substring(1) : "&a&l" + notice), 400));

		var send = ActionButton.builder(ColorUtils.chat("&f답변하기"))
				.action(Dialogs.onClick(p, view -> {
					String rawId = text(view.getText(ID)).replace("#", "");
					String reply = text(view.getText(ANSWER));
					long target;
					try {
						target = Long.parseLong(rawId);
					} catch (NumberFormatException e) {
						open(p, im, sim, rawId, reply, "!문의 번호를 숫자로 입력해주세요.");
						return;
					}
					if (im.getInquiry(target) == null) {
						open(p, im, sim, rawId, reply, "!존재하지 않는 문의입니다. (#" + target + ")");
						return;
					}
					if (reply.isEmpty()) {
						open(p, im, sim, rawId, "", "!답변 내용을 입력해주세요.");
						return;
					}
					sim.answerInquiry(p, target, reply);
					open(p, im, sim, "", "", "#" + target + " 문의에 답변했습니다.");
				}))
				.build();
		var close = ActionButton.builder(ColorUtils.chat("&f닫기")).build(); // the dialog closes on any click

		Dialogs.show(p, Dialogs.base(ColorUtils.chat("&b&l문의함 &7(관리자)"))
						.body(body)
						.inputs(List.of(
								DialogInput.text(ID, ColorUtils.chat("답변할 문의 번호")).initial(id).maxLength(12).width(150).build(),
								DialogInput.text(ANSWER, ColorUtils.chat("답변 내용"))
										.initial(answer)
										.maxLength(300)
										.width(400)
										.multiline(TextDialogInput.MultilineOptions.create(4, 80))
										.build()))
						.build(),
				DialogType.confirmation(send, close));
	}

	private static String line(Inquiry i) {
		return "&e#" + i.getId() + " &7" + i.getName() + " &f" + i.getInquiry() + "\n";
	}

	/** One line: answers are shown in chat and stored as one entry. */
	private static String text(@Nullable String raw) {
		return raw == null ? "" : raw.replaceAll("\\s+", " ").trim();
	}
}
