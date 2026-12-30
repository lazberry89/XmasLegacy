package org.lazberry.xmaslegacy.open;

import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.framework.ServerType;

/**
 * Redis keys and messages shared by paper and the proxy for the server opening and the server reset.
 * <ul>
 *   <li>{@link #OPEN}: "1" once the server is open; missing means closed (only ops and whitelisted players get in).</li>
 *   <li>{@link #access}: per server, the UUIDs that server lets in while closed (its ops and whitelist).</li>
 *   <li>{@link #RESET_PENDING}: servers that still have to wipe their data on their next start.</li>
 * </ul>
 * Everything here lives under {@code network:}, which the server reset never deletes.
 */
public final class ServerState {
	public static final String OPEN = "network:open";
	public static final String RESET_PENDING = "network:reset:pending";
	public static final String CHANNEL = "xmas:server-state";

	public static final String MSG_OPEN = "OPEN";
	public static final String MSG_CLOSE = "CLOSE";
	public static final String MSG_RESET = "RESET";
	/** Only wild stops, to make its land again on the next start. */
	public static final String MSG_LAND_RESET = "LAND_RESET";

	private ServerState() {}

	public static @NotNull String access(@NotNull ServerType server) {
		return access(server.getName());
	}

	public static @NotNull String access(@NotNull String serverName) {
		return "network:access:" + serverName.toLowerCase();
	}
}
