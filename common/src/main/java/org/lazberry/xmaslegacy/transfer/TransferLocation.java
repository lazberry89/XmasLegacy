package org.lazberry.xmaslegacy.transfer;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** A spot on another server, without Bukkit types so common and the proxy can carry it. */
public record TransferLocation(@NotNull String world, double x, double y, double z, float yaw, float pitch) {
	public TransferLocation(@NotNull String world, double x, double y, double z) {
		this(world, x, y, z, 0f, 0f);
	}

	@NotNull String serialize() {
		return world + "," + x + "," + y + "," + z + "," + yaw + "," + pitch;
	}

	static @Nullable TransferLocation deserialize(@Nullable String s) {
		if (s == null) return null;
		String[] p = s.split(",");
		if (p.length != 6) return null;
		try {
			return new TransferLocation(p[0], Double.parseDouble(p[1]), Double.parseDouble(p[2]), Double.parseDouble(p[3]),
					Float.parseFloat(p[4]), Float.parseFloat(p[5]));
		} catch (NumberFormatException e) {
			return null;
		}
	}
}
