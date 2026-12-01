package org.lazberry.xmaslegacy.prefix;

import net.kyori.adventure.text.Component;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.settings.Alert;
import org.lazberry.xmaslegacy.utils.ColorUtils;

import java.util.concurrent.CompletableFuture;

@Components.Exclude(type = ServerType.LOBBY)
public class ServerPrefixManager {
    private final CommonPrefixManager prefixManager;

    @Inject
    public ServerPrefixManager(CommonPrefixManager prefixManager) {
        this.prefixManager = prefixManager;
    }

	public CompletableFuture<Boolean> grantPrefix(Player target, ServerPrefix prefix) {
		var uuid = target.getUniqueId();
		return prefixManager.grantUniquePrefix(uuid, prefix).handle((value, ex) -> {
			if (value == null || ex != null) return false;
			sendAlertEffect(target, prefix);
			return true;
		});
	}

	private void sendAlertEffect(Player target, ServerPrefix prefix) {
		Component msg = ColorUtils.chat(Alert.XmasLegacy + " &f칭호 ")
				.append(prefix.prefix())
				.append(ColorUtils.chat(" &f가 지급되었습니다. &6'/prefix inv'&f로 확인하세요."));
		target.sendMessage(msg);
		target.playSound(target, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f);
	}
}
