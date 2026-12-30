package org.lazberry.xmaslegacy.bags;

import com.destroystokyo.paper.event.player.PlayerPostRespawnEvent;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.bags.database.BagSaveManager;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.join.PlayerDataReadyEvent;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.StunUtils;

@Slf4j
@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class BagSessionListener implements Listener {
    private final BagManager bagManager;
    private final BagSaveManager saveManager;
    private final BagMailbox mailbox;
    private final XmasLegacy plugin;

    @Inject
    public BagSessionListener(BagManager bagManager, BagSaveManager saveManager, BagMailbox mailbox, XmasLegacy plugin) {
        this.bagManager = bagManager;
        this.saveManager = saveManager;
        this.mailbox = mailbox;
        this.plugin = plugin;
    }

    @EventHandler
    public void loadBagWhenPlayerJoin(PlayerJoinEvent e) {
        var player = e.getPlayer();
        var uuid = player.getUniqueId();

        StunUtils.stun(uuid, "정보 로드");
        saveManager.loadBagWhenJoin(uuid).whenComplete((bag, ex) ->
            Bukkit.getScheduler().runTask(plugin, () -> {
                StunUtils.release(uuid);
                if (!player.isOnline()) return; // left meanwhile; the next join loads again
                if (ex != null) {
                InfoUtils.error(player, "가방 정보를 불러오지 못했습니다. 관리자에게 문의하세요.");
                    log.error("Failed to load player({})'s bag contents.", player.getName());
                    return;
                }
                bagManager.setUserBag(uuid, bag);
                mailbox.tryDeliver(player);
            }));
    }

    /** The other half of the mailbox gate: whichever of bag load / data sync finishes last delivers. */
    @EventHandler
    public void deliverMailboxWhenDataReady(PlayerDataReadyEvent e) {
        mailbox.tryDeliver(e.getPlayer());
    }

    @EventHandler
    public void deliverMailboxWhenRespawned(PlayerPostRespawnEvent e) {
        mailbox.tryDeliver(e.getPlayer());
    }

    @EventHandler
    public void saveBagWhenPlayerLeave(PlayerQuitEvent e) {
        var player = e.getPlayer();
        var uuid = player.getUniqueId();

        Bag bag = bagManager.getBag(uuid);
        if (bag == null) return; // never loaded: nothing of the player's to save
        bagManager.removeUserBag(uuid); // now, or it could remove the bag of a quick rejoin
        saveManager.saveBag(bag).whenComplete((v, ex) -> {
                if (ex != null) {
                    log.error("Failed to save player({})'s bag on quit. Data may be lost!", player.getName(), ex);
                } else {
                    log.info("Saved player({})'s bag contents.", player.getName());
                    }
                    });
    }
}
