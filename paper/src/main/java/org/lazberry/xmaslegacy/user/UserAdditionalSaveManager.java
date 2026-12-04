package org.lazberry.xmaslegacy.user;

import org.lazberry.xmaslegacy.user.database.UserSaveManager;
import org.lazberry.xmaslegacy.utils.ServerUtils;
import org.lazberry.xmaslegacy.XmasLegacy;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.jetbrains.annotations.Blocking;
import org.lazberry.xmaslegacy.framework.InitiatePriority;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Priority;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.utils.FloodgateUtils;

@Slf4j
@Components.Exclude(type = ServerType.LOBBY)
public class UserAdditionalSaveManager implements Initiator {
    private final UserSaveManager userSaveManager;

    @Inject
    public UserAdditionalSaveManager(UserSaveManager userSaveManager) {
        this.userSaveManager = userSaveManager;
    }

    @Override
    public void init() {
        userSaveManager.clearCache();
        loadAll();
    }

    @Blocking
    private void loadAll() {
        Bukkit.getOnlinePlayers().forEach(p -> {
            try {
                var uuid = p.getUniqueId();
                var name = p.getName();
                boolean isFloodgate = false;
                try {
                    isFloodgate = FloodgateUtils.isFloodgate(uuid);
                } catch (Throwable ignored) {}
                // Like a join, so the network keeps listing the player on this server.
                userSaveManager.onJoinAsync(uuid, name, ServerUtils.getServerType(XmasLegacy.getInstance()).name(), isFloodgate).join();
                log.info("Loaded user info for online player {} ({}) on reload.", name, uuid);
            } catch (Exception e) {
                log.error("Failed to load user info for player {} on reload", p.getName(), e);
            }
        });
    }

    @Override
    @Priority(InitiatePriority.FAST)
    public void close() {
        userSaveManager.saveAll();
        if (Bukkit.isStopping()) userSaveManager.signOffAll(); // not on a plugin reload: the players stay
        userSaveManager.clearCache();
    }
}
