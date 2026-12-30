package org.lazberry.xmaslegacy.quest;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.exp.ExpManager;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.prefix.MissionPrefixTracker;
import org.lazberry.xmaslegacy.user.User;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.InventoryHelper;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

/** Counts quest progress and pays rewards. Progress lives in {@link User#getQuests()}. Main thread. */
@Components.Exclude(type = ServerType.LOBBY)
public class QuestManager implements Initiator {
	public static final int DAILY_COUNT = 3;
	private static final ZoneId KST = ZoneId.of("Asia/Seoul");

	private final XmasLegacy plugin;
	private final UserManager um;
	private final ExpManager exp;
	private final MissionPrefixTracker titles;

	@Inject
	public QuestManager(XmasLegacy plugin, UserManager um, ExpManager exp, MissionPrefixTracker titles) {
		this.plugin = plugin;
		this.um = um;
		this.exp = exp;
		this.titles = titles;
	}

	@Override
	public void init() {
		Quests.setManager(this);
	}

	@Override
	public void close() {
		Quests.setManager(null);
	}

	void progress(@NotNull Player player, @NotNull String trigger, @NotNull String subject, int amount) {
		if (!Bukkit.isPrimaryThread()) {
			if (plugin.isEnabled()) Bukkit.getScheduler().runTask(plugin, () -> progress(player, trigger, subject, amount));
			return;
		}
		if (!player.isOnline()) return;
		User user = um.getUser(player.getUniqueId());
		if (user == null) return;
		titles.count(player, user, trigger, subject, amount);
		var quests = user.getQuests();

		if (!startersClaimed(quests)) { // dailies open once every starter reward was taken
			for (StarterQuest quest : StarterQuest.values()) {
				if (quests.isStarterDone(quest.id()) || !quest.matches(trigger, subject)) continue;
				quests.finishStarter(quest.id());
				announce(player, "&a[필수 퀘스트] &6" + quest.title());
			}
			return;
		}

		ensureDaily(quests);
		for (var daily : quests.daily()) {
			DailyQuest kind = DailyQuest.byId(daily.id());
			if (kind == null || !kind.matches(trigger, subject)) continue;
			if (!daily.add(amount)) continue;
			announce(player, "&b[데일리 퀘스트] &f" + kind.title(daily.goal()));
			titles.count(player, user, "daily", daily.id(), 1);
		}
	}

	/** Pays a finished starter quest clicked in the window. The last one opens the dailies. */
	public void claimStarter(@NotNull Player player, @NotNull StarterQuest quest) {
		User user = um.getUser(player.getUniqueId());
		if (user == null || !user.getQuests().claimStarter(quest.id())) return;
		pay(player, quest.money(), quest.item() == null ? null : new ItemStack(quest.item().material(), quest.item().amount()), StarterQuest.EXP, "&a[필수 퀘스트] &6" + quest.title());
		if (!startersClaimed(user.getQuests())) return;
		unlockDaily(player, user.getQuests());
		titles.count(player, user, "moment", "starter_all", 1);
	}

	/** Pays the day's quest at {@code index} when it is finished and not paid yet. */
	public void claimDaily(@NotNull Player player, int index) {
		User user = um.getUser(player.getUniqueId());
		if (user == null) return;
		var dailies = user.getQuests().daily();
		if (index < 0 || index >= dailies.size()) return;
		var daily = dailies.get(index);
		DailyQuest kind = DailyQuest.byId(daily.id());
		if (kind == null || !daily.claim()) return;
		int goal = daily.goal();
		pay(player, kind.money(goal), kind.item() == null ? null : new ItemStack(kind.item().material(), kind.item().amount()), kind.exp(goal), "&b[데일리 퀘스트] &f" + kind.title(goal));
	}

	/** On join and when the window opens: catches up on what the player already has, and the day's quests. */
	public void refresh(@NotNull Player player) {
		User user = um.getUser(player.getUniqueId());
		if (user == null) return;
		if (user.hasRole()) progress(player, "role", user.getRole().name(), 1);
		if (startersClaimed(user.getQuests())) ensureDaily(user.getQuests());
	}

	/** Every starter quest done and its reward taken: the dailies are open. */
	public static boolean startersClaimed(@NotNull QuestData quests) {
		for (StarterQuest quest : StarterQuest.values()) if (!quests.isStarterClaimed(quest.id())) return false;
		return true;
	}

	/** Finished quests whose reward is still waiting in the window. */
	public static long unclaimed(@NotNull QuestData quests) {
		if (!startersClaimed(quests))
			return java.util.Arrays.stream(StarterQuest.values()).filter(q -> quests.isStarterDone(q.id()) && !quests.isStarterClaimed(q.id())).count();
		return quests.daily().stream().filter(d -> d.done() && !d.claimed()).count();
	}

	/** Draws a new set when the day (KST) changed. */
	public static void ensureDaily(@NotNull QuestData quests) {
		String today = LocalDate.now(KST).toString();
		if (!today.equals(quests.dailyDate())) quests.newDaily(today, draw(new Random()));
	}

	/** {@link #DAILY_COUNT} different kinds, with different triggers while there are enough. */
	static @NotNull List<QuestData.Daily> draw(@NotNull Random random) {
		List<DailyQuest> kinds = new ArrayList<>(List.of(DailyQuest.values()));
		Collections.shuffle(kinds, random);
		List<DailyQuest> picked = new ArrayList<>();
		Set<String> triggers = new HashSet<>();
		for (DailyQuest kind : kinds) if (picked.size() < DAILY_COUNT && triggers.add(kind.trigger())) picked.add(kind);
		for (DailyQuest kind : kinds) if (picked.size() < DAILY_COUNT && !picked.contains(kind)) picked.add(kind);
		return picked.stream().map(kind -> new QuestData.Daily(kind.name(), kind.rollGoal())).toList();
	}

	private static void announce(Player player, String quest) {
		InfoUtils.info(player, quest + "&f 완료! &6/퀘스트&f 에서 보상을 받으세요.");
		player.playSound(player, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.2f);
	}

	private void pay(Player player, long money, @org.jetbrains.annotations.Nullable ItemStack item, int gained, String quest) {
		um.deposit(player.getUniqueId(), money);
		if (item != null) InventoryHelper.giveItemOrKeep(player, item);
		exp.addExp(player, gained);
		InfoUtils.info(player, quest + "&f 보상 지급! &7(+{}원, +{} 경험치)", String.format("%,d", money), gained);
		player.playSound(player, Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.4f);
	}

	private void unlockDaily(Player player, QuestData quests) {
		ensureDaily(quests);
		InfoUtils.info(player, "&6필수 퀘스트를 모두 끝냈습니다! &f이제 매일 &a데일리 퀘스트 {}개&f가 주어집니다. &6/퀘스트", DAILY_COUNT);
		player.playSound(player, Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
	}

}
