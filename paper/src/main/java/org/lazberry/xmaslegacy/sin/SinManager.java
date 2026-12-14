package org.lazberry.xmaslegacy.sin;

import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.user.User;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.UserHandler;

import java.util.UUID;

@Components.Exclude(type = ServerType.LOBBY)
public class SinManager {
    private final UserManager userManager;

    @Inject
    public SinManager(UserManager userManager) {
        this.userManager = userManager;
    }

    public void addSinPoints(Player player, int point) {
        var user = userManager.getUser(player.getUniqueId());
        if (user == null) UserHandler.loadUser(player, true);
        else handleUserByLevel(player, user, point);
    }

    private void handleUserByLevel(Player player, User user, int points) {
        var level = SinLevel.getLevelByAmount(points);
        user.addSinPoints(points);
        switch (level) {
            case LOW -> {
                player.sendActionBar(ColorUtils.chat("&c벌점점수 상승. 플레이에 유의하세요."));
                player.playSound(player, Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            }
            case WARNING -> {}
            case CRIMINAL -> {}
            case FULLSTACK -> {}
        }
    }

    public void clearPoints(UUID uuid) {
        var user = userManager.getUser(uuid);
        if (user != null) user.setSinPoints(0);
    }
}
