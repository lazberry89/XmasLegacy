package org.lazberry.xmaslegacy.alias;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.event.PacketListener;
import com.github.retrooper.packetevents.event.PacketListenerCommon;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes;
import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.util.Vector3d;
import com.github.retrooper.packetevents.util.Vector3f;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.user.UserManager;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Shows each player's alias above their head with a client-side TextDisplay riding them, and the alias in the tab list.
 * The display never exists on the server, so it cannot block teleports the way a real passenger does: it is spawned
 * for a viewer right after that viewer is sent the player, and destroyed with them.
 * Vanilla nametags are hidden by TAB (invisible-nametags) where TAB runs, else by a client-side team sent here.
 */
@Components.Exclude(type = ServerType.LOBBY)
public class AliasNameTags implements Initiator, Listener {
	private static final float HEIGHT = 0.3f; // above the rider seat on the head, about where the vanilla tag sits
	private static final String HIDE_TEAM = "xl_alias_hide";
	private static final byte SEE_THROUGH = 0x02;
	private static final int VANILLA_BACKGROUND = 0x40000000;

	private final UserManager um;
	/** By the player's entity id, which is what the packets carry. */
	private final Map<Integer, Tag> tags = new ConcurrentHashMap<>();
	private final boolean tabHidesNametags = Bukkit.getPluginManager().getPlugin("TAB") != null;
	private PacketListenerCommon packets;
	private BukkitTask poll;
	private Object placeholder;

	private static final class Tag {
		final int id = Bukkit.getUnsafe().nextEntityId();
		final UUID uuid = UUID.randomUUID();
		volatile String state = "";
		volatile List<EntityData<?>> meta = List.of();
		/** Passengers the server last sent for the player (other plugins' riders), so ours is added instead of replacing them. */
		volatile int[] riders = new int[0];
	}

	@Inject
	public AliasNameTags(UserManager um) {
		this.um = um;
	}

	@Override
	public void init() {
		if (!Bukkit.getPluginManager().isPluginEnabled("packetevents")) return;
		packets = PacketEvents.getAPI().getEventManager().registerListener(new Interceptor(), PacketListenerPriority.NORMAL);
		Bukkit.getPluginManager().registerEvents(this, XmasLegacy.getInstance());
		Bukkit.getOnlinePlayers().forEach(this::add); // plugin reload: displays appear as players are re-sent
		poll = Bukkit.getScheduler().runTaskTimer(XmasLegacy.getInstance(), this::refresh, 1L, 2L);
		if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
			AliasPlaceholder expansion = new AliasPlaceholder(um);
			expansion.register();
			placeholder = expansion;
		}
	}

	@Override
	public void close() {
		if (packets == null) return;
		PacketEvents.getAPI().getEventManager().unregisterListener(packets);
		HandlerList.unregisterAll(this);
		if (poll != null) poll.cancel();
		if (placeholder instanceof AliasPlaceholder expansion) expansion.unregister();
		int[] ids = tags.values().stream().mapToInt(t -> t.id).toArray();
		if (ids.length > 0) Bukkit.getOnlinePlayers().forEach(v -> send(v, new WrapperPlayServerDestroyEntities(ids)));
		tags.clear();
	}

	@EventHandler
	public void onJoin(PlayerJoinEvent e) {
		Player p = e.getPlayer();
		add(p);
		if (tabHidesNametags) return;
		// Next tick, once the client is fully in play: the joiner gets the team with everyone, the rest get the joiner.
		Bukkit.getScheduler().runTask(XmasLegacy.getInstance(), () -> {
			if (!p.isOnline()) return;
			List<String> names = Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
			send(p, new WrapperPlayServerTeams(HIDE_TEAM, WrapperPlayServerTeams.TeamMode.CREATE, hideTeamInfo(), names));
			var joined = new WrapperPlayServerTeams(HIDE_TEAM, WrapperPlayServerTeams.TeamMode.ADD_ENTITIES,
					(WrapperPlayServerTeams.ScoreBoardTeamInfo) null, List.of(p.getName()));
			Bukkit.getOnlinePlayers().stream().filter(v -> v != p).forEach(v -> send(v, joined));
		});
	}

	@EventHandler
	public void onQuit(PlayerQuitEvent e) {
		int entityId = e.getPlayer().getEntityId();
		// Later, so the destroy packets sent for the leaving player still find the tag and take the display with them.
		Bukkit.getScheduler().runTaskLater(XmasLegacy.getInstance(), () -> tags.remove(entityId), 40L);
	}

	private void add(@NotNull Player p) {
		Tag tag = new Tag();
		tags.put(p.getEntityId(), tag);
		update(p, tag);
	}

	/** Picks up alias changes, sneaking and invisibility, and resends the text to everyone who sees the player. */
	private void refresh() {
		for (Player p : Bukkit.getOnlinePlayers()) {
			Tag tag = tags.get(p.getEntityId());
			if (tag == null || !update(p, tag)) continue;
			var packet = new WrapperPlayServerEntityMetadata(tag.id, tag.meta);
			p.getTrackedBy().forEach(v -> send(v, packet));
		}
	}

	/** @return whether anything changed */
	private boolean update(@NotNull Player p, @NotNull Tag tag) {
		var user = um.getUser(p.getUniqueId());
		String name = user != null ? user.getDisplayName() : p.getName();
		boolean hidden = p.isInvisible() || p.hasPotionEffect(PotionEffectType.INVISIBILITY) || p.getGameMode() == GameMode.SPECTATOR;
		boolean sneaking = p.isSneaking();
		String state = name + '\n' + hidden + sneaking;
		if (state.equals(tag.state)) return false;
		boolean renamed = !tag.state.startsWith(name + '\n');
		tag.state = state;
		tag.meta = List.of(
				new EntityData<>(11, EntityDataTypes.VECTOR3F, new Vector3f(0f, HEIGHT, 0f)),         // translation
				new EntityData<>(15, EntityDataTypes.BYTE, (byte) 3),                                // billboard: center
				new EntityData<>(23, EntityDataTypes.ADV_COMPONENT, hidden ? Component.empty() : Component.text(name, NamedTextColor.WHITE)),
				new EntityData<>(25, EntityDataTypes.INT, hidden ? 0 : VANILLA_BACKGROUND),          // background
				new EntityData<>(27, EntityDataTypes.BYTE, sneaking ? (byte) 0 : SEE_THROUGH));      // like vanilla: sneaking hides it behind walls
		if (renamed && !tabHidesNametags) p.playerListName(Component.text(name)); // TAB servers use %xmaslegacy_name%
		return true;
	}

	private static WrapperPlayServerTeams.ScoreBoardTeamInfo hideTeamInfo() {
		return new WrapperPlayServerTeams.ScoreBoardTeamInfo(Component.empty(), Component.empty(), Component.empty(),
				WrapperPlayServerTeams.NameTagVisibility.NEVER, WrapperPlayServerTeams.CollisionRule.ALWAYS,
				NamedTextColor.WHITE, WrapperPlayServerTeams.OptionData.NONE);
	}

	private static void send(@NotNull Player viewer, @NotNull PacketWrapper<?> packet) {
		PacketEvents.getAPI().getPlayerManager().sendPacket(viewer, packet);
	}

	private final class Interceptor implements PacketListener {
		@Override
		public void onPacketSend(PacketSendEvent e) {
			if (e.getPacketType() == PacketType.Play.Server.SPAWN_ENTITY) {
				var spawn = new WrapperPlayServerSpawnEntity(e);
				Tag tag = tags.get(spawn.getEntityId());
				if (tag == null) return;
				User viewer = e.getUser();
				Vector3d at = spawn.getPosition();
				int owner = spawn.getEntityId();
				e.getTasksAfterSend().add(() -> {
					viewer.sendPacket(new WrapperPlayServerSpawnEntity(tag.id, Optional.of(tag.uuid), EntityTypes.TEXT_DISPLAY,
							at, 0f, 0f, 0f, 0, Optional.empty()));
					viewer.sendPacket(new WrapperPlayServerEntityMetadata(tag.id, tag.meta));
					viewer.sendPacket(new WrapperPlayServerSetPassengers(owner, withTag(tag.riders, tag.id)));
				});
			} else if (e.getPacketType() == PacketType.Play.Server.DESTROY_ENTITIES) {
				int[] gone = Arrays.stream(new WrapperPlayServerDestroyEntities(e).getEntityIds())
						.map(id -> { Tag t = tags.get(id); return t == null ? -1 : t.id; })
						.filter(id -> id != -1).toArray();
				if (gone.length == 0) return;
				User viewer = e.getUser();
				e.getTasksAfterSend().add(() -> viewer.sendPacket(new WrapperPlayServerDestroyEntities(gone)));
			} else if (e.getPacketType() == PacketType.Play.Server.SET_PASSENGERS) {
				var riders = new WrapperPlayServerSetPassengers(e);
				Tag tag = tags.get(riders.getEntityId());
				if (tag == null || Arrays.stream(riders.getPassengers()).anyMatch(id -> id == tag.id)) return; // ours already
				tag.riders = riders.getPassengers();
				riders.setPassengers(withTag(tag.riders, tag.id));
				e.markForReEncode(true);
			}
		}
	}

	private static int[] withTag(int[] riders, int tagId) {
		int[] all = Arrays.copyOf(riders, riders.length + 1);
		all[riders.length] = tagId;
		return all;
	}
}
