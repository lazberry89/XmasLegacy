package org.lazberry.xmaslegacy.region;

import com.google.gson.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.Constants;
import org.lazberry.xmaslegacy.utils.IDGenerator;

import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

@Getter @Setter
public class Region {
	public static final Gson GSON = new GsonBuilder()
			.registerTypeHierarchyAdapter(World.class, (JsonSerializer<World>) (world, type, context) ->
					new JsonPrimitive(world != null ? world.getName() : "world"))
			.registerTypeHierarchyAdapter(World.class, (JsonDeserializer<World>) (json, type, context) -> {
				String str = json.getAsString();
				if (str == null || str.isEmpty()) return null;

				// 1) 월드 이름으로 조회
				World w = Bukkit.getWorld(str);
				if (w != null) return w;

				// 2) 과거에 UUID로 저장된 구버전 데이터 호환
				try {
					UUID uid = UUID.fromString(str);
					w = Bukkit.getWorld(uid);
					if (w != null) return w;
				} catch (IllegalArgumentException ignored) {}

				// 3) 어떤 경우에도 null이 되지 않도록 첫 번째 기본 월드로 안전하게 폴백
				return null; // not some other world: the region would be moved there for good on the next save
			}).create();

    public String toGson() {
        permissions(); // writes migrated data, not the legacy booleans
        return GSON.toJson(this);
    }

    public static Region fromGson(String gson) {
        if (gson == null || gson.isEmpty()) return null;
        try {
            return GSON.fromJson(gson, Region.class);
        } catch (Exception e) {
            return null;
        }
    }

    private final UUID owner;
    private final String id;
    private final World world;
    private final long key;

    private transient @Nullable BlockDisplay indicator;
    private transient @Nullable Interaction interaction;
    @Getter(AccessLevel.NONE) @Setter(AccessLevel.NONE)
    private Set<RegionPermission> permissions = RegionPermission.defaults();
    /** Only in data saved before {@link #permissions} existed; cleared once migrated. */
    @Getter(AccessLevel.NONE) @Setter(AccessLevel.NONE)
    private Boolean allowPublicEntry, allowPublicInteraction;

    public Region(Player p, Location loc) {
        this.owner = p.getUniqueId();
        this.id = IDGenerator.generateRandomId(Constants.ID_LENGTH);
        this.world = loc.getWorld();
        var chunk = loc.getChunk();
        this.key = chunk.isLoaded() && chunk.isGenerated() ? chunk.getChunkKey() : -1;
    }

    public boolean isValid() {
        return key != -1 && world != null;
    }

    public boolean isInside(@NotNull Location loc) {
        if (this.world == null || !this.world.equals(loc.getWorld())) return false; // 월드가 다르면 바로 컷
        return Chunk.getChunkKey(loc) == this.key;
    }

    public boolean isInside(@NotNull Chunk c) {
        if (this.world == null || !this.world.equals(c.getWorld())) return false;
        return c.getChunkKey() == this.key;
    }

    public @Nullable Chunk getChunk() {
        if (world == null) return null;
        return world.getChunkAt(getChunkX(), getChunkZ());
    }

    public int getChunkX() {
        return (int) this.key;
    }
    public int getChunkZ() {
        return (int) (this.key >> 32);
    }

    private Set<RegionPermission> permissions() {
        if (permissions == null || allowPublicEntry != null || allowPublicInteraction != null) {
            var migrated = EnumSet.noneOf(RegionPermission.class);
            if (!Boolean.FALSE.equals(allowPublicEntry)) migrated.add(RegionPermission.ENTRY);
            if (Boolean.TRUE.equals(allowPublicInteraction)) {
                migrated.addAll(EnumSet.complementOf(EnumSet.of(RegionPermission.ENTRY)));
            }
            permissions = migrated;
            allowPublicEntry = allowPublicInteraction = null;
        }
        return permissions;
    }

    public boolean isAllowed(@NotNull RegionPermission permission) {
        return permissions().contains(permission);
    }

    public void setAllowed(@NotNull RegionPermission permission, boolean allowed) {
        if (allowed) permissions().add(permission);
        else permissions().remove(permission);
    }

    public void toggle(@NotNull RegionPermission permission) {
        setAllowed(permission, !isAllowed(permission));
    }

	@Contract("_ -> new")
    public @NotNull Location getTrueCenter(@NotNull Chunk chunk) {
        int minX = chunk.getX() << 4;
        int minZ = chunk.getZ() << 4;

        double centerX = minX + 7.5;
        double centerZ = minZ + 7.5;
        double centerY = chunk.getWorld().getHighestBlockYAt(minX + 8, minZ + 8) + 1.0;

        return new Location(chunk.getWorld(), centerX, centerY, centerZ);
    }
    public Location getBlockCenter(@NotNull Chunk chunk) {
        int minX = chunk.getX() << 4;
        int minZ = chunk.getZ() << 4;

        int centerX = minX + 8;
        int centerZ = minZ + 8;
        int centerY = chunk.getWorld().getHighestBlockYAt(centerX, centerZ);

        return new Location(chunk.getWorld(), centerX, centerY, centerZ);
    }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof Region r)) return false;
        return r.getId().equals(this.id);
    }

    @Override
    public int hashCode() {
        return this.id.hashCode();
    }

}
