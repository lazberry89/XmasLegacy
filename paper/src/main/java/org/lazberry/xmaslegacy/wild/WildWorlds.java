package org.lazberry.xmaslegacy.wild;

import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.extent.clipboard.BlockArrayClipboard;
import com.sk89q.worldedit.function.operation.ForwardExtentCopy;
import com.sk89q.worldedit.function.operation.Operations;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.session.ClipboardHolder;
import com.sk89q.worldedit.util.SideEffectSet;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.GameRules;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.block.Biome;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.util.BoundingBox;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.InitiatePriority;
import org.lazberry.xmaslegacy.framework.annotation.Priority;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.wild.frozen.FrozenMist;
import org.lazberry.xmaslegacy.wild.frozen.FrozenMistBiomes;
import org.lazberry.xmaslegacy.wild.frozen.FrozenMistIce;

import java.io.File;

/**
 * Wild server worlds: the default world is the shop (a void world), {@link #WILDERNESS} is the land players build on.
 * <p>
 * A shop_migration.yml in the data folder makes the next start copy a box of the default world into a new void
 * world named {@code target}; the file is renamed to .done afterwards. Used once to lift the shop out of the old land.
 */
@Slf4j
@Components.Include(type = ServerType.WILD)
public class WildWorlds implements Initiator {
	public static final String WILDERNESS = "wild";

	private final XmasLegacy plugin;

	@Inject
	public WildWorlds(XmasLegacy plugin) {
		this.plugin = plugin;
	}

	@Override
	@Priority(InitiatePriority.FAST) // positions the others read before it is reopened would point into the closed one
	public void init() {
		openWilderness();
		for (World world : Bukkit.getWorlds()) {
			world.setGameRule(GameRules.PLAYERS_SLEEPING_PERCENTAGE, 0); // 0: one sleeper is always enough
		}
		// The shop folder was made as another world; this writes its spawn back under the default world's name.
		World shop = Bukkit.getWorlds().getFirst();
		shop.setSpawnLocation(shop.getSpawnLocation());
		File marker = new File(plugin.getDataFolder(), "shop_migration.yml");
		// After start-up: WorldEdit and the source world must be ready.
		if (marker.exists()) Bukkit.getScheduler().runTask(plugin, () -> migrate(marker));
	}

	/** Made on the first start, loaded on every later one: the placement rules are not saved with the world. */
	private void openWilderness() {
		Biome mist = FrozenMist.biome();
		World loaded = Bukkit.getWorld(WILDERNESS);
		// Multiverse loads the worlds it knows before us, without our rules. Never save one that was read without the biome.
		if (loaded != null && !Bukkit.unloadWorld(loaded, mist != null)) {
			log.error("[FrozenMist] {} was already loaded and could not be reopened: new land will have no frozen mist.", WILDERNESS);
			return;
		}
		if (mist == null) {
			log.error("[FrozenMist] The biome {} is missing (is XmasEnchants installed?). {} stays closed, or its saved biomes would be lost.", FrozenMist.KEY, WILDERNESS);
			return;
		}
		World world = new WorldCreator(WILDERNESS).biomeProvider(new FrozenMistBiomes(mist)).createWorld();
		if (world == null) log.error("[FrozenMist] Could not open {}.", WILDERNESS);
		else world.getPopulators().add(new FrozenMistIce()); // the few chunks made before this are at the spawn, which has no mist
	}

	private void migrate(File marker) {
		var cfg = YamlConfiguration.loadConfiguration(marker);
		World from = Bukkit.getWorlds().getFirst();
		World to = new WorldCreator(cfg.getString("target", "wild_shop")).generator(new VoidGenerator()).createWorld();
		if (to == null) {
			log.error("[ShopMigration] Could not create the target world.");
			return;
		}
		BlockVector3 min = BlockVector3.at(cfg.getInt("min.x"), cfg.getInt("min.y"), cfg.getInt("min.z"));
		BlockVector3 max = BlockVector3.at(cfg.getInt("max.x"), cfg.getInt("max.y"), cfg.getInt("max.z"));
		try {
			CuboidRegion region = new CuboidRegion(BukkitAdapter.adapt(from), min, max);
			BlockArrayClipboard clipboard = new BlockArrayClipboard(region);
			try (EditSession source = WorldEdit.getInstance().newEditSession(BukkitAdapter.adapt(from))) {
				ForwardExtentCopy copy = new ForwardExtentCopy(source, region, clipboard, min);
				copy.setCopyingEntities(false); // entities below, without Citizens' NPCs and their name tags
				Operations.complete(copy);
			}
			try (EditSession target = WorldEdit.getInstance().newEditSession(BukkitAdapter.adapt(to))) {
				target.setSideEffectApplier(SideEffectSet.none()); // with physics, hanging lanterns drop before their chain is in
				Operations.complete(new ClipboardHolder(clipboard).createPaste(target).to(min).ignoreAirBlocks(false).build());
			}
		} catch (Exception e) {
			log.error("[ShopMigration] Copying the blocks failed.", e);
			return;
		}
		log.info("[ShopMigration] Copied blocks {} to {} into {}.", min, max, to.getName());
		// Entities load a moment after their chunk; WorldEdit has just loaded the chunks.
		Bukkit.getScheduler().runTaskLater(plugin, () -> {
			var box = BoundingBox.of(new Location(from, min.x(), min.y(), min.z()), new Location(from, max.x() + 1, max.y() + 1, max.z() + 1));
			int copied = 0, skipped = 0;
			for (Entity e : from.getNearbyEntities(box)) {
				if (e instanceof Player || e.hasMetadata("NPC") || !e.isPersistent()) {
					skipped++;
					continue;
				}
				var snapshot = e.createSnapshot();
				if (snapshot == null) {
					skipped++;
					continue;
				}
				Location at = e.getLocation();
				at.setWorld(to);
				snapshot.createEntity(at);
				copied++;
				log.info("[ShopMigration] Entity {} at {}, {}, {}", e.getType(), at.getBlockX(), at.getBlockY(), at.getBlockZ());
			}
			Location spawn = from.getSpawnLocation();
			to.setSpawnLocation(cfg.getInt("spawn.x", spawn.getBlockX()), cfg.getInt("spawn.y", spawn.getBlockY()), cfg.getInt("spawn.z", spawn.getBlockZ()));
			to.save();
			boolean renamed = marker.renameTo(new File(marker.getParentFile(), "shop_migration.yml.done"));
			log.info("[ShopMigration] Done: {} entities copied, {} skipped. Marker renamed: {}", copied, skipped, renamed);
		}, 100L);
	}
}
