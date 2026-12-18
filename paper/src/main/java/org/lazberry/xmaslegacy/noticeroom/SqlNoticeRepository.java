package org.lazberry.xmaslegacy.noticeroom;

import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.ConfigValue;
import org.lazberry.xmaslegacy.framework.annotation.Inject;

import java.sql.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/** Notices in MySQL. Deleting only flags a row, so an id is never given out twice. Sentences are kept one per line. */
@Slf4j
@Components.Include(type = ServerType.MAIN)
public class SqlNoticeRepository {
	private final String url;
	private final String user;
	private final String password;

	public record Notice(long id, @NotNull List<String> lines, @NotNull Timestamp createdAt, boolean deleted) {}

	@Inject
	public SqlNoticeRepository(@ConfigValue(path = "web.database.url") String url,
	                           @ConfigValue(path = "web.database.user") String user,
	                           @ConfigValue(path = "web.database.password") String password) {
		this.url = url;
		this.user = user;
		this.password = password;
		createTable();
	}

	private Connection getConnection() throws SQLException {
		return DriverManager.getConnection(url, user, password);
	}

	private void createTable() {
		String sql = """
				CREATE TABLE IF NOT EXISTS notices (
				    id BIGINT AUTO_INCREMENT PRIMARY KEY,
				    content TEXT NOT NULL, -- one sentence per line; LINES is a reserved word
				    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
				    deleted BOOLEAN NOT NULL DEFAULT FALSE
				)""";
		try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
			stmt.execute(sql);
		} catch (SQLException e) {
			log.error("[NoticeRoom] Failed to create table 'notices'", e);
		}
	}

	/** Every notice, deleted ones included, oldest first. */
	public CompletableFuture<List<Notice>> loadAll() {
		return CompletableFuture.supplyAsync(() -> {
			var list = new ArrayList<Notice>();
			try (Connection conn = getConnection();
			     PreparedStatement ps = conn.prepareStatement("SELECT id, content, created_at, deleted FROM notices ORDER BY id");
			     ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					list.add(new Notice(rs.getLong(1), Arrays.asList(rs.getString(2).split("\n")),
							rs.getTimestamp(3), rs.getBoolean(4)));
				}
			} catch (SQLException e) {
				throw new CompletionException(e);
			}
			return list;
		});
	}

	public CompletableFuture<Notice> insert(@NotNull List<String> lines) {
		return CompletableFuture.supplyAsync(() -> {
			try (Connection conn = getConnection();
			     PreparedStatement ps = conn.prepareStatement("INSERT INTO notices (content) VALUES (?)", Statement.RETURN_GENERATED_KEYS)) {
				ps.setString(1, String.join("\n", lines));
				ps.executeUpdate();
				try (ResultSet rs = ps.getGeneratedKeys()) {
					if (rs.next()) return new Notice(rs.getLong(1), List.copyOf(lines), new Timestamp(System.currentTimeMillis()), false);
				}
			} catch (SQLException e) {
				throw new CompletionException(e);
			}
			throw new IllegalStateException("No notice id generated.");
		});
	}

	public CompletableFuture<Boolean> delete(long id) {
		return CompletableFuture.supplyAsync(() -> {
			try (Connection conn = getConnection();
			     PreparedStatement ps = conn.prepareStatement("UPDATE notices SET deleted = TRUE WHERE id = ? AND deleted = FALSE")) {
				ps.setLong(1, id);
				return ps.executeUpdate() > 0;
			} catch (SQLException e) {
				throw new CompletionException(e);
			}
		});
	}
}
