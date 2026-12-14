package org.lazberry.xmaslegacy.alias;

import lombok.extern.slf4j.Slf4j;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.JedisService;
import org.lazberry.xmaslegacy.RuleManager;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.user.User;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.Perms;
import redis.clients.jedis.JedisPubSub;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Player-chosen display names, applied after an admin approves them.
 * The review only writes the DB and publishes on {@value #CHANNEL}; the server holding the player's User applies the
 * alias, so its later save does not overwrite it. Players who are offline get the result on their next join.
 */
@Slf4j
@Components.Exclude(type = ServerType.LOBBY)
public class AliasManager extends JedisPubSub implements Initiator {
	private static final String CHANNEL = "alias-channel";
	public static final String FEATURE = "alias";
	private static final int LIST_SIZE = 20;

	private final SqlAliasRepository repo;
	private final UserManager um;
	private final RuleManager rules;
	/** Whether each online player has a request waiting. Absent until loaded on join, and then chat is not blocked. */
	private final Map<UUID, Boolean> pending = new ConcurrentHashMap<>();

	@Inject
	public AliasManager(SqlAliasRepository repo, UserManager um, RuleManager rules) {
		this.repo = repo;
		this.um = um;
		this.rules = rules;
	}

	@Override
	public void init() {
		JedisService.subscribe(this, CHANNEL);
	}

	@Override
	public void close() {
		JedisService.unsubscribe(this);
	}

	/** Players without an approved alias may chat only while a request is waiting. */
	public boolean canChat(@NotNull Player p, @Nullable User user) {
		if (user == null || user.isAliasSet()) return true; // admins and ops too
		return pending.getOrDefault(p.getUniqueId(), true);
	}

	// ---- player side -------------------------------------------------------------------------------------------

	public void submit(@NotNull Player p, @NotNull String alias) {
		submit(p, alias, problem -> InfoUtils.error(p, problem), () -> {});
	}

	/**
	 * @param onRefused gets why the alias was refused (rules, bad words, taken, or a DB failure), on the main thread
	 * @param onAccepted runs on the main thread once the request is stored; the player is also told in chat
	 */
	public void submit(@NotNull Player p, @NotNull String alias, @NotNull Consumer<String> onRefused, @NotNull Runnable onAccepted) {
		String problem = AliasRules.problem(alias);
		if (problem == null && rules.checkBadWords(alias)) problem = "사용할 수 없는 단어가 포함되어 있습니다.";
		if (problem != null) {
			onRefused.accept(problem);
			return;
		}
		UUID uuid = p.getUniqueId();
		String name = p.getName();
		async(() -> {
			try {
				if (repo.isTaken(alias, uuid)) {
					sync(() -> onRefused.accept("&6" + alias + "&c은(는) 이미 다른 사람이 사용 중이거나 신청한 별칭입니다."));
					return;
				}
				long id = repo.submit(uuid, name, alias);
				pending.put(uuid, true);
				JedisService.publish(CHANNEL, "NEW:" + id + ":" + name + ":" + alias);
				sync(() -> {
					onAccepted.run();
					InfoUtils.info(p, "별칭 &6{}&f 신청이 접수되었습니다. 관리자 승인 후 적용됩니다.", alias);
				});
			} catch (Exception e) {
				log.error("Alias submit failed", e);
				sync(() -> onRefused.accept("별칭 신청에 실패했습니다. 잠시 후 다시 시도해주세요."));
			}
		}, null, null);
	}

	/** Loads the pending state and tells the player about reviews made while they were away. Call on join. */
	public void load(@NotNull Player p) {
		UUID uuid = p.getUniqueId();
		async(() -> {
			pending.put(uuid, repo.hasPending(uuid));
			deliver(p);
		}, null, null);
	}

	public void forget(@NotNull UUID uuid) {
		pending.remove(uuid);
	}

	/** Blocking: applies approved aliases to the user and sends every unread review result. */
	private void deliver(@NotNull Player p) throws Exception {
		List<AliasRequest> results = repo.unnotified(p.getUniqueId());
		if (results.isEmpty()) return;
		CompletableFuture<List<AliasRequest>> applied = new CompletableFuture<>();
		sync(() -> {
			User user = um.getUser(p.getUniqueId());
			if (user == null || !p.isOnline()) { // not loaded yet: keep them for the next join
				applied.complete(List.of());
				return;
			}
			for (AliasRequest r : results) tell(p, user, r);
			if (!user.isAliasSet()) InfoUtils.warn(p, "&6/별칭설정 <별칭>&f 으로 다시 신청해주세요. &7(한글·영어·숫자 2~8자)");
			applied.complete(results);
		});
		for (AliasRequest r : applied.get()) repo.markNotified(r.id());
		pending.put(p.getUniqueId(), repo.hasPending(p.getUniqueId()));
	}

	private void tell(@NotNull Player p, @NotNull User user, @NotNull AliasRequest r) {
		if (r.status() == AliasStatus.APPROVED && r.approved() != null) {
			user.setAlias(r.approved());
			if (r.approved().equals(r.requested())) InfoUtils.info(p, "별칭 &6{}&f(이)가 승인되었습니다!", r.approved());
			else InfoUtils.info(p, "별칭이 &6{}&f(으)로 수정되어 승인되었습니다!", r.approved());
			p.playSound(p, Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.4f);
		} else if (r.status() == AliasStatus.REJECTED) {
			if (r.reason() == null || r.reason().isBlank()) InfoUtils.error(p, "별칭 &6{}&f이(가) 거절되었습니다.", r.requested());
			else InfoUtils.error(p, "&6{}&f 이유로 거절되었습니다. 다시 설정해주세요.", r.reason());
		}
	}

	// ---- admin side --------------------------------------------------------------------------------------------

	/** @param changed the alias to apply instead of the requested one, or null to approve as asked */
	public void accept(@NotNull Player admin, long id, @Nullable String changed) {
		if (changed != null) {
			String problem = AliasRules.problem(changed);
			if (problem != null) {
				InfoUtils.error(admin, problem);
				return;
			}
		}
		async(() -> {
			AliasRequest r = pendingRequest(admin, id);
			if (r == null) return;
			String alias = changed == null ? r.requested() : changed;
			if (repo.isTaken(alias, r.uniqueId())) {
				sync(() -> InfoUtils.error(admin, "&6{}&f은(는) 이미 다른 사람이 사용 중이거나 신청한 별칭입니다.", alias));
				return;
			}
			if (!repo.review(id, AliasStatus.APPROVED, alias, null)) {
				sync(() -> InfoUtils.error(admin, "&e#{}&f은(는) 이미 처리된 신청입니다.", id));
				return;
			}
			JedisService.publish(CHANNEL, "REVIEWED:" + r.uniqueId());
			sync(() -> InfoUtils.info(admin, "&e#{} &f{}님의 별칭을 &6{}&f(으)로 승인했습니다.", id, r.name(), alias));
		}, admin, "승인 처리에 실패했습니다.");
	}

	public void deny(@NotNull Player admin, long id, @NotNull String reason) {
		async(() -> {
			AliasRequest r = pendingRequest(admin, id);
			if (r == null) return;
			if (!repo.review(id, AliasStatus.REJECTED, null, reason.isBlank() ? null : reason)) {
				sync(() -> InfoUtils.error(admin, "&e#{}&f은(는) 이미 처리된 신청입니다.", id));
				return;
			}
			JedisService.publish(CHANNEL, "REVIEWED:" + r.uniqueId());
			sync(() -> InfoUtils.info(admin, "&e#{} &f{}님의 별칭 &6{}&f을(를) 거절했습니다.", id, r.name(), r.requested()));
		}, admin, "거절 처리에 실패했습니다.");
	}

	public void sendRequests(@NotNull Player admin) {
		async(() -> {
			List<AliasRequest> list = repo.recent(LIST_SIZE);
			sync(() -> {
				if (list.isEmpty()) {
					admin.sendMessage(ColorUtils.chat("&7별칭 신청 내역이 없습니다."));
					return;
				}
				admin.sendMessage(ColorUtils.chat("&e&l[ 별칭 신청 목록 ] &7(최근 " + LIST_SIZE + "개, 보류 우선)"));
				list.forEach(r -> admin.sendMessage(line(r)));
			});
		}, admin, "신청 목록을 불러오지 못했습니다.");
	}

	/** [상태] #id 닉네임 | "신청한 별칭" (→ 바뀐 별칭 / 거절 사유) */
	private static Component line(@NotNull AliasRequest r) {
		Component name = ColorUtils.chat("&7" + r.name() + " |")
				.hoverEvent(HoverEvent.showText(ColorUtils.chat("&6uuid: &f" + r.uniqueId())));
		Component line = Component.empty()
				.append(ColorUtils.chat(r.status().getTag())).appendSpace()
				.append(ColorUtils.chat("&e#" + r.id())).appendSpace()
				.append(name).appendSpace()
				.append(ColorUtils.chat("&f\"" + r.requested() + "\""));
		switch (r.status()) {
			case PENDING -> line = line.appendSpace().append(ColorUtils.chat("&7(클릭해서 승인)")
					.hoverEvent(HoverEvent.showText(ColorUtils.chat("&f/prefix accept " + r.id())))
					.clickEvent(ClickEvent.suggestCommand("/prefix accept " + r.id())));
			case APPROVED -> {
				if (r.approved() != null && !r.approved().equals(r.requested()))
					line = line.appendSpace().append(ColorUtils.chat("&7→ &a" + r.approved()));
			}
			case REJECTED -> line = line.appendSpace().append(ColorUtils.chat("&7(거절 사유)")
					.hoverEvent(HoverEvent.showText(ColorUtils.chat(r.reason() == null || r.reason().isBlank()
							? "&7사유 없음" : "&f" + r.reason()))));
		}
		return line;
	}

	/** Blocking. Tells the admin and returns null when the id is unknown or already reviewed. */
	private @Nullable AliasRequest pendingRequest(@NotNull Player admin, long id) throws Exception {
		AliasRequest r = repo.find(id);
		if (r == null) sync(() -> InfoUtils.error(admin, "&e#{}&f은(는) 없는 신청입니다.", id));
		else if (r.status() != AliasStatus.PENDING) sync(() -> InfoUtils.error(admin, "&e#{}&f은(는) 이미 처리된 신청입니다.", id));
		else return r;
		return null;
	}

	// ---- redis -------------------------------------------------------------------------------------------------

	@Override
	public void onMessage(String channel, String message) {
		if (!CHANNEL.equals(channel)) return;
		String[] parts = message.split(":", 4);
		switch (parts[0]) {
			case "NEW" -> {
				if (parts.length < 4) return;
				Component alert = ColorUtils.chat("&b#" + parts[1] + " &f" + parts[2] + "님의 별칭 신청: &6" + parts[3])
						.hoverEvent(HoverEvent.showText(ColorUtils.chat("&f/prefix accept " + parts[1])))
						.clickEvent(ClickEvent.suggestCommand("/prefix accept " + parts[1]));
				sync(() -> Bukkit.getOnlinePlayers().stream().filter(p -> Perms.admin(p, FEATURE)).forEach(p -> {
					p.sendMessage(alert);
					p.playSound(p, Sound.ITEM_BOOK_PAGE_TURN, 1f, 1f);
				}));
			}
			case "REVIEWED" -> {
				UUID uuid;
				try {
					uuid = UUID.fromString(parts[1]);
				} catch (IllegalArgumentException | ArrayIndexOutOfBoundsException e) {
					return;
				}
				Player p = Bukkit.getPlayer(uuid);
				if (p != null) async(() -> deliver(p), null, null);
			}
			default -> {}
		}
	}

	// ---- threads -----------------------------------------------------------------------------------------------

	private interface Task {
		void run() throws Exception;
	}

	/** Runs DB work off the main thread; on failure logs it and, if given, tells the player. */
	private void async(@NotNull Task task, @Nullable Player notify, @Nullable String failMessage) {
		CompletableFuture.runAsync(() -> {
			try {
				task.run();
			} catch (Exception e) {
				log.error("Alias task failed", e);
				if (notify != null && failMessage != null) sync(() -> InfoUtils.error(notify, failMessage));
			}
		});
	}

	private static void sync(@NotNull Runnable r) {
		Bukkit.getScheduler().runTask(XmasLegacy.getInstance(), r);
	}
}
