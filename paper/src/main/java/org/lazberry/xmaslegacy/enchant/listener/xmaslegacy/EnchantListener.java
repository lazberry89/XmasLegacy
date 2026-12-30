package org.lazberry.xmaslegacy.enchant.listener.xmaslegacy;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import com.destroystokyo.paper.event.player.PlayerArmorChangeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.lazberry.xmaslegacy.Constants;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.enchant.EnchantManager;
import org.lazberry.xmaslegacy.enchant.EnchantUserInterface;
import org.lazberry.xmaslegacy.enchant.EnchantifyEffectManager;
import org.lazberry.xmaslegacy.enchant.ResultType;
import org.lazberry.xmaslegacy.enchant.material.EnchantMaterial;
import org.lazberry.xmaslegacy.quest.Quests;
import org.lazberry.xmaslegacy.settings.Alert;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.InventoryHelper;
import org.lazberry.xmaslegacy.utils.KeyUtils;

import java.util.Arrays;
import java.util.Objects;
import java.util.Random;

@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class EnchantListener implements Listener {
	private final XmasLegacy plugin;
	private final EnchantifyEffectManager effectManager;
	private final EnchantManager ecm;
	private final UserManager um;

	@Inject
	public EnchantListener(XmasLegacy plugin, EnchantifyEffectManager effectManager, EnchantManager ecm, UserManager um) {
		this.plugin = plugin;
		this.effectManager = effectManager;
		this.ecm = ecm;
		this.um = um;
	}

	@EventHandler
	public void enhance(InventoryClickEvent e) {
		if (!(e.getWhoClicked() instanceof Player p)) return;

		Inventory topInv = e.getView().getTopInventory();
		if (!(topInv.getHolder() instanceof EnchantUserInterface eui)) return;

		Inventory clickedInv = e.getClickedInventory();
		if (clickedInv == null) return;

		int slot = e.getSlot();

		if (clickedInv.equals(topInv)) {
			if (slot != 13) e.setCancelled(true);

			if (slot == 22) {
				ItemStack item = topInv.getItem(13);
				if (item == null || item.getType() == Material.AIR) {
					InfoUtils.error(p, "강화할 아이템을 먼저 올려주세요.");
					return;
				}
				if (!ecm.isEnchantable(item)) {
					InfoUtils.error(p, "강화 가능한 아이템이 아니에요!");
					return;
				}

				int origin = Objects.requireNonNullElse(ecm.getEnchantLevel(item), 1);

				if (origin - 1 >= Constants.ENCHANT_NEEDED.size()) {
					p.sendMessage(ColorUtils.chat(Alert.RED + " 이미 최대 등급까지 강화된 장비입니다!"));
					return;
				}
				int neededAmount = Constants.ENCHANT_NEEDED.get(origin - 1);

				Inventory bottomInv = e.getView().getBottomInventory();
				int totalMaterials = Arrays.stream(bottomInv.getContents())
						.filter(Objects::nonNull)
						.filter(EnchantMaterial::isMaterial)
						.mapToInt(ItemStack::getAmount)
						.sum();

				if (totalMaterials < neededAmount) {
					p.sendMessage(ColorUtils.chat(Alert.RED + " 강화에 필요한 재료가 부족해요! (필요: " + neededAmount + "개)"));
					return;
				}

				//calling event
				var event = new PlayerEnchantEvent(p, item, origin, neededAmount);
				Bukkit.getPluginManager().callEvent(event);
				if (event.isCancelled()) return;

				int leftToRemove = neededAmount;
				ItemStack[] contents = bottomInv.getContents();
				for (int i = 0; i < contents.length; i++) {
					ItemStack invItem = contents[i];
					if (invItem == null || invItem.getType() == Material.AIR) continue;

					if (EnchantMaterial.isMaterial(invItem)) {
						int amt = invItem.getAmount();
						if (amt >= leftToRemove) {
							invItem.setAmount(amt - leftToRemove);
							//leftToRemove = 0;
							break;
						} else {
							leftToRemove -= amt;
							bottomInv.setItem(i, null);
						}
					}
				}

				ResultType result = ecm.enchant(
						p,
						item,
						event.isPreventBreak(),
						event.isPreventDowngrade(),
						event.getBonusChance()
				);
				int lvl = Objects.requireNonNullElse(ecm.getEnchantLevel(item), 1);
				int diff = lvl - origin;
				Quests.progress(p, "enhance", result + "_" + (result == ResultType.SUCCEED ? lvl : origin), 1);

				switch (result) {
					case SUCCEED -> {
						if (lvl >= 10) {
							Bukkit.broadcast(ColorUtils.chat("&6&l------------------------------------"));
							Bukkit.broadcast(ColorUtils.chat(String.format("[ %s ] 님이 \"%s\" 장비에 &6&l10강 강화&f를 성공하였어요!", p.getName(), item.getType().name())));
							Bukkit.broadcast(ColorUtils.chat("&6&l------------------------------------"));
							p.getWorld().playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
							p.getWorld().playSound(p, Sound.ENTITY_WITHER_DEATH, 0.5f, 1.0f);
						}
						p.sendMessage(ColorUtils.chat(String.format("%s &6%d강&f 강화에 &a성공&f하였습니다! &a&l[+%d]", Alert.XmasLegacy, lvl, diff)));
						p.playSound(p, Sound.ENTITY_PLAYER_LEVELUP, 0.3f, 1.0f);
					}
					case FAIL -> {
						p.sendMessage(ColorUtils.chat(String.format("%s 강화에 &c실패&f하였습니다. %s", Alert.XmasLegacy, diff == 0 ? "&7&l[-]" : "&c&l[" + diff + "]")));
						p.playSound(p, Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
					}
					case BREAK -> {
						p.sendMessage(ColorUtils.chat("&c&l장비가 파괴되었습니다!"));
						topInv.setItem(13, null);
						p.playSound(p, Sound.BLOCK_BEACON_DEACTIVATE, 1.0f, 1.0f);
						p.playSound(p, Sound.BLOCK_GLASS_BREAK, 1.0f, 1.0f);
					}
					default -> plugin.getSLF4JLogger().error("Error occurred while selecting Result. (EnchantListener.class, enhance())");
				}
			}
		}
		else {
			if (e.isShiftClick()) e.setCancelled(true);
		}

		Bukkit.getScheduler().runTask(plugin, () -> eui.updateInv(p));
	}

	/** The custom window leaves the other top slots empty, so a drag could drop items into them. */
	@EventHandler
	public void blockDragOutsideInput(InventoryDragEvent e) {
		Inventory topInv = e.getView().getTopInventory();
		if (!(topInv.getHolder() instanceof EnchantUserInterface)) return;
		int topSize = topInv.getSize();
		if (e.getRawSlots().stream().anyMatch(raw -> raw < topSize && raw != 13)) e.setCancelled(true);
	}

	@EventHandler
	public void giveBack(InventoryCloseEvent e) {
		if (!(e.getPlayer() instanceof Player p)) return;
		Inventory topInv = e.getView().getTopInventory();

		if (!(topInv.getHolder() instanceof EnchantUserInterface)) return;
		ItemStack item = topInv.getItem(13);
		if (item != null && item.getType() != Material.AIR) {
			InventoryHelper.giveItemOrKeep(p, item);
			topInv.setItem(13, null);
		}
	}

	// Enhanced gear made before the fix lacks attack speed and knockback resistance: fixed when it is carried or used.
	@EventHandler
	public void restoreOnJoin(PlayerJoinEvent e) {
		for (ItemStack item : e.getPlayer().getInventory().getContents()) ecm.refreshEnhancedStats(item);
	}

	@EventHandler
	public void restoreOnHold(PlayerItemHeldEvent e) {
		ecm.refreshEnhancedStats(e.getPlayer().getInventory().getItem(e.getNewSlot()));
	}

	@EventHandler
	public void restoreOnWear(PlayerArmorChangeEvent e) {
		ecm.refreshEnhancedStats(e.getPlayer().getInventory().getItem(e.getSlot()));
	}

	@EventHandler(ignoreCancelled = true)
	public void enchantDamager(EntityDamageByEntityEvent e) {
		if (!(e.getDamager() instanceof Player p)) return;
		if (!(e.getEntity() instanceof LivingEntity victim)) return;

		ItemStack weapon = p.getInventory().getItemInMainHand();
		if (weapon.getType().isAir()) return;

		ItemMeta meta = weapon.getItemMeta();
		if (meta == null) return;

		PersistentDataContainer container = meta.getPersistentDataContainer();
		Integer value = container.get(KeyUtils.get("enchant"), PersistentDataType.INTEGER);
		if (value == null) return;

		if (value < 1 || value - 1 >= Constants.ENCHANT_MULTIPLIERS.size()) return;

		Random random = new Random();
		if (value >= 8) if (random.nextInt(3) == 0) victim.setFireTicks(40);
	}

	@EventHandler
	public void startEnchantWithAnvil(PlayerInteractEvent e) {
		Player p = e.getPlayer();
		if (e.getAction() != Action.RIGHT_CLICK_BLOCK) return;

		var block = e.getClickedBlock();
		if (block == null) return;

		var loc = block.getLocation();
		if (Objects.equals(loc, effectManager.getAnvilLoc())) {
			e.setCancelled(true);
			effectManager.startEnchant(p);
		}
	}
}