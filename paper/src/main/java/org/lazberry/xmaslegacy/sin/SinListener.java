package org.lazberry.xmaslegacy.sin;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.join.PlayerDataReadyEvent;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.UserHandler;

@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class SinListener implements Listener {
    private final SinManager sinManager;
    private final UserManager userManager;

    @Inject
    public SinListener(SinManager sinManager, UserManager userManager) {
        this.sinManager = sinManager;
        this.userManager = userManager;
    }

    @EventHandler
    public void onJoinWithSin(PlayerDataReadyEvent e) {
        var player = e.getPlayer();

        var uuid = player.getUniqueId();
        var user = userManager.getUser(uuid);

        if (user == null) {
            UserHandler.loadUser(player, true);
            return;
        }
        int userSinAmount = user.getSinPoints();

    }
}
