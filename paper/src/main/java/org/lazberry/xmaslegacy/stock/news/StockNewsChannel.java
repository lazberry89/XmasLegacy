package org.lazberry.xmaslegacy.stock.news;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.lazberry.xmaslegacy.JedisService;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import redis.clients.jedis.JedisPubSub;

/** Shows stock news on every server; only the main server has the market itself. */
@Components.Include(type = ServerType.GLOBAL)
public class StockNewsChannel extends JedisPubSub implements Initiator {
	private static final String CHANNEL = "stock:news";

	private final XmasLegacy plugin;

	@Inject
	public StockNewsChannel(XmasLegacy plugin) {
		this.plugin = plugin;
	}

	/** Blocking. */
	public static void announce(String headline) {
		JedisService.publish(CHANNEL, headline);
	}

	@Override
	public void init() {
		JedisService.subscribe(this, CHANNEL);
	}

	@Override
	public void close() {
		JedisService.unsubscribe(this);
	}

	@Override
	public void onMessage(String channel, String message) {
		if (!CHANNEL.equals(channel) || !plugin.isEnabled()) return;
		Bukkit.getScheduler().runTask(plugin, () -> Bukkit.broadcast(
				ColorUtils.chat("&#FF4545[&#F86E31속&#F1971D보&#EAC009] ").append(Component.text(message, NamedTextColor.WHITE))));
	}
}
