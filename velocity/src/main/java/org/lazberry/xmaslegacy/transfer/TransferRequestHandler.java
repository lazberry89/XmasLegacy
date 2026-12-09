package org.lazberry.xmaslegacy.transfer;

import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import org.lazberry.xmaslegacy.JedisService;
import org.lazberry.xmaslegacy.Velocity;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import redis.clients.jedis.JedisPubSub;

import java.util.UUID;

/** Carries out {@link ServerTransfer} requests and answers each with a {@link TransferResult}. */
@Components
public class TransferRequestHandler extends JedisPubSub implements Initiator {
	@Inject
	public TransferRequestHandler() {}

	@Override
	public void init() {
		JedisService.subscribe(this, ServerTransfer.REQUEST_CHANNEL);
	}

	@Override
	public void close() {
		JedisService.unsubscribe(this);
	}

	@Override
	public void onMessage(String channel, String message) {
		String[] parts = message.split(":", 3);
		if (parts.length < 3) return;
		String requestId = parts[0];
		Player player;
		try {
			player = Velocity.getInstance().getPlayer(UUID.fromString(parts[1])).orElse(null);
		} catch (IllegalArgumentException e) {
			// An exception escaping onMessage ends the subscription.
			Velocity.logger().warn("Ignored invalid transfer request: {}", message);
			return;
		}
		RegisteredServer server = Velocity.getInstance().getServer(parts[2]).orElse(null);
		if (player == null || server == null) {
			reply(requestId, TransferResult.NOT_FOUND);
			return;
		}
		player.createConnectionRequest(server).connect().whenComplete((result, error) ->
				reply(requestId, error == null && result.isSuccessful() ? TransferResult.SUCCESS : TransferResult.FAIL));
	}

	private static void reply(String requestId, TransferResult result) {
		try {
			JedisService.publish(ServerTransfer.RESULT_CHANNEL, requestId + ":" + result);
		} catch (Exception e) {
			Velocity.logger().warn("Could not answer transfer request {}: {}", requestId, e.getMessage());
		}
	}
}
