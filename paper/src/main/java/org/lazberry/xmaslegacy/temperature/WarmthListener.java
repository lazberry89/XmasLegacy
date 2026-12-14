package org.lazberry.xmaslegacy.temperature;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.region.event.RegionDeleteEvent;

@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class WarmthListener implements Listener {
    private final WarmthManager wm;

    @Inject
    public WarmthListener(WarmthManager wm) {
        this.wm = wm;
    }

    /** A subscription belongs to the region; it ends with it, without a refund. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onRegionDelete(RegionDeleteEvent e) {
        wm.removeWarmthZone(e.getRegion().getKey());
    }
}
