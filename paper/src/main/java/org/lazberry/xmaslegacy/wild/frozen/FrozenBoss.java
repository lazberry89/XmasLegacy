package org.lazberry.xmaslegacy.wild.frozen;

import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Task;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.enchant.BleedingManager;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.icing.IcingBossBarManager;
import org.lazberry.xmaslegacy.icing.PlayerIcingStateReduceEvent;
import org.lazberry.xmaslegacy.party.Party;
import org.lazberry.xmaslegacy.party.PartyManager;
import org.lazberry.xmaslegacy.plugin.Tasks;
import org.lazberry.xmaslegacy.settings.Alert;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ProxyBukkit;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

/** Keeps the fights against Frozen and those against the frost swordsman. Neither appears by himself: {@link FrozenSummon} calls Frozen, so far only {@link FrozenCommand} the swordsman. */
@Task
@Components.Include(type = {ServerType.MAIN, ServerType.WILD})
public class FrozenBoss implements Tasks {
	private static final int APART = 96; // between two fights
	static final String TAG = "xmaslegacy_frozen";

	private final UserManager um;
	private final IcingBossBarManager bar;
	private final PartyManager parties;
	private final BleedingManager bleeding;
	private final List<FrozenFight> fights = new ArrayList<>();
	private final List<SwordsmanFight> duels = new ArrayList<>();
	private @Nullable BukkitTask task;

	@Inject
	public FrozenBoss(UserManager um, IcingBossBarManager bar, PartyManager parties, BleedingManager bleeding) {
		this.um = um;
		this.bar = bar;
		this.parties = parties;
		this.bleeding = bleeding;
	}

	@Override
	public void startTask(@NotNull XmasLegacy plugin) {
		if (task == null) task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1, 1);
	}

	@Override
	public void stopTask() {
		if (task == null) return;
		task.cancel();
		task = null;
		fights.forEach(FrozenFight::end);
		fights.clear();
		duels.forEach(SwordsmanFight::end);
		duels.clear();
	}

	void tick() {
		for (FrozenFight fight : List.copyOf(fights)) if (!fight.tick()) fights.remove(fight);
		for (SwordsmanFight duel : List.copyOf(duels)) if (!duel.tick()) duels.remove(duel);
	}

	static boolean modelled() {
		return Bukkit.getPluginManager().isPluginEnabled("BetterModel");
	}

	/** @return why that boss cannot rise there, or null */
	@Nullable String refuse(@NotNull Location at, @NotNull String who) {
		if (at.getWorld().getDifficulty() == Difficulty.PEACEFUL) return "평화로움 난이도에서는 " + who + "이 깨어나지 않습니다.";
		if (homes().anyMatch(h -> h.getWorld() == at.getWorld() && h.distanceSquared(at) < APART * APART)) return "가까운 곳에 이미 다른 보스가 깨어나 있습니다.";
		if (!FrozenGround.fits(at)) return who + "이 일어설 자리가 없습니다. 넓고 평평하며 하늘이 트인 곳이어야 합니다.";
		return null;
	}

	private Stream<Location> homes() {
		return Stream.concat(fights.stream().map(FrozenFight::home), duels.stream().map(SwordsmanFight::home));
	}

	/** @return whether one of them is awake so near that the seal could reach there */
	boolean isFighting(@NotNull Location at) {
		double r = FrozenSeal.RADIUS + 12;
		return homes().anyMatch(h -> h.getWorld() == at.getWorld() && h.distanceSquared(at) < r * r);
	}

	/** Without asking {@link #refuse}. Only the one who called him and their party may fight: four at most, as many as a party holds. */
	@NotNull FrozenFight begin(@NotNull Location at, @NotNull Player by) {
		FrozenFight fight = new FrozenFight(this, at, partyOf(by));
		fights.add(fight);
		return fight;
	}

	/** The same for the frost swordsman. @return null when another plugin refused him */
	@Nullable SwordsmanFight duel(@NotNull Location at, @NotNull Player by) {
		SwordsmanFight duel = SwordsmanFight.begin(this, at, partyOf(by));
		if (duel != null) duels.add(duel);
		return duel;
	}

	private Set<UUID> partyOf(Player by) {
		Set<UUID> party = new HashSet<>(Set.of(by.getUniqueId()));
		Party theirs = parties.getParty(by.getUniqueId());
		if (theirs != null) party.addAll(theirs.getMembers());
		return party;
	}

	@Nullable FrozenFight fightOf(@NotNull Entity entity) {
		for (FrozenFight fight : fights) if (fight.isBoss(entity) || fight.isWarrior(entity)) return fight;
		return null;
	}

	@Nullable SwordsmanFight duelOf(@NotNull Entity entity) {
		for (SwordsmanFight duel : duels) if (duel.isBoss(entity)) return duel;
		return null;
	}

	/** @return whether the swordsman had sent that shot back and has dealt with it */
	boolean returned(@NotNull Entity shot, @NotNull Player victim) {
		for (SwordsmanFight duel : duels) if (duel.returned(shot, victim)) return true;
		return false;
	}

	void bleed(@NotNull Player victim, @NotNull LivingEntity by, int level) {
		bleeding.bleed(victim, by, level);
	}

	boolean isStriking() {
		return fights.stream().anyMatch(FrozenFight::isStriking) || duels.stream().anyMatch(SwordsmanFight::isStriking);
	}

	/** His beam and icicles. */
	public static boolean isMagic(@NotNull DamageSource source) {
		return source.getDamageType() == DamageType.MAGIC && source.getCausingEntity() != null && source.getCausingEntity().getScoreboardTags().contains(TAG);
	}

	/** Who brought him down, when this is him; empty for anything else, his warriors included. */
	public @NotNull List<Player> slayers(@NotNull Entity entity) {
		for (FrozenFight fight : fights) if (fight.isBoss(entity)) return List.copyOf(fight.fighters());
		return List.of();
	}

	/** Tells every server who did it. */
	static void proclaim(@NotNull String foe, @NotNull List<String> names) {
		if (names.isEmpty()) return;
		ProxyBukkit.broadcast(ColorUtils.chat(Alert.XmasLegacy + " &6" + String.join("&f, &6", names) + "&f님이 " + (names.size() > 1 ? "힘을 합쳐" : "홀로") + " &b" + foe + "&f을 처치하였습니다!"));
	}

	void warm(@NotNull Player player, int amount) {
		var user = um.getUser(player.getUniqueId());
		if (user == null || user.isImmuneToIcing() || user.getIcingState() >= 100) return;
		user.setIcingState(Math.min(100, user.getIcingState() + amount));
		bar.updateBar(player, user.getIcingState());
	}

	/** Through the same event as the cold itself, so the Warmth enchantment softens it too. */
	void chill(@NotNull Player player, int amount) {
		var user = um.getUser(player.getUniqueId());
		if (user == null || user.isImmuneToIcing()) return;
		int before = user.getIcingState();
		var event = new PlayerIcingStateReduceEvent(player, user, before, Math.max(0, before - amount));
		if (!event.callEvent()) return;
		user.setIcingState(event.getNextAmount());
		bar.updateBar(player, user.getIcingState());
		player.getWorld().playSound(player.getLocation(), Sound.ENTITY_PLAYER_HURT_FREEZE, SoundCategory.HOSTILE, 1, 0.8f);
	}
}
