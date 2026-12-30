package org.geysermc.floodgate.api; import java.util.*;
public interface FloodgateApi { Set<UUID> MOBILE = new HashSet<>(); static FloodgateApi getInstance() { return new FloodgateApi() {}; }
	default boolean isFloodgatePlayer(UUID u) { return MOBILE.contains(u); } default org.geysermc.floodgate.api.player.FloodgatePlayer getPlayer(UUID u) { return null; } }
