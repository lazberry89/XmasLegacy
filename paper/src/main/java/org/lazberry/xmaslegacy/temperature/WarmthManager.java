package org.lazberry.xmaslegacy.temperature;

import lombok.Getter;
import lombok.Setter;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Getter @Setter
@Components.Exclude(type = ServerType.LOBBY)
public class WarmthManager implements Initiator {
    private final Map<Long, WarmthZone> zones = new ConcurrentHashMap<>();
    private final WarmthZoneConfig zoneConfig;

    private volatile double bonusChance = 0.2;
    private volatile double maxRegenerateSum = 10.0;

    @Inject
    public WarmthManager(WarmthZoneConfig zoneConfig) {
        this.zoneConfig = zoneConfig;
    }

    @Override
    public void init() {
        zones.clear();
        zones.putAll(zoneConfig.loadSync(bonusChance, maxRegenerateSum));
    }

    public Collection<WarmthZone> getZones() {
        return Collections.unmodifiableCollection(zones.values());
    }

    public WarmthZone getWarmthZone(Location loc) {
        var id = loc.getChunk().getChunkKey();
        return zones.get(id);
    }

    public WarmthZone getWarmthZone(long chunkKey) {
        return zones.get(chunkKey);
    }

    public WarmthZone getWarmthZone(Chunk chunk) {
        return zones.get(chunk.getChunkKey());
    }

    public void createWarmthZone(Chunk chunk, WarmthLevel level) {
        zones.computeIfAbsent(chunk.getChunkKey(), i -> new WarmthZone(chunk, level, bonusChance, maxRegenerateSum));
    }

    public void removeWarmthZone(long id) {
        if (zones.remove(id) != null) zoneConfig.saveAsync(List.copyOf(zones.values()));
    }

    /**
     * Buys one period. The same level extends the time left; another level replaces the zone and the time left is lost.
     * shortcut: zones are keyed by chunk only, so the same chunk in two worlds of one server collides; key by world too if a server gets a second region world.
     */
    public WarmthZone subscribe(World world, long chunkKey, WarmthLevel level, long now) {
        var current = zones.get(chunkKey);
        boolean extend = current != null && current.getLevel() == level && current.getExpiresAt() > now;
        var zone = current != null && current.getLevel() == level ? current
                : new WarmthZone(world, chunkKey, level, bonusChance, maxRegenerateSum);
        zone.setExpiresAt((extend ? current.getExpiresAt() : now) + WarmthLevel.SUBSCRIPTION_MILLIS);
        zones.put(chunkKey, zone);
        zoneConfig.saveAsync(List.copyOf(zones.values()));
        return zone;
    }

    public void removeExpired(long now) {
        if (zones.values().removeIf(z -> z.isExpired(now))) zoneConfig.saveAsync(List.copyOf(zones.values()));
    }

    @Override
    public void close() {
        zoneConfig.saveSync(getZones());
        zones.clear();
    }
}
