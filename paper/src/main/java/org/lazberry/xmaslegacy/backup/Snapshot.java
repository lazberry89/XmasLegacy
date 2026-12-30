package org.lazberry.xmaslegacy.backup;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * One saved state of a player, without its contents ({@link SnapshotData}).
 * @param pending what waits to be restored from it ("ALL:admin name"), or null
 */
public record Snapshot(long id, @NotNull UUID uuid, @NotNull String name, @NotNull String server, @NotNull String cause,
                       long time, @NotNull String summary, @Nullable String pending) {
	static final ZoneId KST = ZoneId.of("Asia/Seoul");
	private static final DateTimeFormatter SHOWN = DateTimeFormatter.ofPattern("M월 d일 HH:mm");

	public enum Part {
		ITEMS("아이템"), USER("유저 정보"), ALL("전부");

		final String label;

		Part(String label) {
			this.label = label;
		}
	}

	public @NotNull String when() {
		return Instant.ofEpochMilli(time).atZone(KST).format(SHOWN);
	}

	/**
	 * The last millisecond of what the admin typed: "12-24" is that whole day, "16" that hour, "16:30" that minute.
	 * Without a year it is the last such day that is not in the future.
	 * @throws IllegalArgumentException when it is not a date or time
	 */
	static long until(@NotNull String date, @Nullable String time, @NotNull LocalDate today) {
		try {
			String[] d = date.split("[-./]");
			if (d.length != 2 && d.length != 3) throw new IllegalArgumentException(date);
			int month = Integer.parseInt(d[d.length - 2]), day = Integer.parseInt(d[d.length - 1]);
			LocalDate on = LocalDate.of(d.length == 3 ? Integer.parseInt(d[0]) : today.getYear(), month, day);
			if (d.length == 2 && on.isAfter(today)) on = on.minusYears(1);

			LocalDateTime end;
			if (time == null) end = on.plusDays(1).atStartOfDay();
			else {
				String[] t = time.replace("시", "").split(":");
				if (t.length > 2) throw new IllegalArgumentException(time);
				var from = on.atTime(Integer.parseInt(t[0]), t.length == 2 ? Integer.parseInt(t[1]) : 0);
				end = t.length == 2 ? from.plusMinutes(1) : from.plusHours(1);
			}
			return end.atZone(KST).toInstant().toEpochMilli() - 1;
		} catch (DateTimeException e) {
			throw new IllegalArgumentException(e);
		}
	}
}
