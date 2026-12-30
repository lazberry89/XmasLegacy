package org.lazberry.xmaslegacy.knockout;

import lombok.Data;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.party.PartyManager;
import org.lazberry.xmaslegacy.quest.Quests;
import org.lazberry.xmaslegacy.settings.Alert;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.InfoUtils;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Data
@Components.Exclude(type = ServerType.LOBBY)
public class KnockoutManager {
	private final Map<UUID, KnockoutPlayer> knockoutPlayers = new ConcurrentHashMap<>();
	private final PartyManager pm;
	private final UserManager um;

	private int reviveCount = 5;
	private double reviveHealth = 20.0;
	private static final int REVIVE_WARMTH = 50;
	private static final long REVIVE_SAFE_MILLIS = 3000;
	private final Map<UUID, Long> safeUntil = new ConcurrentHashMap<>();

	@Inject
	public KnockoutManager(PartyManager pm, UserManager um) {
		this.pm = pm;
		this.um = um;
	}

	public Optional<KnockoutPlayer> getKnockoutPlayer(UUID uuid) {
		return Optional.ofNullable(knockoutPlayers.get(uuid));
	}

	protected Collection<UUID> getKnockoutPlayerId() {
		return Collections.unmodifiableCollection(knockoutPlayers.keySet());
	}

	protected Collection<KnockoutPlayer> getKnockoutPlayers() {
		return Collections.unmodifiableCollection(knockoutPlayers.values());
	}

	/** Just revived: nothing hurts them for a moment, or the next blow knocks them out again. */
	public boolean isSafe(UUID uuid) {
		Long until = safeUntil.get(uuid);
		if (until == null) return false;
		if (System.currentTimeMillis() < until) return true;
		safeUntil.remove(uuid);
		return false;
	}

	public void removeKnockoutPlayer(Player player) {
		var uuid = player.getUniqueId();
		getKnockoutPlayer(uuid).ifPresent(KnockoutPlayer::cleanup);
		knockoutPlayers.remove(uuid);
	}

	public void removeKnockoutPlayer(@NotNull KnockoutPlayer player) {
		if (knockoutPlayers.containsValue(player)) {
			knockoutPlayers.remove(player.getUuid());
		}
		player.cleanup();
	}

	public void knockdownPlayer(@Nullable Player player) {
		if (player == null || !player.isOnline() || !player.isValid()) return;
		var uuid = player.getUniqueId();

		KnockoutPlayer kp = knockoutPlayers.computeIfAbsent(uuid,
				u -> new KnockoutPlayer(player, reviveCount, reviveHealth));
		InfoUtils.warn(player, "기절했습니다! &6({}/{})", kp.getReviveCount(), reviveCount);
		InfoUtils.warn(player, "바로 사망하려면 아무 아이템이나 버리세요. (아이템은 데스박스에 남습니다)");
		Quests.progress(player, "knockout", "", 1);
	}

	public void clickProcess(Player helper, Player downed) {
		var helperUuid = helper.getUniqueId();
		var downedUuid = downed.getUniqueId();

		if (pm.isParty(helperUuid, downedUuid)) {
			KnockoutPlayer kp = knockoutPlayers.get(downedUuid);
			if (kp == null) {
				InfoUtils.error(helper, "기절하지 않은 팀원입니다!");
				return;
			}
			switch (kp.touch()) {
				case TOO_FAST -> helper.sendActionBar(ColorUtils.chat(Alert.RED + "너무 빠릅니다!"));
				case PROGRESS -> {
					int progress = reviveCount - kp.getReviveCount();
					helper.sendActionBar(ColorUtils.chat(Alert.YELLOW + "&a소생 중... (" + progress + "/" + reviveCount + ")"));
					downed.sendActionBar(ColorUtils.chat(Alert.YELLOW + "&6" + helper.getName() + "&f님이 소생 중... (" + progress + "/" + reviveCount + ")"));
				}
				case REVIVED -> {
					knockoutPlayers.remove(downedUuid);
					safeUntil.put(downedUuid, System.currentTimeMillis() + REVIVE_SAFE_MILLIS);
					var user = um.getUser(downedUuid);
					if (user != null) user.setIcingState(Math.max(user.getIcingState(), REVIVE_WARMTH)); // or the cold knocks them out again
					Quests.progress(helper, "revive", "", 1);
					InfoUtils.info(helper, "&6&l" + downed.getName() + "&f&r님을 소생시켰습니다!");
					InfoUtils.info(downed, "&6&l" + helper.getName() + "&f&r님에 의해 소생되었습니다!");
				}
			}
		} else {
			InfoUtils.error(helper, "같은 파티원만 소생할 수 있습니다.");
		}
	}
}
