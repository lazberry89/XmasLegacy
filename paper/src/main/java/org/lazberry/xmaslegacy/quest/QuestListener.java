package org.lazberry.xmaslegacy.quest;

import org.bukkit.Material;
import org.bukkit.Statistic;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.entity.Snowball;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.FurnaceExtractEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.ServerUtils;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Turns vanilla actions into quest progress. MONITOR and ignoring cancelled events: only what really happened counts. */
@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class QuestListener implements Listener {
	/** Crops count once grown (as "harvest"), never as broken blocks. */
	private static final Set<Material> CROPS = Set.of(Material.WHEAT, Material.POTATOES, Material.CARROTS, Material.BEETROOTS);
	private static final int PLACED_REMEMBERED = 50_000;

	private final XmasLegacy plugin;
	private final UserManager um;
	private final QuestManager quests;
	/**
	 * Blocks players placed, so placing and breaking the same log is not a quest. shortcut: only in memory and only the
	 * latest {@value #PLACED_REMEMBERED}, so blocks placed before a restart count when broken; persist in chunk data if abused.
	 */
	private final Map<String, Boolean> placed = new LinkedHashMap<>() {
		@Override
		protected boolean removeEldestEntry(Map.Entry<String, Boolean> eldest) {
			return size() > PLACED_REMEMBERED;
		}
	};

	@Inject
	public QuestListener(XmasLegacy plugin, UserManager um, QuestManager quests) {
		this.plugin = plugin;
		this.um = um;
		this.quests = quests;
	}

	/** The user loads asynchronously after joining: wait for it, then catch up and remind. */
	@EventHandler
	public void onJoin(PlayerJoinEvent e) {
		Player player = e.getPlayer();
		new BukkitRunnable() {
			int tries = 0;

			@Override
			public void run() {
				if (!player.isOnline() || ++tries > 30) {
					cancel();
					return;
				}
				var user = um.getUser(player.getUniqueId());
				if (user == null) return;
				cancel();
				quests.refresh(player);
				Quests.progress(player, "server", ServerUtils.getServerType(plugin).name(), 1);
				var data = user.getQuests();
				long waiting = QuestManager.unclaimed(data);
				if (waiting > 0)
					InfoUtils.info(player, "&e받지 않은 퀘스트 보상&f이 {}개 있습니다. &6/퀘스트", waiting);
				else if (!QuestManager.startersClaimed(data)) {
					InfoUtils.info(player, "&e필수 퀘스트 &f{}/{} 완료. &6/퀘스트&f 로 확인해보세요!", data.starterCount(), StarterQuest.values().length);
					InfoUtils.info(player, "&7쓸 수 있는 명령어는 &6/도움말&7 에서 볼 수 있어요.");
				}
				else if (data.daily().stream().anyMatch(d -> !d.done()))
					InfoUtils.info(player, "&b오늘의 데일리 퀘스트&f가 남아 있습니다. &6/퀘스트");
			}
		}.runTaskTimer(plugin, 20L, 20L);
	}

	/** Clicking a finished quest in /퀘스트 pays it, then the window is rebuilt to show "지급됨". */
	@EventHandler
	public void onWindowClick(InventoryClickEvent e) {
		if (!(e.getView().getTopInventory().getHolder() instanceof QuestGui gui)) return;
		if (e.getClickedInventory() != e.getView().getTopInventory() || !(e.getWhoClicked() instanceof Player player)) return;
		StarterQuest starter = gui.starterAt(e.getRawSlot());
		int daily = gui.dailyAt(e.getRawSlot());
		if (starter != null) quests.claimStarter(player, starter);
		else if (daily >= 0) quests.claimDaily(player, daily);
		else return;
		var user = um.getUser(player.getUniqueId());
		// next tick: a window opened inside its own click event misbehaves
		if (user != null) plugin.getServer().getScheduler().runTask(plugin, () -> {
			if (player.getOpenInventory().getTopInventory().getHolder() instanceof QuestGui)
				player.openInventory(new QuestGui(user.getQuests()).getInventory());
		});
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onPlace(BlockPlaceEvent e) {
		Block block = e.getBlockPlaced();
		if (!CROPS.contains(block.getType())) placed.put(key(block), Boolean.TRUE);
		Quests.progress(e.getPlayer(), "place", block.getType().name(), 1);
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onBreak(BlockBreakEvent e) {
		Block block = e.getBlock();
		if (CROPS.contains(block.getType())) {
			if (block.getBlockData() instanceof Ageable crop && crop.getAge() >= crop.getMaximumAge())
				Quests.progress(e.getPlayer(), "harvest", block.getType().name(), 1);
			return;
		}
		if (placed.remove(key(block)) != null) return;
		Quests.progress(e.getPlayer(), "break", block.getType().name(), 1);
	}

	/** Right-click picking, like sweet berries. */
	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onHarvest(PlayerHarvestBlockEvent e) {
		Quests.progress(e.getPlayer(), "harvest", e.getHarvestedBlock().getType().name(), 1);
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true) // cancelled: it rose again
	public void onKill(EntityDeathEvent e) {
		Player killer = e.getEntity().getKiller();
		if (killer == null) return;
		Quests.progress(killer, "kill", e.getEntityType().name(), 1);
		if (e.getEntity() instanceof Enemy) Quests.progress(killer, "kill_monster", e.getEntityType().name(), 1);
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onFish(PlayerFishEvent e) {
		if (e.getState() == PlayerFishEvent.State.CAUGHT_FISH && e.getCaught() instanceof Item item)
			Quests.progress(e.getPlayer(), "fish", item.getItemStack().getType().name(), 1);
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onCraft(CraftItemEvent e) {
		if (!(e.getWhoClicked() instanceof Player player)) return;
		ItemStack result = e.getRecipe().getResult();
		int times = 1;
		if (e.isShiftClick()) {
			// shortcut: assumes every shift-crafted item fits in the inventory; count what arrived if this is abused.
			times = Integer.MAX_VALUE;
			for (ItemStack ingredient : e.getInventory().getMatrix())
				if (ingredient != null && !ingredient.getType().isAir()) times = Math.min(times, ingredient.getAmount());
			if (times == Integer.MAX_VALUE) times = 1;
		}
		Quests.progress(player, "craft", result.getType().name(), result.getAmount() * times);
	}

	@EventHandler(priority = EventPriority.MONITOR)
	public void onSmelt(FurnaceExtractEvent e) {
		Quests.progress(e.getPlayer(), "smelt", e.getItemType().name(), e.getItemAmount());
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onEnchant(EnchantItemEvent e) {
		Quests.progress(e.getEnchanter(), "enchant", e.getItem().getType().name(), 1);
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onEat(PlayerItemConsumeEvent e) {
		if (e.getItem().getType().isEdible()) Quests.progress(e.getPlayer(), "eat", e.getItem().getType().name(), 1);
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onBreed(EntityBreedEvent e) {
		if (e.getBreeder() instanceof Player player) Quests.progress(player, "breed", e.getEntityType().name(), 1);
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onShear(PlayerShearEntityEvent e) {
		Quests.progress(e.getPlayer(), "shear", e.getEntity().getType().name(), 1);
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onThrow(ProjectileLaunchEvent e) {
		if (e.getEntity() instanceof Snowball && e.getEntity().getShooter() instanceof Player player)
			Quests.progress(player, "throw", "SNOWBALL", 1);
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onWalk(PlayerStatisticIncrementEvent e) {
		if (e.getStatistic() == Statistic.WALK_ONE_CM || e.getStatistic() == Statistic.SPRINT_ONE_CM)
			Quests.progress(e.getPlayer(), "walk", e.getStatistic().name(), e.getNewValue() - e.getPreviousValue());
	}

	private static @NotNull String key(@NotNull Block block) {
		return block.getWorld().getUID() + ":" + block.getBlockKey();
	}
}
