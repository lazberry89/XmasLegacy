package org.lazberry.xmaslegacy.gacha;

import net.kyori.adventure.text.Component;
import org.bukkit.inventory.EquipmentSlot;
import org.lazberry.xmaslegacy.utils.InventoryHelper;
import org.lazberry.xmaslegacy.utils.Perms;
import org.lazberry.xmaslegacy.utils.ProxyBukkit;

import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.quest.Quests;
import org.lazberry.xmaslegacy.settings.Alert;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.KeyUtils;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.ServerType;

@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class GachaListener implements Listener {
    private final @NotNull XmasLegacy plugin;
    private final @NotNull GachaManager gm;
    private final @NotNull GachaContentsConfig contents;
    private final @NotNull CosmeticTags cosmeticTags;

	@Inject
    public GachaListener(@NotNull XmasLegacy plugin, @NotNull GachaManager gm, @NotNull GachaContentsConfig contents, @NotNull CosmeticTags cosmeticTags) {
		this.plugin = plugin;
		this.gm = gm;
		this.contents = contents;
		this.cosmeticTags = cosmeticTags;
    }

    /** The item area is free to edit; the bottom row only turns pages. */
    @EventHandler
    public void editStock(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof GachaStockInterface stock)) return;
        int raw = e.getRawSlot();
        if (raw < GachaStockInterface.PAGE_SIZE || raw >= e.getView().getTopInventory().getSize()) {
            // A shift-click from below could land on the page row only if it had a free slot; it has none.
            return;
        }
        e.setCancelled(true);
        Player p = (Player) e.getWhoClicked();
        if (raw == GachaStockInterface.PREV_SLOT && stock.isFirstPage())
            // Next tick: switching windows inside a click event can desync items. The close event saves the stock.
            plugin.getServer().getScheduler().runTask(plugin, () -> p.openInventory(new BundleTypeInterface(gm).getInventory()));
        else if (raw == GachaStockInterface.PREV_SLOT) stock.turn(-1);
        else if (raw == GachaStockInterface.NEXT_SLOT) stock.turn(1);
        else return;
        p.playSound(p, Sound.ITEM_BOOK_PAGE_TURN, 1.0f, 1.0f);
    }

    @EventHandler
    public void dragStock(InventoryDragEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof GachaStockInterface)) return;
        int size = e.getView().getTopInventory().getSize();
        if (e.getRawSlots().stream().anyMatch(s -> s >= GachaStockInterface.PAGE_SIZE && s < size)) e.setCancelled(true);
    }

    @EventHandler
    public void saveStock(InventoryCloseEvent e) {
        if (!(e.getInventory().getHolder() instanceof GachaStockInterface stock)) return;
        stock.commitPage();
        gm.replaceBundle(stock.getBundleType(), stock.getItems());
        contents.saveAll();
        InfoUtils.info((Player) e.getPlayer(), String.format("%s 아이템 %d개를 저장했어요.", stock.getBundleType().getKor(), stock.getItems().size()));
    }

    @EventHandler
    public void BundleChoose(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof BundleTypeInterface)) return;
        Player p = (Player) e.getWhoClicked();
        ItemStack click = e.getCurrentItem();

        e.setCancelled(true);
        if (click == null) return;

        try {
            String value = click.getPersistentDataContainer().get(KeyUtils.get("gacha"), PersistentDataType.STRING);
            if (value == null) return;
            BundleType type = BundleType.valueOf(value);
            if (!Perms.admin(p, "gacha")) return;
            p.openInventory(new GachaStockInterface(plugin, type, gm).getInventory());
            p.playSound(p, Sound.ENTITY_ARROW_HIT_PLAYER, 1.0f, 1.0f);
            p.updateInventory();

        } catch (IllegalArgumentException er) {
            p.sendMessage(ColorUtils.chat(Alert.RED + " 해당 확률형 아이템의 형식이 잘못되었습니다."));
            plugin.getSLF4JLogger().warn("Bundle build Error! ", er);
        }
    }

    @EventHandler
    public void onBundleUse(PlayerInteractEvent e) {
        Player p = e.getPlayer();
        if (e.getHand() != EquipmentSlot.HAND || !e.getAction().isRightClick()) return;
        ItemStack item = p.getInventory().getItemInMainHand();
        if (item.getType().isAir()) return;

        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;

        PersistentDataContainer container = meta.getPersistentDataContainer();
        NamespacedKey key = KeyUtils.get("gacha");
        String value = container.get(key, PersistentDataType.STRING);
        if (value == null) return;
        try {
            BundleType grade = BundleType.valueOf(value);
            e.setCancelled(true); // some bundles are placeable blocks
            Gacha gacha = gm.getRandomItem(grade);
            if (gacha == null) {
                InfoUtils.error(p, "현재 등록된 아이템이 없어요! 관리자에게 문의하세요.");
                return;
            }
            item.subtract();
            Runnable reward = () -> reward(p, grade, gacha);
            GachaRollInterface roll = grade == BundleType.EQUIPMENT_SKIN
                    ? new EquipmentRollInterface(plugin, grade, gacha, gm.getPool(grade), reward)
                    : new GachaRollInterface(plugin, grade, gacha, gm.getPool(grade), reward);
            roll.open(p);
        } catch (IllegalArgumentException err) {
            plugin.getSLF4JLogger().error("Bundle type setting error : {}", value, err);
            InfoUtils.error(p, "문제가 발생했습니다. 관리자에게 문의하세요.");
        }
    }
    /** Closing the opening window early skips straight to the result. */
    @EventHandler
    public void skipRoll(InventoryCloseEvent e) {
        if (e.getInventory().getHolder() instanceof GachaRollInterface roll) roll.finish((Player) e.getPlayer());
    }

    private void reward(@NotNull Player p, @NotNull BundleType type, @NotNull Gacha gacha) {
        GachaGrade grade = gacha.getGrade();
        InventoryHelper.giveItemOrKeep(p, cosmeticTags.decorate(gacha.getItem()));
        if (type.isSeparate()) {
            InfoUtils.info(p, Component.text("장비 스킨 상자에서 ").append(gacha.getItem().effectiveName()).append(Component.text("을(를) 뽑았어요!")));
            return;
        }
        Quests.progress(p, "gacha", grade.name(), 1);
        if (grade == GachaGrade.LEGENDARY || grade == GachaGrade.ULTIMATE)
            ProxyBukkit.broadcast(ColorUtils.chat(String.format("%s &f%s&7님이 %s&7에서 %s%s &f%s&7을(를) 뽑았어요!",
                    Alert.XmasLegacy, p.getName(), type.getKor(), grade.getColor(), grade.getKey(), gacha.getKey())));
        switch (grade) {
            case NORMAL, RARE -> InfoUtils.info(p, "아이템을 획득하였습니다! " + grade.getColor() + grade.name() + "[" + gacha.getKey() + "]");
            case MYTHIC -> {
                p.sendMessage(" ");
                p.sendMessage(ColorUtils.chat("  &4&l[!] &e&l신화급 아이템을 발견했습니다."));
                p.sendMessage(" ");
                p.sendMessage(ColorUtils.chat("    &7아이템 &8:: " + grade.getColor() + grade.name() + " &f" + gacha.getKey()));
                p.sendMessage(ColorUtils.chat("    &7상태 &8:: &a획득 완료"));
                p.sendMessage(" ");

                p.playSound(p, Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);
            }
            case LEGENDARY -> {
                p.sendMessage(ColorUtils.chat("&6&m----------------------------------------------------"));
                p.sendMessage(" ");
                p.sendMessage(ColorUtils.chat("          &e&l전설 아이템을 획득하였습니다!"));
                p.sendMessage(" ");
                p.sendMessage(ColorUtils.chat("      &f등급 &8| &6&l" + grade.name()));
                p.sendMessage(ColorUtils.chat("      &f이름 &8| &e" + gacha.getKey()));
                p.sendMessage(" ");
                p.sendMessage(ColorUtils.chat("&6&m----------------------------------------------------"));
                p.playSound(p, Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
            }
            case ULTIMATE -> {
                String msg = String.format(
                    """
                  
                  
                   
                         [ %s ]
                         %s
                        축하합니다.
                   
                   
                   
                   
                   """, grade, gacha.getKey()
                   		);
                   		p.sendMessage(ColorUtils.chat(msg));
                   	}
                   }
    }
}