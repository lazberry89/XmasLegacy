package org.lazberry.xmaslegacy.party;

import de.maxhenkel.voicechat.api.BukkitVoicechatService;
import de.maxhenkel.voicechat.api.Group;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.permissions.PermissionDefault;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;

import java.util.List;
import java.util.UUID;

/** Each party talks in its own Simple Voice Chat group (group id = party id) on this server. */
@Slf4j
@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class PartyVoiceChat implements Listener {
	private final PartyManager partyManager;
	// Voice chat types stay in Hook, so this class still loads where the voicechat plugin is missing.
	private final @Nullable Hook hook;

	@Inject
	public PartyVoiceChat(PartyManager partyManager, XmasLegacy plugin) {
		this.partyManager = partyManager;
		this.hook = Bukkit.getPluginManager().isPluginEnabled("voicechat") ? new Hook(plugin) : null;
		if (hook == null) return;
		partyManager.addOnPartyChange(hook::sync);
		// Expelled from another server: nothing here hears of it, and they would go on listening to the party.
		Bukkit.getScheduler().runTaskTimer(plugin, () -> Bukkit.getOnlinePlayers().stream().map(Player::getUniqueId)
				.filter(uuid -> !partyManager.isInParty(uuid)).forEach(uuid -> hook.sync(uuid, null)), 100, 100);
	}

	// MONITOR: voice chat makes the player's connection in its own join handler first.
	@EventHandler(priority = EventPriority.MONITOR)
	public void onJoin(PlayerJoinEvent e) {
		if (hook == null) return;
		UUID uuid = e.getPlayer().getUniqueId();
		Party party = partyManager.getParty(uuid);
		hook.sync(uuid, party == null ? null : party.getPartyID());
	}

	private static final class Hook implements VoicechatPlugin {
		private static final String GROUP_NAME = "파티";
		private @Nullable VoicechatServerApi api;

		Hook(XmasLegacy plugin) {
			// Voice chat's plugin.yml names these without a default, which means ops only, and LuckPerms goes by that.
			for (String name : List.of("voicechat.listen", "voicechat.speak", "voicechat.groups")) {
				var permission = Bukkit.getPluginManager().getPermission(name);
				if (permission != null) permission.setDefault(PermissionDefault.TRUE);
			}
			BukkitVoicechatService service = plugin.getServer().getServicesManager().load(BukkitVoicechatService.class);
			if (service != null) service.registerPlugin(this);
		}

		@Override
		public String getPluginId() {
			return "xmaslegacy";
		}

		@Override
		public void registerEvents(EventRegistration registration) {
			registration.registerEvent(VoicechatServerStartedEvent.class, e -> api = e.getVoicechat());
		}

		/** Puts the player in their party's group, or takes them out of a party group when partyId is null. */
		void sync(UUID uuid, @Nullable UUID partyId) {
			// Runs in the middle of saving a party, so a voice chat failure must not leave the party half saved.
			try {
				move(uuid, partyId);
			} catch (RuntimeException e) {
				log.error("[Party] Voice chat group of {} was not updated", uuid, e);
			}
		}

		private void move(UUID uuid, @Nullable UUID partyId) {
			if (api == null) return;
			var connection = api.getConnectionOf(uuid);
			if (connection == null) return; // not on this server
			Group current = connection.getGroup();

			if (partyId == null) {
				// Only party groups: a group the player joined by hand is theirs to leave.
				if (current != null && GROUP_NAME.equals(current.getName()) && current.isHidden()) connection.setGroup(null);
				return;
			}
			if (current != null && current.getId().equals(partyId)) return;

			// Not api.getGroup(id): for a missing group it returns an empty shell instead of null, and that throws later.
			Group group = api.getGroups().stream().filter(g -> partyId.equals(g.getId())).findFirst().orElse(null);
			if (group == null) {
				// Not persistent: voice chat removes it once the last member leaves.
				group = api.groupBuilder().setId(partyId).setName(GROUP_NAME).setHidden(true).setPersistent(false).build();
			}
			connection.setGroup(group);
		}
	}
}
