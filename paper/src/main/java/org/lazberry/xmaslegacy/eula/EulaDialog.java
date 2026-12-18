package org.lazberry.xmaslegacy.eula;

import io.th0rgal.oraxen.OraxenPlugin;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.DependencyContainer;
import org.lazberry.xmaslegacy.noticeroom.NoticeRoomManager;

import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import io.th0rgal.oraxen.utils.AdventureUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.geysermc.cumulus.form.CustomForm;
import org.geysermc.floodgate.api.FloodgateApi;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.transfer.ServerTransfer;
import org.lazberry.xmaslegacy.transfer.TransferResult;
import org.lazberry.xmaslegacy.user.User;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.Dialogs;
import org.lazberry.xmaslegacy.utils.FloodgateUtils;
import org.lazberry.xmaslegacy.utils.InfoUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Terms and rules window in the style of xmaslegacy.xyz, one article per page: a dialog for Java, a form for Bedrock.
 * Agreeing to the last page lets the player in; refusing on any page sends them to the lobby.
 */
public final class EulaDialog {
	private static final String TITLE = "XmasLegacy 이용 약관";
	private static final String INTRO = "서버를 이용하기 전에 아래 약관을 모두 읽고 동의해 주세요.\n동의하지 않을 경우 로비로 이동합니다.";
	private static final String AGREE = "위 약관을 읽고 동의합니다.";
	private static final String UNCHECKED = "계속하려면 동의 항목을 체크해 주세요.";
	private static final int WIDTH = 380;
	/** Body text color of the website's articles. */
	private static final TextColor TEXT = TextColor.color(0xAEB8C9);
	/** The glyph is drawn 23px above and 15px below its line; the blank lines keep that room free. */
	private static final String LOGO = "\n\n\n<white><glyph:menu_logo></white>\n\n";

	private record Article(String title, String text) {}

	/** 1-3 are the website's articles (keep them in step with it); the rest is about playing on the server. */
	private static final List<Article> ARTICLES = List.of(
			new Article("1. 유료 결제 및 후원", """
					XmasLegacy는 서버 운영을 위한 유료 후원 상품(치장품, 시즌 패스 등)을 판매할 수 있습니다.

					· 만 15세 이상은 직접 결제할 수 있고, 만 15세 미만은 법정대리인의 동의를 받은 경우에만 결제할 수 있습니다.
					· 결제 수단은 카드, 계좌이체, 간편결제 등 운영진이 안내한 방법만 사용합니다.
					· 후원 상품은 계정에 귀속되며 타인에게 양도·판매할 수 없습니다.
					· 서버 운영 정책에 따라 상품 구성과 가격은 사전 공지 후 변경될 수 있습니다.
					· Mojang의 상업적 이용 가이드라인에 따라 게임 플레이에 직접적인 이점을 주는 상품은 판매하지 않습니다.
					· 결제·후원 관련 문의는 공식 디스코드에서 받습니다."""),
			new Article("2. 환불 규정", """
					· 결제일로부터 7일 이내, 해당 상품을 사용하지 않은 경우 전액 환불이 가능합니다.
					· 이미 사용(수령·장착·소비)한 디지털 상품은 「전자상거래 등에서의 소비자보호에 관한 법률」에 따라 청약 철회가 제한될 수 있습니다.
					· 서버의 귀책 사유(서비스 종료, 상품 미지급 등)로 인한 경우 사용 여부와 관계없이 환불합니다.
					· 단순 변심에 의한 환불은 결제 수수료를 제외한 금액으로 처리될 수 있습니다.
					· 미성년자(만 19세 미만)가 법정대리인의 동의 없이 결제한 경우, 법정대리인이 요청하면 사용 여부와 관계없이 환불해 드립니다.
					· 환불 문의는 공식 디스코드에서 운영진에게 접수해 주세요."""),
			new Article("3. 게임 내 범칙 행위 금지", """
					· 핵, 매크로, 버그 악용, 좌표 조작 등 부정 프로그램 사용을 금지합니다.
					· 욕설, 비하, 성적 표현, 도배, 개인정보 유출 등 타인에게 피해를 주는 행위를 금지합니다.
					· 현금 거래(계정·아이템·재화)와 계정 공유는 금지됩니다.
					· 서버 운영진을 사칭하거나 사기 행위를 하는 경우 즉시 제재됩니다.
					· 위반 시 경고 → 이용 제한 → 영구 정지 순으로 제재될 수 있으며, 사안에 따라 즉시 영구 정지될 수 있습니다.
					· 제재로 인해 몰수된 재화와 상품은 환불되지 않습니다.
					· 사전예약 시 부정확한 정보를 입력한 경우 보상 지급이 거절될 수 있습니다."""),
			new Article("4. 서버 플레이 규칙", """
					· X-ray와 자동 클릭, 욕설 필터 우회를 금지합니다.
					· 버그를 발견하면 퍼뜨리지 말고 /문의 로 알려 주세요.
					· 부계정을 이용한 부정 이득, 1대1 대전 승부 조작과 담합 베팅을 금지합니다.
					· 타인의 건축물 훼손, 구역 보호 우회, 고의로 렉을 유발하는 시설을 금지합니다.
					· 다른 서버 홍보와 타인 사칭을 금지합니다. 별칭도 포함됩니다.
					· 야생의 구역 밖에서는 PVP와 약탈을 허용합니다. 단, 한 사람을 반복해서 따라다니며 죽이는 행위는 금지합니다."""),
			new Article("5. 계정과 저장 정보", """
					· 계정 관리 책임은 본인에게 있습니다.
					· UUID, 닉네임, 별칭, 플레이 기록, 문의 내용, 구매 내역을 저장하며, 접속 IP가 서버 로그에 남을 수 있습니다.
					· 저장한 정보는 서버 운영, 문의 처리, 부정 이용 확인에만 사용합니다.
					· 돈, 아이템, 주식, 코인 등은 게임 안에서만 쓸 수 있고 현금 가치가 없습니다.
					· 점검, 밸런스 조정, 오류 수정으로 콘텐츠가 바뀌거나 데이터가 복구될 수 있습니다.
					· 제재에 대한 이의는 /문의 또는 공식 디스코드로 제기할 수 있습니다.
					· 이 서버는 Mojang 및 Microsoft의 공식 서비스가 아닙니다."""));

	private EulaDialog() {}

	public static void open(@NotNull Player p, @NotNull User user) {
		open(p, user, 0, false);
	}

	/** @param unchecked the player pressed continue without ticking the box */
	private static void open(Player p, User user, int page, boolean unchecked) {
		if (FloodgateUtils.isFloodgate(p)) openForm(p, user, page, unchecked);
		else openDialog(p, user, page, unchecked);
	}

	private static void openDialog(Player p, User user, int page, boolean unchecked) {
		var article = ARTICLES.get(page);
		var body = new ArrayList<DialogBody>();
		if (p.getResourcePackStatus() == PlayerResourcePackStatusEvent.Status.SUCCESSFULLY_LOADED
				&& Bukkit.getPluginManager().isPluginEnabled("Oraxen"))
			body.add(DialogBody.plainMessage(AdventureUtils.MINI_MESSAGE.deserialize(LOGO), WIDTH));
		if (page == 0) body.add(DialogBody.plainMessage(Component.text(INTRO, NamedTextColor.GRAY), WIDTH));
		body.add(DialogBody.plainMessage(Component.text()
				.append(Component.text(article.title(), NamedTextColor.WHITE, TextDecoration.BOLD))
				.append(Component.text("  필수", NamedTextColor.YELLOW))
				.append(Component.text("\n\n" + article.text(), TEXT))
				.build(), WIDTH));
		if (unchecked) body.add(DialogBody.plainMessage(Component.text(UNCHECKED, NamedTextColor.RED), WIDTH));

		var next = ActionButton.builder(Component.text("동의하고 계속"))
				.action(Dialogs.onClick(p, view -> next(p, user, page, Boolean.TRUE.equals(view.getBoolean("agree")))))
				.build();
		var refuse = ActionButton.builder(Component.text("동의하지 않음"))
				.action(Dialogs.onClick(p, view -> refuse(p)))
				.build();

		Dialogs.show(p, Dialogs.base(Component.text(title(page), NamedTextColor.WHITE, TextDecoration.BOLD))
				.body(body)
				.inputs(List.of(DialogInput.bool("agree", Component.text(AGREE)).build()))
				.canCloseWithEscape(false)
				.build(), DialogType.confirmation(next, refuse));
	}

	private static void openForm(Player p, User user, int page, boolean unchecked) {
		var article = ARTICLES.get(page);
		p.closeInventory();
		// A form has a single button, so refusing is a toggle of its own.
		FloodgateApi.getInstance().sendForm(p.getUniqueId(), CustomForm.builder()
				.title(title(page))
				.label((page == 0 ? "§7" + INTRO + "\n\n" : "")
						+ "§f§l" + article.title() + "§r  §e필수\n\n§7" + article.text()
						+ (unchecked ? "\n\n§c" + UNCHECKED : ""))
				.toggle(AGREE)
				.toggle("§c동의하지 않고 로비로 이동")
				.validResultHandler(response -> {
					boolean agreed = response.asToggle(); // in order; labels are skipped
					boolean refused = response.asToggle();
					onMain(p, () -> {
						if (refused) refuse(p);
						else next(p, user, page, agreed);
					});
				})
				// Not a refusal: the client also reports "closed" when another screen was in the way.
				.closedOrInvalidResultHandler(() -> onMain(p, () ->
						InfoUtils.warn(p, "약관 동의가 필요합니다. 화면을 터치하면 동의 창이 다시 열립니다.")))
				.build());
	}

	private static String title(int page) {
		return TITLE + " (" + (page + 1) + "/" + ARTICLES.size() + ")";
	}

	private static void next(Player p, User user, int page, boolean agreed) {
		if (!agreed) open(p, user, page, true);
		else if (page + 1 < ARTICLES.size()) open(p, user, page + 1, false);
		else accept(p, user);
	}

	private static void onMain(Player p, Runnable task) {
		Bukkit.getScheduler().runTask(XmasLegacy.getInstance(), () -> {
			if (p.isOnline()) task.run();
		});
	}

	private static void accept(Player p, User user) {
		user.setEula(true);
		InfoUtils.info(p, "약관과 서버 규칙에 동의했습니다. 즐거운 시간 되세요!");
		p.playSound(p, Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);
		sendPack(p);
		var room = DependencyContainer.getBean(NoticeRoomManager.class);
		if (room != null) room.afterEula(p);
	}

	/**
	 * A new player can miss the pack pushed on joining (the server still building it, or the prompt lost behind
	 * this window), so it is pushed again on agreeing. If it is already loaded, Velocity skips the same pack.
	 */
	private static void sendPack(Player p) {
		if (FloodgateUtils.isFloodgate(p) || !Bukkit.getPluginManager().isPluginEnabled("Oraxen")) return;
		var upload = OraxenPlugin.get().getUploadManager();
		if (upload == null || upload.getSender() == null) {
			InfoUtils.warn(p, "리소스팩이 아직 준비되지 않았습니다. 잠시 후 다시 접속해 주세요.");
			return;
		}
		upload.getSender().sendPack(p);
	}

	private static void refuse(Player p) {
		InfoUtils.error(p, "약관과 서버 규칙에 모두 동의해야 이용할 수 있습니다. 로비로 이동합니다.");
		// Straight to the proxy: utils.ServerTransfer would take a party leader's whole party along.
		ServerTransfer.transfer(p.getUniqueId(), ServerType.LOBBY.getName()).thenAccept(result -> {
			if (result == TransferResult.SUCCESS) return;
			onMain(p, () -> p.kick(ColorUtils.chat("&c약관과 서버 규칙에 모두 동의해야 이용할 수 있습니다.")));
		});
	}
}
