package org.lazberry.xmaslegacy.backup;

import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.Blocking;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.DatabaseProcessor;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.ConfigValue;
import org.lazberry.xmaslegacy.framework.annotation.Inject;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Every method blocks: call it off the main thread. */
@Slf4j
@Components.Exclude(type = ServerType.LOBBY)
public class SqlSnapshotRepository extends DatabaseProcessor {
	private static final String COLUMNS = "id, uuid, name, server, cause, created_at, summary, pending";

	@Inject
	public SqlSnapshotRepository(@ConfigValue(path = "web.database.url") String url,
	                             @ConfigValue(path = "web.database.user") String user,
	                             @ConfigValue(path = "web.database.password") String password) {
		super(url, user, password);
	}

	@Override
	protected void createTable() {
		String sql = """
				CREATE TABLE IF NOT EXISTS player_snapshots (
				    id BIGINT AUTO_INCREMENT PRIMARY KEY,
				    uuid VARCHAR(36) NOT NULL,
				    name VARCHAR(32) NOT NULL,
				    server VARCHAR(16) NOT NULL,
				    cause VARCHAR(16) NOT NULL,
				    created_at BIGINT NOT NULL,
				    summary VARCHAR(100) NOT NULL,
				    pending VARCHAR(64) DEFAULT NULL,
				    data MEDIUMBLOB NOT NULL,
				    INDEX idx_snapshot_player (uuid, created_at),
				    INDEX idx_snapshot_name (name),
				    INDEX idx_snapshot_time (created_at)
				) DEFAULT CHARSET = utf8mb4
				""";
		try (Connection conn = getConnection(); Statement st = conn.createStatement()) {
			st.execute(sql);
		} catch (SQLException e) {
			log.error("[Snapshot] Failed to create table 'player_snapshots'", e);
		}
	}

	/** id and pending of {@code s} are not used. */
	@Blocking
	public void save(@NotNull Snapshot s, @NotNull SnapshotData data) throws SQLException {
		update("INSERT INTO player_snapshots (uuid, name, server, cause, created_at, summary, data) VALUES (?, ?, ?, ?, ?, ?, ?)",
				s.uuid().toString(), s.name(), s.server(), s.cause(), s.time(), s.summary(), data.pack());
	}

	@Blocking
	public @Nullable SnapshotData load(long id) throws SQLException {
		try (Connection conn = getConnection();
		     PreparedStatement ps = conn.prepareStatement("SELECT data FROM player_snapshots WHERE id = ?")) {
			ps.setLong(1, id);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() ? SnapshotData.unpack(rs.getBytes(1)) : null;
			}
		}
	}

	/** Whoever was last seen under this name. */
	@Blocking
	public @Nullable Snapshot latestByName(@NotNull String name) throws SQLException {
		return first(query("WHERE name = ? ORDER BY created_at DESC LIMIT 1", name));
	}

	/** Newest first, nothing after {@code until}. */
	@Blocking
	public @NotNull List<Snapshot> list(@NotNull UUID uuid, long until, int limit, int offset) throws SQLException {
		return query("WHERE uuid = ? AND created_at <= ? ORDER BY created_at DESC, id DESC LIMIT " + limit + " OFFSET " + offset,
				uuid.toString(), until);
	}

	/** At most one snapshot per player waits: a newer choice replaces the older one. Null takes it back. */
	@Blocking
	public void setPending(@NotNull Snapshot s, @Nullable String pending) throws SQLException {
		update("UPDATE player_snapshots SET pending = CASE WHEN id = ? THEN ? ELSE NULL END WHERE uuid = ? AND (id = ? OR pending IS NOT NULL)",
				s.id(), pending, s.uuid().toString(), s.id());
	}

	/** Takes the waiting snapshot; only one caller gets it. */
	@Blocking
	public @Nullable Snapshot claimPending(@NotNull UUID uuid) throws SQLException {
		Snapshot s = first(query("WHERE uuid = ? AND pending IS NOT NULL LIMIT 1", uuid.toString()));
		if (s == null) return null;
		return update("UPDATE player_snapshots SET pending = NULL WHERE id = ? AND pending IS NOT NULL", s.id()) == 1 ? s : null;
	}

	/** Snapshots waiting to be restored stay. */
	@Blocking
	public int deleteBefore(long time) throws SQLException {
		return update("DELETE FROM player_snapshots WHERE created_at < ? AND pending IS NULL", time);
	}

	private static Snapshot first(List<Snapshot> found) {
		return found.isEmpty() ? null : found.getFirst();
	}

	private int update(String sql, Object... values) throws SQLException {
		try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
			for (int i = 0; i < values.length; i++) ps.setObject(i + 1, values[i]);
			return ps.executeUpdate();
		}
	}

	private List<Snapshot> query(String where, Object... values) throws SQLException {
		try (Connection conn = getConnection();
		     PreparedStatement ps = conn.prepareStatement("SELECT " + COLUMNS + " FROM player_snapshots " + where)) {
			for (int i = 0; i < values.length; i++) ps.setObject(i + 1, values[i]);
			List<Snapshot> found = new ArrayList<>();
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) found.add(new Snapshot(rs.getLong(1), UUID.fromString(rs.getString(2)), rs.getString(3),
						rs.getString(4), rs.getString(5), rs.getLong(6), rs.getString(7), rs.getString(8)));
			}
			return found;
		}
	}
}
