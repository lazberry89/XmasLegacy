package org.lazberry.xmaslegacy.prefix;

import net.kyori.adventure.text.Component;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.settings.Alert;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ProxyBukkit;

import java.util.concurrent.CompletableFuture;

@Components.Exclude(type = ServerType.LOBBY)
public class PrefixHandler {
    private static CommonPrefixManager prefixManager;

    @Inject
    public PrefixHandler(CommonPrefixManager injected) {
        prefixManager = injected;
    }

	private static void throwsException() {
		if (prefixManager == null)
			throw new IllegalStateException("Manager is not injected to class. Wait for the Initiation");
	}

	/** One-owner prefixes only: records the owner so nobody else can get it. False when someone already has it. */
	public static CompletableFuture<Boolean> grant(Player target, ServerPrefix prefix) {
		throwsException();

		var uuid = target.getUniqueId();
		return prefixManager.grantUniquePrefix(uuid, prefix).handle((value, ex) -> {
			if (!Boolean.TRUE.equals(value) || ex != null) return false; // false: someone already owns it
			sendAlertEffect(target, prefix);
			return true;
		});
	}

	/** Frees a one-owner prefix taken from {@code uuid}. */
	public static CompletableFuture<Void> release(java.util.UUID uuid, ServerPrefix prefix) {
		throwsException();
		return prefixManager.releaseUniquePrefix(uuid, prefix);
	}

	/** Hovering a mission title shows how it is earned; hidden conditions too, as /미션칭호 does once somebody owns it. */
	static Component withCondition(ServerPrefix prefix) {
		if (!(prefix instanceof MissionPrefix mission)) return prefix.prefix();
		return prefix.prefix().hoverEvent(ColorUtils.chat("&e획득 조건\n" + MissionPrefixGui.condition(mission, true, false)));
	}

	public static void announceOwner(Player owner, ServerPrefix prefix) {
		ProxyBukkit.broadcast(ColorUtils.chat(Alert.XmasLegacy + " &6" + owner.getName() + "&f님이 단 한 명만 가질 수 있는 칭호 ")
				.append(withCondition(prefix)).append(ColorUtils.chat("&f를 차지했습니다!")));
	}

	public static void sendAlertEffect(Player target, ServerPrefix prefix) {
		Component msg = ColorUtils.chat(Alert.XmasLegacy + " &f칭호 ")
				.append(withCondition(prefix))
				.append(ColorUtils.chat(" &f가 지급되었습니다. &6'/prefix inv'&f로 확인하세요."));
		target.sendMessage(msg);
		target.playSound(target, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f);
	}
}
