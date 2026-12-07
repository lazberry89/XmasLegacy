package org.lazberry.xmaslegacy.resourcepack;

import com.velocitypowered.api.event.ResultedEvent;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.player.ServerResourcePackRemoveEvent;
import com.velocitypowered.api.event.player.ServerResourcePackSendEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.player.ResourcePackInfo;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.Velocity;

import java.util.Arrays;
import java.util.HexFormat;

/**
 * Keeps a player's resource pack loaded across server switches, like LayerPack (whose packetevents build breaks
 * on Velocity 4). Velocity already answers a backend's pack push itself, without touching the client, when a pack
 * with the same SHA-1 is applied; but a backend's "remove packs" wipes that record and unloads the pack on the
 * client, so the next server's identical push is downloaded and reloaded again. Blocking those removals keeps
 * both the client's pack and Velocity's record, so same-hash packs on every server are sent once per session.
 */
@Listeners
public class PackLayerListener {

	@Subscribe(priority = Short.MIN_VALUE) // last: higher priority runs first
	public void keepPacks(ServerResourcePackRemoveEvent e) {
		if (!e.getResult().isAllowed()) return;
		Player player = e.getServerConnection().getPlayer();
		if (player.getAppliedResourcePacks().isEmpty()) return;
		// A different pack from the next server still stacks on top, so nothing needs the old one gone.
		e.setResult(ResultedEvent.GenericResult.denied());
		Velocity.logger().info("[PackLayer] Kept {}'s packs: {} asked to remove {}", player.getUsername(),
				e.getServerConnection().getServerInfo().getName(), e.getPackId() == null ? "all" : e.getPackId());
	}

	@Subscribe(priority = Short.MIN_VALUE) // last: higher priority runs first
	public void logSend(ServerResourcePackSendEvent e) {
		if (!e.getResult().isAllowed()) return;
		Player player = e.getServerConnection().getPlayer();
		byte[] hash = e.getProvidedResourcePack().getHash();
		boolean applied = hash != null && player.getAppliedResourcePacks().stream()
				.map(ResourcePackInfo::getHash)
				.anyMatch(h -> Arrays.equals(h, hash));
		// Every push is logged so pack problems can be traced from the proxy log.
		Velocity.logger().info("[PackLayer] {} -> {} pack {} ({})", e.getServerConnection().getServerInfo().getName(),
				player.getUsername(), hash == null ? "without hash" : HexFormat.of().formatHex(hash),
				applied ? "already applied, skipped by Velocity" : "sending");
	}
}
