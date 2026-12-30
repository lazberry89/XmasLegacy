package org.lazberry.xmaslegacy.open;

import com.google.gson.JsonObject;
import lombok.extern.slf4j.Slf4j;
import net.luckperms.api.LuckPermsProvider;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.utils.ServerUtils;
import org.lazberry.xmaslegacy.wild.WildWorlds;
import redis.clients.jedis.DefaultJedisClientConfig;
import redis.clients.jedis.RedisClient;
import redis.clients.jedis.params.ScanParams;
import redis.clients.jedis.resps.ScanResult;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Step two of the server reset ({@link ServerResetCommand}): runs first thing in onEnable, before any manager has
 * loaded data, when this server's folder holds {@link #MARKER}. Wild's land goes earlier, in onLoad, and grows back
 * from the same seed. Everything removed is moved or written to
 * backups/server-reset-(time)/(server) first. Main also wipes the shared DB and Redis, and lobby's player files
 * (lobby runs an older build without this). A failed step leaves the marker, so the next start tries again.
 */
@Slf4j
public final class ServerResetter {
	static final String MARKER = "server_reset.pending";
	/** In wild's folder: only its land is made again, the users keep everything else. */
	static final String LAND_MARKER = "land_reset.pending";

	/** Player data. Kept on purpose: products, product_orders, donate (payments), catalog_sample, vote_reward, notices. */
	private static final List<String> USER_TABLES = List.of("users", "bags", "bag_mailbox", "user_catalog",
			"unique_prefix", "Advancements", "Players", "Teams", "Unredeemed", "alias_requests", "inquiry_logs", "vote", "player_snapshots");
	private static final String HUSKSYNC_SCHEMA = "HuskSync";
	private static final List<String> HUSKSYNC_TABLES = List.of("husksync_user_data", "husksync_users",
			"husksync_map_data", "husksync_map_ids", "COSMETICDATABASE");
	/** Never network:* (open state, reset state, bans, online counts). */
	private static final List<String> REDIS_PATTERNS = List.of("user:*", "uuid:*", "user_catalog:*", "bag:owner:*",
			"husksync:*", "rank:*", "party:*", "tpa:request:*", "transfer:location:*", "inquiry:*", "id:*-inquiry");
	private static final List<String> WORLD_PLAYER_DIRS = List.of("playerdata", "stats", "advancements");
	private static final List<String> PLUGIN_PLAYER_DIRS = List.of("SCore/player_settings", "WorldEdit/sessions",
			"AdvancedPortals/playerData", "UltraCosmetics/data");
	/** Voice chat accounts and Discord links. */
	private static final List<String> PLUGIN_PLAYER_FILES = List.of("SimpleVoice-Geyser/accounts.json", "DiscordSRV/accounts.aof");
	/** In XmasLegacy's folder, about places in the land: player regions, death boxes, unfinished buildings. Recreated empty on load. */
	private static final List<String> LAND_FILES = List.of("regions.yml", "death_box.yml", "build_task.yml");
	private static final String OLD_BAGS = "bags.yml";
	private static final String COIN_SALES = "casino_sales.yml"; // money owed to players
	/** Of wild's land: level.dat holds the seed, game rules and spawn; uid.dat is the world id other plugins know. */
	private static final Set<String> LAND_KEPT = Set.of("level.dat", "level.dat_old", "uid.dat", "paper-world.yml", "datapacks");
	private static final String LAND_BORDER = "world_border.dat";
	private static final String NETHER = "world_nether", END = "world_the_end"; // of wild, reached from its land

	/** One backup folder per reset, shared by the onLoad and onEnable steps. */
	private static File backup;
	private static boolean landMoved;

	private ServerResetter() {}

	private static File backup(JavaPlugin plugin) {
		if (backup == null) backup = new File(networkRoot(plugin), "backups/server-reset-"
				+ LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + "/" + serverDir(plugin).getName());
		return backup;
	}

	private static File serverDir(JavaPlugin plugin) {
		return plugin.getDataFolder().getAbsoluteFile().getParentFile().getParentFile();
	}

	/**
	 * From onLoad, before any plugin is enabled: other plugins' player files go before those plugins read them,
	 * or they would write what they hold back when they stop. runIfPending repeats it if this fails.
	 * Wild's land goes here too: Multiverse opens it before our onEnable.
	 */
	public static void moveFilesIfPending(@NotNull XmasLegacy plugin) {
		resetLandIfPending(plugin);
		if (!new File(plugin.getDataFolder(), MARKER).exists()) return;
		try {
			movePluginPlayerFiles(new File(serverDir(plugin), "plugins"), new File(backup(plugin), "plugins"));
		} catch (IOException e) {
			log.error("[ServerReset] Could not move the plugin player files early; retrying on enable.", e);
		}
		if (ServerUtils.getServerType(plugin) != ServerType.WILD) return;
		try {
			moveLands(serverDir(plugin), backup(plugin));
			landMoved = true;
			log.warn("[ServerReset] Moved the land, the Nether and the End of {} away; they are made again.", WildWorlds.WILDERNESS);
		} catch (IOException e) {
			log.error("[ServerReset] Could not move the land of {}.", WildWorlds.WILDERNESS, e);
		}
	}

	private static void resetLandIfPending(XmasLegacy plugin) {
		File marker = new File(plugin.getDataFolder(), LAND_MARKER);
		if (!marker.exists() || ServerUtils.getServerType(plugin) != ServerType.WILD) return;
		try {
			resetLand(serverDir(plugin), plugin.getDataFolder(), backup(plugin));
			Files.move(marker.toPath(), new File(plugin.getDataFolder(), LAND_MARKER + ".done").toPath(), StandardCopyOption.REPLACE_EXISTING);
			log.warn("[ServerReset] The land of {} is made again from the same seed. Backup: {}", WildWorlds.WILDERNESS, backup(plugin));
		} catch (IOException e) {
			log.error("[ServerReset] Could not reset the land of {}; it is tried again on the next start.", WildWorlds.WILDERNESS, e);
		}
	}

	/** The new land gets a new id: users keep their data here, and what it says about places in the old land (WildernessReturn) no longer fits. */
	static void resetLand(File serverDir, File dataFolder, File backup) throws IOException {
		File world = new File(serverDir, WildWorlds.WILDERNESS), to = new File(backup, "worlds/" + WildWorlds.WILDERNESS);
		moveLands(serverDir, backup);
		move(new File(world, "uid.dat"), new File(to, "uid.dat"));
		for (String name : LAND_FILES) move(new File(dataFolder, name), new File(backup, "XmasLegacy/" + name));
	}

	/** ~/XmasLegacy: the folder holding main, wild, lobby and velocity. */
	public static @NotNull File networkRoot(@NotNull JavaPlugin plugin) {
		return plugin.getDataFolder().getAbsoluteFile().getParentFile().getParentFile().getParentFile();
	}

	public static void runIfPending(@NotNull XmasLegacy plugin) {
		File marker = new File(plugin.getDataFolder(), MARKER);
		if (!marker.exists()) return;
		ServerType type = ServerUtils.getServerType(plugin);
		File root = networkRoot(plugin);
		File backup = backup(plugin);
		log.warn("[ServerReset] Wiping the user data of {}. Backup: {}", type.getName(), backup);
		try {
			// The land is open by now, so it can only go on the next start: keep the marker.
			if (type == ServerType.WILD && !landMoved) throw new IOException("the land was not moved in onLoad");
			File serverDir = serverDir(plugin);
			for (World w : Bukkit.getWorlds()) moveWorldPlayerFiles(w.getWorldFolder(), new File(backup, "worlds/" + w.getName()));
			movePluginPlayerFiles(new File(serverDir, "plugins"), new File(backup, "plugins"));
			for (String name : LAND_FILES) move(new File(plugin.getDataFolder(), name), new File(backup, "XmasLegacy/" + name));
			move(new File(plugin.getDataFolder(), OLD_BAGS), new File(backup, "XmasLegacy/" + OLD_BAGS));
			move(new File(plugin.getDataFolder(), COIN_SALES), new File(backup, "XmasLegacy/" + COIN_SALES));
			wipeOpsAndWhitelist(serverDir, backup);
			wipeLuckPerms(serverDir, backup);

			if (type == ServerType.MAIN) {
				wipeLobbyFiles(new File(root, ServerType.LOBBY.getName()), new File(backup.getParentFile(), "lobby"));
				wipeDatabase(plugin, new File(backup, "db"));
			}
			try (RedisClient redis = redis(plugin)) {
				if (type == ServerType.MAIN) wipeRedis(redis, new File(backup, "redis.txt"));
				redis.srem(ServerState.RESET_PENDING, type.getName());
			}
			File done = new File(plugin.getDataFolder(), MARKER + ".done");
			Files.move(marker.toPath(), done.toPath(), StandardCopyOption.REPLACE_EXISTING);
			log.warn("[ServerReset] {} is wiped.", type.getName());
		} catch (Exception e) {
			log.error("[ServerReset] The wipe of {} failed; it runs again on the next start. Players stay out meanwhile.", type.getName(), e);
		}
	}

	// ---- files ----

	/** The End goes whole: its level.dat remembers that the dragon is dead. */
	private static void moveLands(File serverDir, File backup) throws IOException {
		for (String world : List.of(WildWorlds.WILDERNESS, NETHER)) moveLand(new File(serverDir, world), new File(backup, "worlds/" + world));
		move(new File(serverDir, END), new File(backup, "worlds/" + END));
	}

	/** Leaves only what makes the same land again: {@link #LAND_KEPT} and the world border. */
	static void moveLand(File world, File to) throws IOException {
		File[] children = world.listFiles();
		if (children == null) return;
		for (File child : children) {
			if (LAND_KEPT.contains(child.getName())) continue;
			if (!child.getName().equals("data")) {
				move(child, new File(to, child.getName()));
				continue;
			}
			File[] data = child.listFiles(f -> !f.getName().equals(LAND_BORDER));
			if (data != null) for (File f : data) move(f, new File(to, "data/" + f.getName()));
		}
	}

	private static void moveWorldPlayerFiles(File worldFolder, File to) throws IOException {
		for (String dir : WORLD_PLAYER_DIRS) moveContents(new File(worldFolder, dir), new File(to, dir));
	}

	private static void movePluginPlayerFiles(File plugins, File to) throws IOException {
		for (String dir : PLUGIN_PLAYER_DIRS) moveContents(new File(plugins, dir), new File(to, dir));
		for (String file : PLUGIN_PLAYER_FILES) move(new File(plugins, file), new File(to, file));
	}

	/** Lobby may be running: its files of offline players are safe to move, its ops and permissions are left. */
	private static void wipeLobbyFiles(File lobby, File to) throws IOException {
		File[] worlds = lobby.listFiles(f -> new File(f, "level.dat").isFile());
		if (worlds == null) return;
		for (File world : worlds) moveWorldPlayerFiles(world, new File(to, "worlds/" + world.getName()));
		movePluginPlayerFiles(new File(lobby, "plugins"), new File(to, "plugins"));
	}

	private static void moveContents(File dir, File to) throws IOException {
		File[] children = dir.listFiles();
		if (children == null || children.length == 0) return;
		Files.createDirectories(to.toPath());
		for (File child : children) Files.move(child.toPath(), new File(to, child.getName()).toPath(), StandardCopyOption.REPLACE_EXISTING);
	}

	private static void move(File file, File to) throws IOException {
		if (!file.exists()) return;
		Files.createDirectories(to.getParentFile().toPath());
		Files.move(file.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING);
	}

	private static void copy(File file, File to) throws IOException {
		if (!file.exists()) return;
		Files.createDirectories(to.getParentFile().toPath());
		Files.copy(file.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING);
	}

	// ---- ops, whitelist, permissions ----

	private static void wipeOpsAndWhitelist(File serverDir, File backup) throws IOException {
		copy(new File(serverDir, "ops.json"), new File(backup, "ops.json"));
		copy(new File(serverDir, "whitelist.json"), new File(backup, "whitelist.json"));
		Bukkit.getOperators().forEach(op -> op.setOp(false));
		Bukkit.getWhitelistedPlayers().forEach(p -> p.setWhitelisted(false));
		Bukkit.setWhitelist(true); // closed until the server opens
	}

	/** Users only: groups and their permissions stay. Owned cosmetics are user permissions, so they go too. */
	private static void wipeLuckPerms(File serverDir, File backup) throws Exception {
		if (!Bukkit.getPluginManager().isPluginEnabled("LuckPerms")) return;
		File[] storage = new File(serverDir, "plugins/LuckPerms").listFiles(f -> f.getName().endsWith(".db"));
		if (storage != null) for (File f : storage) copy(f, new File(backup, "LuckPerms/" + f.getName()));

		var users = LuckPermsProvider.get().getUserManager();
		var uuids = users.getUniqueUsers().get(30, TimeUnit.SECONDS);
		List<CompletableFuture<Void>> deletes = new ArrayList<>();
		// deletePlayerData alone only forgets the name; the nodes have to be cleared.
		for (UUID uuid : uuids)
			deletes.add(users.modifyUser(uuid, user -> user.data().clear()).thenCompose(v -> users.deletePlayerData(uuid)));
		CompletableFuture.allOf(deletes.toArray(CompletableFuture[]::new)).get(60, TimeUnit.SECONDS);
		log.warn("[ServerReset] Removed the permissions of {} LuckPerms users.", uuids.size());
	}

	// ---- database ----

	private static void wipeDatabase(XmasLegacy plugin, File to) throws SQLException, IOException {
		var config = plugin.getConfig();
		try (Connection conn = DriverManager.getConnection(config.getString("web.database.url"),
				config.getString("web.database.user"), config.getString("web.database.password"));
		     Statement st = conn.createStatement()) {
			st.execute("SET FOREIGN_KEY_CHECKS = 0"); // the advancement tables point at each other
			try {
				for (String table : USER_TABLES) wipeTable(st, "`" + table + "`", new File(to, table + ".jsonl"));
				for (String table : HUSKSYNC_TABLES)
					wipeTable(st, "`" + HUSKSYNC_SCHEMA + "`.`" + table + "`", new File(to, HUSKSYNC_SCHEMA + "." + table + ".jsonl"));
			} finally {
				st.execute("SET FOREIGN_KEY_CHECKS = 1");
			}
		}
	}

	/** Writes every row as a JSON line, then empties the table. A missing table is skipped. */
	private static void wipeTable(Statement st, String table, File to) throws SQLException, IOException {
		int rows = 0;
		try (ResultSet rs = st.executeQuery("SELECT * FROM " + table)) {
			Files.createDirectories(to.getParentFile().toPath());
			try (var out = new PrintWriter(to, StandardCharsets.UTF_8)) {
				var meta = rs.getMetaData();
				while (rs.next()) {
					var row = new JsonObject();
					for (int i = 1; i <= meta.getColumnCount(); i++) row.addProperty(meta.getColumnLabel(i), rs.getString(i));
					out.println(row);
					rows++;
				}
			}
		} catch (SQLException e) {
			if (e.getErrorCode() == 1146) { // ER_NO_SUCH_TABLE
				log.info("[ServerReset] {} does not exist, skipped.", table);
				return;
			}
			throw e;
		}
		st.execute("TRUNCATE TABLE " + table);
		log.warn("[ServerReset] Emptied {} ({} rows backed up).", table, rows);
	}

	// ---- redis ----

	private static RedisClient redis(XmasLegacy plugin) {
		String password = plugin.getConfig().getString("redis.password", "");
		var builder = RedisClient.builder().hostAndPort("localhost", 6379);
		if (password != null && !password.isEmpty()) builder.clientConfig(DefaultJedisClientConfig.builder().password(password).build());
		return builder.build();
	}

	/** Each key is written as "key, type, value" before it is deleted. */
	private static void wipeRedis(RedisClient redis, File to) throws IOException {
		Files.createDirectories(to.getParentFile().toPath());
		int count = 0;
		try (var out = new PrintWriter(to, StandardCharsets.UTF_8)) {
			for (String pattern : REDIS_PATTERNS) {
				String cursor = ScanParams.SCAN_POINTER_START;
				do {
					ScanResult<String> page = redis.scan(cursor, new ScanParams().match(pattern).count(500));
					for (String key : page.getResult()) {
						String type = redis.type(key);
						Object value = switch (type) {
							case "string" -> redis.get(key);
							case "set" -> redis.smembers(key);
							case "zset" -> redis.zrangeWithScores(key, 0, -1);
							case "hash" -> redis.hgetAll(key);
							case "list" -> redis.lrange(key, 0, -1);
							default -> "(" + type + ")";
						};
						out.println(key + "\t" + type + "\t" + value);
						redis.del(key);
						count++;
					}
					cursor = page.getCursor();
				} while (!cursor.equals(ScanParams.SCAN_POINTER_START));
			}
		}
		log.warn("[ServerReset] Deleted {} Redis keys.", count);
	}
}
