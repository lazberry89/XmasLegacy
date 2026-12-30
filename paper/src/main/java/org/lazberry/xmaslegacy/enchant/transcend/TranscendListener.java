package org.lazberry.xmaslegacy.enchant.transcend;

import org.bukkit.Bukkit;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.enchant.EnchantManager;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.InventoryHelper;

import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

/** The transcendence window, and the options that are not attributes. Damage taken is in ArmorDamageListener. */
@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class TranscendListener implements Listener {
	private static final long PICK_DELAY_MS = 500;

	private final XmasLegacy plugin;
	private final EnchantManager ecm;

	@Inject
	public TranscendListener(XmasLegacy plugin, EnchantManager ecm) {
		this.plugin = plugin;
		this.ecm = ecm;
	}

	@EventHandler
	public void click(InventoryClickEvent e) {
		var top = e.getView().getTopInventory();
		if (!(top.getHolder(false) instanceof TranscendInterface gui) || !(e.getWhoClicked() instanceof Player p)) return;
		if (top.equals(e.getClickedInventory())) {
			int slot = e.getSlot();
			if (slot != TranscendInterface.GEAR && slot != TranscendInterface.STONE) e.setCancelled(true);
			int option = TranscendInterface.option(slot);
			if (option >= 0) pick(p, gui, option);
		} else if (e.isShiftClick()) {
			e.setCancelled(true);
		}
		if (e.getAction() == InventoryAction.COLLECT_TO_CURSOR) e.setCancelled(true);
		Bukkit.getScheduler().runTask(plugin, gui::update);
	}

	private void pick(Player p, TranscendInterface gui, int option) {
		long now = System.currentTimeMillis();
		if (now - gui.pickedAt < PICK_DELAY_MS) return;
		var inv = gui.getInventory();
		ItemStack gear = inv.getItem(TranscendInterface.GEAR);
		if (!Transcendence.isTranscended(gear)) return;
		int stage = Transcendence.stage(gear);
		if (stage >= TranscendRules.MAX_STAGE) return;
		int cost = TranscendRules.cost(stage);
		if (gui.stones() < cost) {
			InfoUtils.error(p, "초월석이 부족해요. (필요: " + cost + "개)");
			return;
		}
		var offers = Transcendence.offers(gear);
		if (option >= offers.size()) return;
		var pick = offers.get(option);
		gui.pickedAt = now;

		ItemStack stone = inv.getItem(TranscendInterface.STONE);
		if (cost > 0) inv.setItem(TranscendInterface.STONE, stone.getAmount() > cost ? stone.asQuantity(stone.getAmount() - cost) : null);
		Transcendence.take(gear, pick, ecm);
		inv.setItem(TranscendInterface.GEAR, gear);

		p.sendMessage(ColorUtils.chat(TranscendRules.status(stage + 1) + " &f" + TranscendRules.describe(pick.option(), pick.amount()) + " &7(" + pick.grade().label + ")"));
		p.playSound(p, Sound.BLOCK_AMETHYST_CLUSTER_BREAK, 1, 0.7f + stage * 0.08f);
		p.playSound(p, Sound.BLOCK_ENCHANTMENT_TABLE_USE, 0.7f, 1.2f);
		if (stage + 1 < TranscendRules.MAX_STAGE) return;
		Bukkit.broadcast(ColorUtils.chat("[ " + p.getName() + " ] 님의 장비가 " + ColorUtils.gradient("완전 초월", true, TranscendRules.GRADIENT) + "&r&f에 도달했어요!"));
		p.getWorld().playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1, 1);
		p.getWorld().spawnParticle(Particle.END_ROD, p.getLocation().add(0, 1, 0), 60, 0.5, 0.8, 0.5, 0.15);
	}

	@EventHandler
	public void drag(InventoryDragEvent e) {
		var top = e.getView().getTopInventory();
		if (!(top.getHolder(false) instanceof TranscendInterface gui)) return;
		if (e.getRawSlots().stream().anyMatch(raw -> raw < top.getSize() && raw != TranscendInterface.GEAR && raw != TranscendInterface.STONE)) e.setCancelled(true);
		Bukkit.getScheduler().runTask(plugin, gui::update);
	}

	@EventHandler
	public void giveBack(InventoryCloseEvent e) {
		var top = e.getView().getTopInventory();
		if (!(top.getHolder(false) instanceof TranscendInterface) || !(e.getPlayer() instanceof Player p)) return;
		for (int slot : new int[]{TranscendInterface.GEAR, TranscendInterface.STONE}) {
			ItemStack item = top.getItem(slot);
			if (item == null || item.isEmpty()) continue;
			top.setItem(slot, null);
			InventoryHelper.giveItemOrKeep(p, item);
		}
	}

	@EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
	public void hitMob(EntityDamageByEntityEvent e) {
		if (!(e.getDamager() instanceof Player p) || !(e.getEntity() instanceof LivingEntity) || e.getEntity() instanceof Player) return;
		if (e.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK && e.getCause() != EntityDamageEvent.DamageCause.ENTITY_SWEEP_ATTACK) return;
		double bonus = Transcendence.total(p.getInventory().getItemInMainHand(), TranscendOption.MOB_DAMAGE);
		if (bonus > 0) e.setDamage(e.getDamage() * (1 + bonus / 100));
	}

	@EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
	public void wear(PlayerItemDamageEvent e) {
		double saved = Transcendence.total(e.getItem(), TranscendOption.DURABILITY);
		if (saved > 0) e.setDamage(roundRandomly(e.getDamage() * Math.max(0, 1 - saved / 100), ThreadLocalRandom.current()));
	}

	@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
	public void mine(BlockBreakEvent e) {
		if (e.getExpToDrop() <= 0) return;
		double bonus = Transcendence.total(e.getPlayer().getInventory().getItemInMainHand(), TranscendOption.EXPERIENCE);
		if (bonus > 0) e.setExpToDrop(roundRandomly(e.getExpToDrop() * (1 + bonus / 100), ThreadLocalRandom.current()));
	}

	/** 1.2 is 2 one time in five: a few percent of a small number would otherwise always round away. */
	static int roundRandomly(double amount, Random random) {
		int whole = (int) amount;
		return whole + (random.nextDouble() < amount - whole ? 1 : 0);
	}
}
