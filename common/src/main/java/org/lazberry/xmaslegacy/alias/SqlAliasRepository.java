package org.lazberry.xmaslegacy.alias;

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

/** Alias requests. Every method blocks: call it off the main thread. */
@Slf4j
@Components.Exclude(type = ServerType.LOBBY)
public class SqlAliasRepository extends DatabaseProcessor {

	@Inject
	public SqlAliasRepository(@ConfigValue(path = "web.database.url") String url,
	                          @ConfigValue(path = "web.database.user") String user,
	                          @ConfigValue(path = "web.database.password") String password) {
		super(url, user, password);
	}

	@Override
	protected void createTable() {
		// notified: the player has been told the review result (and an approved alias was put on their user)
		String sql = """
				CREATE TABLE IF NOT EXISTS alias_requests (
				    id BIGINT AUTO_INCREMENT PRIMARY KEY,
				    uuid VARCHAR(36) NOT NULL,
				    player_name VARCHAR(16) NOT NULL,
				    requested VARCHAR(32) NOT NULL,
				    approved VARCHAR(32) DEFAULT NULL,
				    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
				    reason TEXT DEFAULT NULL,
				    notified BOOLEAN NOT NULL DEFAULT FALSE,
				    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
				    reviewed_at TIMESTAMP NULL DEFAULT NULL,
				    INDEX idx_alias_uuid (uuid),
				    INDEX idx_alias_status (status)
				);
				""";
		try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
			stmt.execute(sql);
		} catch (SQLException e) {
			log.error("[Alias] Failed to create table 'alias_requests'", e);
		}
	}

	/** Files a request; a request still pending for this player is overwritten instead. @return the request id */
	@Blocking
	public synchronized long submit(@NotNull UUID uuid, @NotNull String name, @NotNull String requested) throws SQLException {
		try (Connection conn = getConnection()) {
			try (PreparedStatement ps = conn.prepareStatement(
					"SELECT id FROM alias_requests WHERE uuid = ? AND status = 'PENDING' ORDER BY id DESC LIMIT 1")) {
				ps.setString(1, uuid.toString());
				try (ResultSet rs = ps.executeQuery()) {
					if (rs.next()) {
						long id = rs.getLong(1);
						try (PreparedStatement up = conn.prepareStatement(
								"UPDATE alias_requests SET requested = ?, player_name = ?, created_at = CURRENT_TIMESTAMP WHERE id = ?")) {
							up.setString(1, requested);
							up.setString(2, name);
							up.setLong(3, id);
							up.executeUpdate();
						}
						return id;
					}
				}
			}
			try (PreparedStatement ps = conn.prepareStatement(
					"INSERT INTO alias_requests (uuid, player_name, requested) VALUES (?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
				ps.setString(1, uuid.toString());
				ps.setString(2, name);
				ps.setString(3, requested);
				ps.executeUpdate();
				try (ResultSet rs = ps.getGeneratedKeys()) {
					if (rs.next()) return rs.getLong(1);
				}
			}
		}
		throw new SQLException("No alias request id generated.");
	}

	@Blocking
	public @Nullable AliasRequest find(long id) throws SQLException {
		List<AliasRequest> list = query("SELECT * FROM alias_requests WHERE id = ?", ps -> ps.setLong(1, id));
		return list.isEmpty() ? null : list.getFirst();
	}

	/** Pending first, then the newest. */
	@Blocking
	public List<AliasRequest> recent(int limit) throws SQLException {
		return query("SELECT * FROM alias_requests ORDER BY (status = 'PENDING') DESC, id DESC LIMIT ?", ps -> ps.setInt(1, limit));
	}

	/** Reviewed requests the player has not been told about yet, oldest first. */
	@Blocking
	public List<AliasRequest> unnotified(@NotNull UUID uuid) throws SQLException {
		return query("SELECT * FROM alias_requests WHERE uuid = ? AND status <> 'PENDING' AND notified = FALSE ORDER BY id",
				ps -> ps.setString(1, uuid.toString()));
	}

	@Blocking
	public boolean hasPending(@NotNull UUID uuid) throws SQLException {
		return !query("SELECT * FROM alias_requests WHERE uuid = ? AND status = 'PENDING' LIMIT 1",
				ps -> ps.setString(1, uuid.toString())).isEmpty();
	}

	/**
	 * Whether another player already holds or waits for this alias, ignoring case.
	 * shortcut: an alias someone used before changing it stays taken; free it here if that becomes a problem.
	 */
	@Blocking
	public boolean isTaken(@NotNull String alias, @NotNull UUID except) throws SQLException {
		return !query("""
				SELECT * FROM alias_requests WHERE uuid <> ? AND (
				    (status = 'APPROVED' AND LOWER(approved) = LOWER(?)) OR (status = 'PENDING' AND LOWER(requested) = LOWER(?))
				) LIMIT 1""", ps -> {
			ps.setString(1, except.toString());
			ps.setString(2, alias);
			ps.setString(3, alias);
		}).isEmpty();
	}

	/** @return false when the request was no longer pending (someone reviewed it first) */
	@Blocking
	public synchronized boolean review(long id, @NotNull AliasStatus status, @Nullable String approved, @Nullable String reason) throws SQLException {
		try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement("""
				UPDATE alias_requests SET status = ?, approved = ?, reason = ?, notified = FALSE, reviewed_at = CURRENT_TIMESTAMP
				WHERE id = ? AND status = 'PENDING'""")) {
			ps.setString(1, status.name());
			ps.setString(2, approved);
			ps.setString(3, reason);
			ps.setLong(4, id);
			return ps.executeUpdate() == 1;
		}
	}

	@Blocking
	public void markNotified(long id) throws SQLException {
		try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(
				"UPDATE alias_requests SET notified = TRUE WHERE id = ?")) {
			ps.setLong(1, id);
			ps.executeUpdate();
		}
	}

	private interface Binder {
		void bind(PreparedStatement ps) throws SQLException;
	}

	private List<AliasRequest> query(String sql, Binder binder) throws SQLException {
		List<AliasRequest> list = new ArrayList<>();
		try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
			binder.bind(ps);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					list.add(new AliasRequest(rs.getLong("id"), UUID.fromString(rs.getString("uuid")),
							rs.getString("player_name"), rs.getString("requested"), rs.getString("approved"),
							AliasStatus.valueOf(rs.getString("status")), rs.getString("reason")));
				}
			}
		}
		return list;
	}
}
