package org.lazberry.xmaslegacy.prefix;

import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.Statistic;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.icing.FrostCurse;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.api.ServerApiManager;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.join.PlayerDataReadyEvent;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.Perms;

import java.util.EnumSet;
import java.util.Set;

/**
 * Grants the mission titles whose condition {@code /미션칭호} shows: first joiner, digging 1000 dirt, sand and gravel,
 * and the hidden freeze death. One-owner titles go through {@link PrefixHandler#grant}, which lets only one player
 * win across the network. The 10-million title is {@link MissionPrefixTask}; the VIP titles come with web purchases;
 * titles with a trigger are counted by {@link MissionPrefixTracker}.
 */
@Slf4j
@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class MissionPrefixListener implements Listener {
	static final int DIG_GOAL = 1000;
	private static final Set<Material> DIG = EnumSet.of(
			Material.DIRT, Material.GRASS_BLOCK, Material.COARSE_DIRT, Material.PODZOL, Material.ROOTED_DIRT,
			Material.MUD, Material.MYCELIUM, Material.DIRT_PATH,
			Material.SAND, Material.RED_SAND, Material.SUSPICIOUS_SAND,
			Material.GRAVEL, Material.SUSPICIOUS_GRAVEL);

	private final XmasLegacy plugin;
	private final UserManager um;
	private final PrefixManager prefixes;
	private final ServerApiManager api;
	/** Set once a one-owner title is known to be taken, so later joins and deaths ask nobody. */
	private volatile boolean firstJoinerTaken, frozeTaken;

	@Inject
	public MissionPrefixListener(XmasLegacy plugin, UserManager um, PrefixManager prefixes, ServerApiManager api) {
		this.plugin = plugin;
		this.um = um;
		this.prefixes = prefixes;
		this.api = api;
	}

	/** Staff join long before the opening and hold money from commands: they must not take a player's title. */
	static boolean isStaff(@NotNull Player p) {
		return p.isOp() || Perms.admin(p, "prefix");
	}

	@EventHandler
	public void firstJoiner(PlayerDataReadyEvent e) {
		Player p = e.getPlayer();
		if (firstJoinerTaken || isStaff(p)) return;
		// Only once the web says the server is open: testers before the opening are not "the first".
		api.isServerOpened().thenAccept(open -> {
			if (open) Bukkit.getScheduler().runTask(plugin, () -> grantUnique(p, MissionPrefix.FIRST_JOINER, true));
		});
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void dig(BlockBreakEvent e) {
		if (!DIG.contains(e.getBlock().getType())) return;
		Player p = e.getPlayer();
		if (prefixes.has(p, MissionPrefix.DIRT_SAND_GRAVEL) || um.getUser(p.getUniqueId()) == null) return;
		if (dug(p) + 1 < DIG_GOAL) return; // +1: this break is counted after the event
		if (prefixes.add(p, MissionPrefix.DIRT_SAND_GRAVEL)) PrefixHandler.sendAlertEffect(p, MissionPrefix.DIRT_SAND_GRAVEL);
	}

	@EventHandler
	public void turnPage(InventoryClickEvent e) {
		if (!(e.getView().getTopInventory().getHolder() instanceof MissionPrefixGui gui)) return;
		int by = e.getRawSlot() == PrefixInterface.PREV ? -1 : e.getRawSlot() == PrefixInterface.NEXT ? 1 : 0;
		if (by == 0) return;
		Player p = (Player) e.getWhoClicked();
		p.playSound(p, gui.turn(by) ? Sound.ENTITY_ARROW_HIT_PLAYER : Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
	}

	private static int dug(Player p) {
		int sum = 0;
		for (Material m : DIG) sum += p.getStatistic(Statistic.MINE_BLOCK, m);
		return sum;
	}

	@EventHandler(priority = EventPriority.MONITOR)
	public void frozeToDeath(PlayerDeathEvent e) {
		var type = e.getDamageSource().getDamageType();
		if (frozeTaken || type != DamageType.FREEZE && type != FrostCurse.TYPE) return;
		Player p = e.getPlayer();
		if (!isStaff(p)) grantUnique(p, MissionPrefix.FROZE_TO_DEATH, true);
	}

	/** Main thread. Marks the title taken whether this player won it or someone already had it. */
	private void grantUnique(Player p, MissionPrefix prefix, boolean announce) {
		if (!p.isOnline() || um.getUser(p.getUniqueId()) == null) return; // not loaded: try at a later chance
		PrefixHandler.grant(p, prefix).thenAccept(won -> {
			if (prefix == MissionPrefix.FIRST_JOINER) firstJoinerTaken = true;
			if (prefix == MissionPrefix.FROZE_TO_DEATH) frozeTaken = true;
			if (won && announce) PrefixHandler.announceOwner(p, prefix);
		}).exceptionally(ex -> {
			log.error("Failed to grant mission title {} to {}.", prefix, p.getName(), ex);
			return null;
		});
	}
}
