package org.lazberry.xmaslegacy.noticeroom;

import com.destroystokyo.paper.profile.PlayerProfile;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import lombok.extern.slf4j.Slf4j;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.join.PlayerDataReadyBridge;
import org.lazberry.xmaslegacy.location.DestinationType;
import org.lazberry.xmaslegacy.location.MainSpawnManager;
import org.lazberry.xmaslegacy.location.SpawnRepository;
import org.lazberry.xmaslegacy.noticeroom.SqlNoticeRepository.Notice;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.FloodgateUtils;
import org.lazberry.xmaslegacy.utils.KeyUtils;
import org.lazberry.xmaslegacy.utils.KoreanTypewriter;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * One room on main where a mannequin talks a player through the server, one typed sentence at a time.
 * New players hear the intro after agreeing to the terms; everyone else hears notices they have not heard yet.
 * Players in the room cannot see each other, and each one's sentence is a display only they can see.
 * A player's place in the notices is their {@link #seen} key: missing means they have not finished the intro.
 */
@Slf4j
@Components.Include(type = ServerType.MAIN)
public class NoticeRoomManager implements Initiator {
	/** Resource pack must be in before the room, or the mannequin and text look broken. */
	private static final long PACK_WAIT_TICKS = 200;
	/** Gives the arrival effect of {@link MainSpawnManager#joinEffect} time to end. */
	private static final long AFTER_JOIN_TICKS = 70;
	/** A finished sentence stays about half as long as it took to type, and never less than this. */
	private static final int MIN_PAUSE_TICKS = 20;
	private static final double PAUSE_FACTOR = 0.6;
	private static final double HEAD_HEIGHT = 1.6;

	private static final List<String> DEFAULT_INTRO = List.of(
			"크리아에 온 걸 환영해요!",
			"이곳은 반야생 서버예요. 경제월드인 메인 서버와 야생 서버로 나뉘어 있어요.",
			"돈은 야생에서도, 경제월드에서도 벌 수 있어요.",
			"번 돈으로 꾸미기 아이템을 사거나, 주식에 투자하거나, 무기 스킨을 맞추거나, 장비를 강화할 수 있어요.",
			"주요 시설 사이는 월드리퍼라는 아이템으로 이동해요.",
			"단, 월드리퍼는 한 번이라도 직접 가 본 시설만 활성화돼요.",
			"그러니 처음에는 직접 걸어서 시설을 하나씩 방문해 두세요.",
			"그리고 가장 중요한 것! 마을의 NPC와는 무조건 대화해 보세요.",
			"NPC들이 이 세계에서 살아가는 데 꼭 필요한 정보와 물건을 줄 거예요.",
			"야생에는 안개가 짙게 깔린 얼어붙은 땅이 있어요. 그 안에서는 한기 수치가 줄어들어요.",
			"한기 수치가 0이 되면 얼어 죽을 수 있으니, 안개 밖으로 나오거나 태양초 빵을 드세요.",
			"이제 마을로 보내 드릴게요. 즐거운 시간 보내세요!");

	private final XmasLegacy plugin;
	private final UserManager um;
	private final SqlNoticeRepository repo;
	private final SpawnRepository spawns;
	private final PlayerDataReadyBridge ready;
	private final File file;
	private final NamespacedKey seen = KeyUtils.get("notice_seen");

	private @Nullable Location seat, npcAt;
	private String npcName = "&6&l크리아 안내자";
	private String skinName = "Lazberry89";
	private String signText = "&e&l웅크리기(Shift)&f: 다음 문장";
	private List<String> intro = DEFAULT_INTRO;

	/** Not deleted, oldest first. */
	private final List<Notice> notices = new CopyOnWriteArrayList<>();
	/** Highest id ever given, deleted ones included: finishing the intro marks everything up to it as heard. */
	private volatile long maxId;

	private final Map<UUID, Session> sessions = new HashMap<>();
	private final Set<UUID> waitingForPack = new HashSet<>();
	private @Nullable Mannequin npc;
	private volatile @Nullable PlayerProfile skin;
	private @Nullable BukkitTask task;

	private static final class Session {
		final Player player;
		final List<String> lines;
		final Runnable onFinish;
		final TextDisplay display;
		int line = -1;
		List<String> steps = List.of();
		int step, waited, pause;

		Session(Player player, List<String> lines, Runnable onFinish, TextDisplay display) {
			this.player = player;
			this.lines = lines;
			this.onFinish = onFinish;
			this.display = display;
		}
	}

	@Inject
	public NoticeRoomManager(XmasLegacy plugin, UserManager um, SqlNoticeRepository repo, SpawnRepository spawns,
	                         PlayerDataReadyBridge ready) {
		this.plugin = plugin;
		this.um = um;
		this.repo = repo;
		this.spawns = spawns;
		this.ready = ready;
		this.file = new File(plugin.getDataFolder(), "notice_room.yml");
	}

	@Override
	public void init() {
		load();
		buildFromMarker();
		repo.loadAll().whenComplete((all, ex) -> {
			if (ex != null) {
				log.error("[NoticeRoom] Failed to load notices.", ex);
				return;
			}
			for (Notice n : all) {
				maxId = Math.max(maxId, n.id());
				if (!n.deleted()) notices.add(n);
			}
			log.info("[NoticeRoom] Loaded {} notices.", notices.size());
		});
		Bukkit.getScheduler().runTaskAsynchronously(plugin, this::resolveSkin);
		task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1L, 1L);
		if (seat == null || npcAt == null) log.warn("[NoticeRoom] Room is not set up yet: /공지방 자리, /공지방 npc");
	}

	@Override
	public void close() {
		if (task != null) task.cancel();
		for (Session s : List.copyOf(sessions.values())) finish(s, false);
		if (npc != null) npc.remove();
	}

	// ---- settings ----

	private void load() {
		if (!file.exists()) {
			save();
			return;
		}
		var config = YamlConfiguration.loadConfiguration(file);
		seat = config.getLocation("seat");
		npcAt = config.getLocation("npc");
		npcName = config.getString("npc-name", npcName);
		skinName = config.getString("skin", skinName);
		signText = config.getString("sign-text", signText);
		var lines = config.getStringList("intro");
		if (!lines.isEmpty()) intro = lines;
	}

	private void save() {
		var config = new YamlConfiguration();
		config.set("seat", seat);
		config.set("npc", npcAt);
		config.set("npc-name", npcName);
		config.set("skin", skinName);
		config.set("sign-text", signText);
		config.set("intro", intro);
		try {
			config.save(file);
		} catch (IOException e) {
			log.error("[NoticeRoom] Failed to save notice_room.yml", e);
		}
	}

	void setSeat(@NotNull Location at) {
		seat = at.toBlockLocation().add(0.5, 0, 0.5);
		save();
	}

	void setNpc(@NotNull Location at) {
		npcAt = at.toBlockLocation().add(0.5, 0, 0.5);
		npcAt.setYaw(at.getYaw());
		save();
		if (npc != null) npc.remove();
		npc = null;
		ensureEntities();
	}

	/**
	 * A small lit spruce room around {@code center}, the middle of the floor, with seat and mannequin placed:
	 * 7 wide and 9 long inside, the player at one end facing the mannequin at the other.
	 */
	void buildRoom(@NotNull Location center) {
		World w = center.getWorld();
		int cx = center.getBlockX(), cy = center.getBlockY(), cz = center.getBlockZ();
		// Fill where an older, longer room may stand, so none of it is left behind the new walls.
		for (int x = -4; x <= 4; x++)
			for (int y = -1; y <= 4; y++)
				for (int z = -6; z <= 6; z++) w.getBlockAt(cx + x, cy + y, cz + z).setType(Material.DEEPSLATE, false);
		// Short room: the guide stands 3 blocks in front of the seat.
		for (int x = -4; x <= 4; x++) {
			for (int y = -1; y <= 4; y++) {
				for (int z = -3; z <= 3; z++) {
					boolean wallX = Math.abs(x) == 4, wallZ = Math.abs(z) == 3;
					Material m;
					if (!wallX && !wallZ && y != -1 && y != 4) m = Material.AIR;
					else if (y == -1) m = Material.SPRUCE_PLANKS;
					else if (y == 4) m = x % 3 == 0 && z % 2 == 0 ? Material.SHROOMLIGHT : Material.SPRUCE_PLANKS;
					else if (wallX && wallZ) m = Material.SPRUCE_LOG;
					else if (y == 2) m = ((x + z) & 1) == 0 ? Material.RED_WOOL : Material.WHITE_WOOL; // candy cane band
					else m = Material.STRIPPED_SPRUCE_LOG;
					w.getBlockAt(cx + x, cy + y, cz + z).setType(m, false);
				}
			}
		}
		for (int z = -2; z <= 1; z++) w.getBlockAt(cx, cy, cz + z).setType(Material.RED_CARPET, false);
		for (int x : new int[]{-3, 3})
			for (int z : new int[]{-2, 2}) w.getBlockAt(cx + x, cy, cz + z).setType(Material.LANTERN, false);

		seat = new Location(w, cx + 0.5, cy, cz - 2 + 0.5, 0, 0);
		npcAt = new Location(w, cx + 0.5, cy, cz + 1 + 0.5, 180, 0);
		save();
		if (npc != null) npc.remove();
		npc = null;
		ensureEntities();
	}

	/** Builds the room once from notice_room_build.yml (world, x, y, z), for setting it up without being in game. */
	private void buildFromMarker() {
		var marker = new File(plugin.getDataFolder(), "notice_room_build.yml");
		if (!marker.exists()) return;
		var config = YamlConfiguration.loadConfiguration(marker);
		Bukkit.getScheduler().runTask(plugin, () -> {
			World w = Bukkit.getWorld(config.getString("world", "world"));
			if (w == null) {
				log.error("[NoticeRoom] notice_room_build.yml names a world that is not loaded.");
				return;
			}
			buildRoom(new Location(w, config.getInt("x"), config.getInt("y"), config.getInt("z")));
			if (!marker.renameTo(new File(plugin.getDataFolder(), "notice_room_build.yml.done")))
				log.warn("[NoticeRoom] Could not rename notice_room_build.yml; the room will be built again next start.");
			log.info("[NoticeRoom] Built the room at {} {} {} in {}.", config.getInt("x"), config.getInt("y"), config.getInt("z"), w.getName());
		});
	}

	boolean isReady() {
		return seat != null && npcAt != null;
	}

	// ---- notices ----

	@NotNull List<Notice> notices() {
		return notices;
	}

	void addNotice(@NotNull Notice notice) {
		notices.add(notice);
		maxId = Math.max(maxId, notice.id());
	}

	void removeNotice(long id) {
		notices.removeIf(n -> n.id() == id);
	}

	// ---- who goes in ----

	/** Players who agreed to the terms earlier, once their data is synced. */
	void onDataReady(@NotNull Player p) {
		Bukkit.getScheduler().runTaskLater(plugin, () -> tryEnter(p), AFTER_JOIN_TICKS);
	}

	/** New players: the pack is sent again on agreeing, so wait for it. */
	public void afterEula(@NotNull Player p) {
		if (p.getResourcePackStatus() == PlayerResourcePackStatusEvent.Status.SUCCESSFULLY_LOADED) {
			Bukkit.getScheduler().runTaskLater(plugin, () -> tryEnter(p), 20L);
			return;
		}
		waitingForPack.add(p.getUniqueId());
		Bukkit.getScheduler().runTaskLater(plugin, () -> {
			if (waitingForPack.remove(p.getUniqueId())) tryEnter(p);
		}, PACK_WAIT_TICKS);
	}

	void onPackStatus(@NotNull Player p, @NotNull PlayerResourcePackStatusEvent.Status status) {
		boolean settled = switch (status) {
			case ACCEPTED, DOWNLOADED -> false;
			default -> true; // loaded, or the pack will not come: go in anyway
		};
		if (settled && waitingForPack.remove(p.getUniqueId()))
			Bukkit.getScheduler().runTaskLater(plugin, () -> tryEnter(p), 20L);
	}

	private void tryEnter(@NotNull Player p) {
		if (!p.isOnline() || sessions.containsKey(p.getUniqueId()) || !isReady()) return;
		if (!ready.isReady(p.getUniqueId())) return; // the data-ready event calls again
		var user = um.getUser(p.getUniqueId());
		if (user == null || !user.isEula()) return; // agreeing calls again

		var pdc = p.getPersistentDataContainer();
		Long heard = pdc.get(seen, PersistentDataType.LONG);
		if (heard == null) {
			start(p, intro, () -> {
				pdc.set(seen, PersistentDataType.LONG, maxId);
				toSpawn(p);
			});
			return;
		}
		var unheard = notices.stream().filter(n -> n.id() > heard).toList();
		if (unheard.isEmpty()) return;
		long last = unheard.getLast().id();
		start(p, unheard.stream().flatMap(n -> n.lines().stream()).toList(), () -> {
			pdc.set(seen, PersistentDataType.LONG, last);
			toSpawn(p);
		});
	}

	/** Admin preview of the intro: nothing is recorded, and the admin goes back where they were. */
	boolean preview(@NotNull Player p) {
		Location back = p.getLocation();
		return start(p, intro, () -> p.teleport(back));
	}

	private void toSpawn(@NotNull Player p) {
		MainSpawnManager main = spawns.get(DestinationType.MAIN);
		Location to = main.getSpawn();
		if (to != null) p.teleport(to);
	}

	// ---- the room ----

	private boolean start(@NotNull Player p, @NotNull List<String> lines, @NotNull Runnable onFinish) {
		if (!isReady() || lines.isEmpty() || sessions.containsKey(p.getUniqueId())) return false;
		ensureEntities();

		Location to = seat.clone();
		to.setDirection(head().toVector().subtract(to.clone().add(0, p.getEyeHeight(), 0).toVector()));
		p.teleport(to);

		for (Player other : Bukkit.getOnlinePlayers()) {
			if (other == p) continue;
			p.hidePlayer(plugin, other);
			other.hidePlayer(plugin, p);
		}

		TextDisplay display = seat.getWorld().spawn(npcAt.clone().add(0, 2.6, 0), TextDisplay.class, d -> {
			d.setPersistent(false);
			d.setVisibleByDefault(false);
			d.setBillboard(Display.Billboard.CENTER);
			d.setLineWidth(220);
			d.setBackgroundColor(Color.fromARGB(160, 0, 0, 0));
			d.text(Component.empty());
		});
		p.showEntity(plugin, display);

		var session = new Session(p, List.copyOf(lines), onFinish, display);
		sessions.put(p.getUniqueId(), session);
		next(session);
		return true;
	}

	boolean inRoom(@NotNull Player p) {
		return sessions.containsKey(p.getUniqueId());
	}

	@Nullable Location seat() {
		return seat;
	}

	/** Sneaking: straight to the next sentence, typed or not. */
	void skip(@NotNull Player p) {
		var s = sessions.get(p.getUniqueId());
		if (s != null) next(s);
	}

	/** Left the room without finishing: quit, or moved away by something else. Nothing is recorded. */
	void abort(@NotNull Player p) {
		waitingForPack.remove(p.getUniqueId());
		var s = sessions.get(p.getUniqueId());
		if (s != null) finish(s, false);
	}

	/** A player joining while others are in the room must not see them, nor be seen. */
	void hideFromRoom(@NotNull Player joined) {
		for (Session s : sessions.values()) {
			s.player.hidePlayer(plugin, joined);
			joined.hidePlayer(plugin, s.player);
		}
	}

	private void next(Session s) {
		s.line++;
		if (s.line >= s.lines.size()) {
			finish(s, true);
			return;
		}
		s.steps = KoreanTypewriter.buildTypingSteps(s.lines.get(s.line));
		s.step = 0;
		s.waited = 0;
		s.pause = Math.max(MIN_PAUSE_TICKS, (int) (s.steps.size() * PAUSE_FACTOR));
	}

	private void finish(Session s, boolean completed) {
		sessions.remove(s.player.getUniqueId());
		s.display.remove();
		for (Player other : Bukkit.getOnlinePlayers()) {
			if (other == s.player || sessions.containsKey(other.getUniqueId())) continue;
			s.player.showPlayer(plugin, other);
			other.showPlayer(plugin, s.player);
		}
		if (completed && s.player.isOnline()) s.onFinish.run();
	}

	private void tick() {
		for (Session s : List.copyOf(sessions.values())) {
			Player p = s.player;
			if (!p.isOnline()) continue; // the quit handler ends it
			face(p);
			if (s.step < s.steps.size()) {
				String typed = s.steps.get(s.step++);
				s.display.text(Component.text(typed, NamedTextColor.WHITE));
				if (s.step % 2 == 0) p.playSound(p, Sound.BLOCK_NOTE_BLOCK_HAT, 0.3f, 1.6f);
				if (FloodgateUtils.isFloodgate(p)) p.sendActionBar(Component.text(typed));
			} else if (++s.waited >= s.pause) {
				next(s);
			}
		}
	}

	private Location head() {
		return npcAt.clone().add(0, HEAD_HEIGHT, 0);
	}

	/** Turns the player to the mannequin; skipped when already close, so mouse jitter is not fought every tick. */
	private void face(Player p) {
		Location eye = p.getEyeLocation();
		Location look = eye.clone().setDirection(head().toVector().subtract(eye.toVector()));
		float dYaw = Math.abs(((look.getYaw() - eye.getYaw()) % 360 + 540) % 360 - 180);
		if (dYaw > 1 || Math.abs(look.getPitch() - eye.getPitch()) > 1) p.setRotation(look.getYaw(), look.getPitch());
	}

	// ---- mannequin ----

	/** Not saved with the world: respawned whenever missing, so a restart never leaves a second one behind. */
	private void ensureEntities() {
		if (npcAt != null && (npc == null || !npc.isValid())) {
			npc = npcAt.getWorld().spawn(npcAt, Mannequin.class, m -> {
				m.setPersistent(false);
				m.setImmovable(true);
				m.setInvulnerable(true);
				m.setSilent(true);
				m.customName(ColorUtils.chat(npcName));
				m.setCustomNameVisible(true);
				m.setProfile(profile());
				m.setDescription(ColorUtils.chat(signText)); // the line under the name, "NPC" by default
			});
		}
	}

	boolean isNpc(@NotNull org.bukkit.entity.Entity entity) {
		return npc != null && npc.equals(entity);
	}

	private ResolvableProfile profile() {
		var resolved = skin;
		return resolved != null ? ResolvableProfile.resolvableProfile(resolved)
				: ResolvableProfile.resolvableProfile().name(skinName).build();
	}

	/** Off the main thread: fetching the skin is a web request. */
	private void resolveSkin() {
		var profile = Bukkit.createProfile(skinName);
		if (!profile.complete(true)) {
			log.warn("[NoticeRoom] Could not fetch the skin of {}.", skinName);
			return;
		}
		skin = profile;
		Bukkit.getScheduler().runTask(plugin, () -> {
			if (npc != null && npc.isValid()) npc.setProfile(profile());
		});
	}
}
