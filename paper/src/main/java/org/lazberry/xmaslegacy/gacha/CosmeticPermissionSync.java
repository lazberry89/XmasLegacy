package org.lazberry.xmaslegacy.gacha;

import lombok.extern.slf4j.Slf4j;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.event.EventSubscription;
import net.luckperms.api.event.node.NodeAddEvent;
import net.luckperms.api.event.node.NodeRemoveEvent;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.Node;
import net.luckperms.api.node.matcher.NodeMatcher;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.lazberry.xmaslegacy.JedisService;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Main and wild each have their own LuckPerms storage, so a cosmetic unlocked on one was not owned on the other, and
 * HMCCosmetics took it off there. Each server writes what its players own to Redis and adds what is missing before they join.
 * shortcut: a cosmetic taken away on one server comes back from the other, so take it away on both; a shared LuckPerms storage would end this class.
 */
@Slf4j
@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class CosmeticPermissionSync implements Listener, Initiator {
	private final XmasLegacy plugin;
	private final List<EventSubscription<?>> subscriptions = new ArrayList<>();

	@Inject
	public CosmeticPermissionSync(XmasLegacy plugin) {
		this.plugin = plugin;
	}

	/** "user:" so that the server reset deletes it too. */
	private static String key(UUID uuid) {
		return "user:" + uuid + ":cosmetics";
	}

	@Override
	public void init() {
		LuckPerms lp = LuckPermsProvider.get();
		subscriptions.add(lp.getEventBus().subscribe(plugin, NodeAddEvent.class, e -> {
			if (e.getTarget() instanceof User user && owns(e.getNode())) quietly(() -> JedisService.sadd(key(user.getUniqueId()), e.getNode().getKey()));
		}));
		subscriptions.add(lp.getEventBus().subscribe(plugin, NodeRemoveEvent.class, e -> {
			if (e.getTarget() instanceof User user && owns(e.getNode())) quietly(() -> JedisService.srem(key(user.getUniqueId()), e.getNode().getKey()));
		}));
		// Those unlocked before this class existed, or while Redis was away.
		lp.getUserManager().searchAll(NodeMatcher.keyStartsWith(CosmeticTags.permission(""))).thenAccept(found -> found.forEach((uuid, nodes) -> {
			Set<String> owned = owned(nodes);
			if (!owned.isEmpty()) JedisService.sadd(key(uuid), owned.toArray(String[]::new));
		})).exceptionally(ex -> {
			log.error("Could not share the owned cosmetics with the other servers", ex);
			return null;
		});
	}

	@Override
	public void close() {
		subscriptions.forEach(EventSubscription::close);
		subscriptions.clear();
	}

	/** Before the join: HMCCosmetics checks the permission then. */
	@EventHandler
	public void bring(AsyncPlayerPreLoginEvent e) {
		if (e.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) return;
		UUID uuid = e.getUniqueId();
		quietly(() -> {
			Set<String> shared = JedisService.smembers(key(uuid));
			if (shared.isEmpty()) return;
			var users = LuckPermsProvider.get().getUserManager();
			User user = users.loadUser(uuid).get(5, TimeUnit.SECONDS);
			Set<String> missing = missing(shared, owned(user.data().toCollection()));
			if (missing.isEmpty()) return;
			missing.forEach(node -> user.data().add(Node.builder(node).build()));
			users.saveUser(user).get(5, TimeUnit.SECONDS);
			log.info("Brought {} cosmetics of {} from the other server.", missing.size(), e.getName());
		});
	}

	static Set<String> missing(Set<String> shared, Set<String> owned) {
		Set<String> missing = new HashSet<>(shared);
		missing.removeAll(owned);
		missing.removeIf(node -> !node.startsWith(CosmeticTags.permission("")));
		return missing;
	}

	private static Set<String> owned(Collection<? extends Node> nodes) {
		Set<String> keys = new HashSet<>();
		for (Node node : nodes) if (owns(node)) keys.add(node.getKey());
		return keys;
	}

	/** Kept for good and everywhere: a trial or a ban on one server stays there. */
	private static boolean owns(Node node) {
		return node.getKey().startsWith(CosmeticTags.permission("")) && node.getValue() && !node.hasExpiry() && node.getContexts().isEmpty();
	}

	private interface Call {
		void run() throws Exception;
	}

	/** Without Redis or LuckPerms the player still gets in, with what this server knows. */
	private static void quietly(Call call) {
		try {
			call.run();
		} catch (Exception ex) {
			log.error("Could not sync owned cosmetics", ex);
		}
	}
}
