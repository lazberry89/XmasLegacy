package org.lazberry.xmaslegacy.prefix;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.block.Chest;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Player;
import org.bukkit.entity.Snowball;
import org.bukkit.entity.Tameable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.TNTPrimeEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.entity.EntityTameEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerBucketEntityEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerItemBreakEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.airdrop.AirdropManager;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.icing.FrostCurse;
import org.lazberry.xmaslegacy.join.PlayerDataReadyEvent;
import org.lazberry.xmaslegacy.quest.Quests;
import org.lazberry.xmaslegacy.utils.KeyUtils;

import java.time.LocalTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Reports what only mission titles ask for; breaking, killing, eating and the like already come from QuestListener. */
@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class MissionMomentListener implements Listener {
	private static final ZoneId KST = ZoneId.of("Asia/Seoul");

	private final MissionPrefixTask task;
	private final Map<UUID, Long> lastDeath = new HashMap<>();

	@Inject
	public MissionMomentListener(MissionPrefixTask task) {
		this.task = task;
	}

	@EventHandler
	public void ready(PlayerDataReadyEvent e) {
		task.begin(e.getPlayer());
	}

	/** Before the user is unloaded. */
	@EventHandler(priority = EventPriority.LOWEST)
	public void quit(PlayerQuitEvent e) {
		task.end(e.getPlayer());
		lastDeath.remove(e.getPlayer().getUniqueId());
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void die(PlayerDeathEvent e) {
		Player p = e.getPlayer();
		var type = e.getDamageSource().getDamageType();
		// the frost curse is a freezing death too, for the titles that count those
		Quests.progress(p, "death", type == FrostCurse.TYPE ? "freeze" : type.getKey().getKey(), 1);
		var killer = e.getDamageSource().getCausingEntity();
		if (killer != null && !(killer instanceof Player)) Quests.progress(p, "killed_by", killer.getType().name(), 1);
		if (p.getLevel() >= 30) moment(p, "death_rich");
		long now = System.currentTimeMillis();
		Long before = lastDeath.put(p.getUniqueId(), now);
		if (before != null && now - before <= 60_000) moment(p, "twice_dead");
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void kill(EntityDeathEvent e) {
		Player p = e.getEntity().getKiller();
		if (p == null) return;
		if (e.getEntity() instanceof Tameable pet && pet.isTamed() && p.getUniqueId().equals(pet.getOwnerUniqueId())) moment(p, "betray_pet");
		if (!(e.getEntity() instanceof Enemy)) return;
		if (p.getInventory().getItemInMainHand().isEmpty()) Quests.progress(p, "kill_fist", e.getEntityType().name(), 1);
		if (p.getHealth() <= 1) Quests.progress(p, "clutch", e.getEntityType().name(), 1);
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void totem(EntityResurrectEvent e) {
		if (e.getEntity() instanceof Player p) Quests.progress(p, "totem", "", 1);
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void tame(EntityTameEvent e) {
		if (e.getOwner() instanceof Player p) Quests.progress(p, "tame", e.getEntityType().name(), 1);
	}

	@EventHandler(priority = EventPriority.MONITOR)
	public void toolBroke(PlayerItemBreakEvent e) {
		Quests.progress(e.getPlayer(), "item_break", e.getBrokenItem().getType().name(), 1);
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void scoop(PlayerBucketEntityEvent e) {
		Quests.progress(e.getPlayer(), "bucket", e.getEntity().getType().name(), 1);
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void shoot(ProjectileLaunchEvent e) {
		if (e.getEntity().getShooter() instanceof Player p) Quests.progress(p, "shoot", e.getEntityType().name(), 1);
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void snowball(ProjectileHitEvent e) {
		if (e.getEntity() instanceof Snowball ball && ball.getShooter() instanceof Player p
				&& e.getHitEntity() instanceof Player hit && hit != p) Quests.progress(p, "snowball_hit", "", 1);
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void prime(TNTPrimeEvent e) {
		if (e.getPrimingEntity() instanceof Player p) Quests.progress(p, "tnt", "", 1);
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void fish(PlayerFishEvent e) {
		if (e.getState() == PlayerFishEvent.State.FAILED_ATTEMPT) Quests.progress(e.getPlayer(), "fish_fail", "", 1);
		else if (e.getState() == PlayerFishEvent.State.CAUGHT_ENTITY && e.getCaught() != null && e.getCaught() != e.getPlayer())
			Quests.progress(e.getPlayer(), "hook", e.getCaught().getType().name(), 1);
	}

	/** Before AirdropListener takes the empty chest away. */
	@EventHandler(priority = EventPriority.LOW)
	public void emptySupply(InventoryCloseEvent e) {
		var at = e.getInventory().getLocation();
		if (at != null && e.getPlayer() instanceof Player p && e.getInventory().isEmpty()
				&& at.getBlock().getState() instanceof Chest chest && KeyUtils.hasKey(chest, AirdropManager.key))
			Quests.progress(p, "airdrop", "", 1);
	}

	/** First: ChatPrefixListener cancels every message to send it over the network itself. */
	@EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
	public void chat(AsyncChatEvent e) {
		Player p = e.getPlayer();
		Quests.progress(p, "chat", "", 1);
		String message = PlainTextComponentSerializer.plainText().serialize(e.message());
		if (isLaugh(message)) moment(p, "laugh");
		Quests.progress(p, "cheer", MissionPrefix.heard(message), 1);
		int hour = LocalTime.now(KST).getHour();
		if (hour == 3 || hour == 4) moment(p, "dawn_chat");
	}

	static boolean isLaugh(@NotNull String message) {
		return message.chars().filter(c -> c == 'ㅋ').count() >= 10;
	}

	private static void moment(Player p, String what) {
		Quests.progress(p, "moment", what, 1);
	}
}
