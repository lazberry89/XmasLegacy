package org.lazberry.xmaslegacy.mining.listeners;

import org.lazberry.xmaslegacy.balance.Balance;
import org.lazberry.xmaslegacy.utils.Perms;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Hanging;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.world.WorldLoadEvent;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.location.DestinationType;
import org.lazberry.xmaslegacy.location.SpawnRepository;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.exp.ExpManager;
import org.lazberry.xmaslegacy.mining.logics.MineManager;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.OptionalUtils;
import org.lazberry.xmaslegacy.utils.UserHandler;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Listeners
@Components.Include(type = ServerType.MAIN)
public class PortListener implements Listener {
    private final Map<UUID, Integer> lastMined = new HashMap<>();

    private final SpawnRepository sr;
    private final MineManager mm;
    private final UserManager um;
    private final ExpManager em;
    private final XmasLegacy plugin;

    @Inject
    public PortListener(SpawnRepository sr, MineManager mm, UserManager um, ExpManager em, XmasLegacy plugin) {
        this.sr = sr;
        this.mm = mm;
        this.um = um;
        this.em = em;
        this.plugin = plugin;
    }
    
    @EventHandler
    public void cancelBlockPlacing(BlockPlaceEvent e) {
        var player = e.getPlayer();
        if (player.getWorld().equals(mm.getWorld()) && !Perms.admin(player, "mining")) {
            e.setCancelled(true);
            InfoUtils.error(player, "여기엔 블록을 설치할 수 없어요!");
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void cancelBlockBreaking(BlockBreakEvent e) {
        var player = e.getPlayer();
        Block broken = e.getBlock();
        Location brokenLocation = broken.getLocation();
        if (mm.getWorld() == null || !player.getWorld().equals(mm.getWorld())) {
            return;
        }
        if (!mm.isInsideInternalField(brokenLocation) && !Perms.admin(player, "mining")) {
            InfoUtils.error(player, "여기선 블록을 캘 수 없어요!");
            e.setCancelled(true);
            return;
        }
        if (mm.isBreakable(broken.getType()) && mm.isInsideInternalField(brokenLocation)) {
            int now = Bukkit.getCurrentTick();
            Integer last = lastMined.get(player.getUniqueId());
            if (last != null && now - last < Balance.MINE_TICKS_PER_BLOCK.getAsInt()) {
                e.setCancelled(true);
                return;
            }
            lastMined.put(player.getUniqueId(), now);
            Bukkit.getScheduler().runTask(plugin, () -> broken.setType(mm.randomOreByChance()));

            OptionalUtils.ifNotNullOrElse(um.getUser(player.getUniqueId()),
                    u -> em.addExp(player, 1), () -> {
                InfoUtils.error(player, "유저 정보가 로드되지 않아 경험치가 지급되지 않았습니다.");
                InfoUtils.warn(player, "강제로 로드를 시도합니다.");
                UserHandler.loadUser(player, false);
            });
        } else if (!Perms.admin(player, "mining")) {
		    e.setCancelled(true);
	    }
    }

    /** Port is the city: outside the mine only admins may touch blocks. WorldGuard guards the other main worlds. */
    private boolean guarded(Player p, Location at) {
        return at.getWorld().equals(mm.getWorld()) && !mm.isInsideMine(at) && !Perms.admin(p, "mining");
    }

    /** Items that change the block they are used on; eating, compasses and plugin items keep working. */
    private static boolean changesBlocks(ItemStack item) {
        Material m = item.getType();
        return Tag.ITEMS_HOES.isTagged(m) || Tag.ITEMS_SHOVELS.isTagged(m) || Tag.ITEMS_AXES.isTagged(m)
                || Tag.ITEMS_BOATS.isTagged(m) || Tag.ITEMS_CHEST_BOATS.isTagged(m)
                || m.name().endsWith("_SPAWN_EGG") || m.name().endsWith("MINECART")
                || switch (m) {
                    case BONE_MEAL, FLINT_AND_STEEL, FIRE_CHARGE, ARMOR_STAND, ITEM_FRAME, GLOW_ITEM_FRAME, PAINTING,
                         END_CRYSTAL, HONEYCOMB, BRUSH, LEAD, WIND_CHARGE -> true;
                    default -> false;
                };
    }

    /** HIGHEST: this plugin's own block menus (casino, death box) have already run on the click. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void cancelBlockInteraction(PlayerInteractEvent e) {
        var block = e.getClickedBlock();
        if (block == null || !guarded(e.getPlayer(), block.getLocation())) return;
        e.setUseInteractedBlock(Event.Result.DENY);
        if (e.getAction() == Action.RIGHT_CLICK_BLOCK && e.getItem() != null && changesBlocks(e.getItem()))
            e.setUseItemInHand(Event.Result.DENY);
    }

    @EventHandler(ignoreCancelled = true)
    public void cancelBucketEmpty(PlayerBucketEmptyEvent e) {
        if (guarded(e.getPlayer(), e.getBlock().getLocation())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void cancelBucketFill(PlayerBucketFillEvent e) {
        if (guarded(e.getPlayer(), e.getBlock().getLocation())) e.setCancelled(true);
    }

    /** Item frames and armor stands are decoration here, not storage. */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void cancelDecorationUse(PlayerInteractEntityEvent e) {
        var entity = e.getRightClicked();
        if ((entity instanceof Hanging || entity instanceof ArmorStand) && guarded(e.getPlayer(), entity.getLocation())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void cancelArmorStand(PlayerArmorStandManipulateEvent e) {
        if (guarded(e.getPlayer(), e.getRightClicked().getLocation())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void cancelHangingBreak(HangingBreakByEntityEvent e) {
        if (e.getRemover() instanceof Player p && guarded(p, e.getEntity().getLocation())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void cancelDecorationDamage(EntityDamageByEntityEvent e) {
        if ((e.getEntity() instanceof Hanging || e.getEntity() instanceof ArmorStand)
                && e.getDamager() instanceof Player p && guarded(p, e.getEntity().getLocation())) e.setCancelled(true);
    }

	@EventHandler
	public void onWorldLoad(WorldLoadEvent e) {
		World w = e.getWorld();
		if (w.getName().equalsIgnoreCase("port")) {
			mm.setWorld(w);
			Bukkit.broadcast(ColorUtils.chat("World settings to port!"));
		}
	}

    @EventHandler
    public void whenDeadAndTeleport(PlayerRespawnEvent e) {
        Player player = e.getPlayer();
        Location loc = sr.get(DestinationType.PORT).getSpawn();
        if (loc == null) {
            InfoUtils.error(player, "스폰이 설정되지 않았습니다. 자동으로 문의됩니다.");
            player.performCommand("문의 항구 스폰설정이 되지 않았습니다.");
            return;
        }
        e.setRespawnLocation(loc); // the respawn itself overrides a teleport made during this event
    }
}
