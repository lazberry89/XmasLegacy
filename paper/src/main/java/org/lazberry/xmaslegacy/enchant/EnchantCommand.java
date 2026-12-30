package org.lazberry.xmaslegacy.enchant;

import org.lazberry.xmaslegacy.utils.Perms;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Commands;
import org.lazberry.xmaslegacy.enchant.material.EnchantMaterial;
import org.lazberry.xmaslegacy.enchant.material.shop.EnchantShopManager;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.InventoryHelper;

@Commands(command = "강화")
@Components.Exclude(type = ServerType.LOBBY)
public class EnchantCommand implements CommandExecutor {
	private final EnchantManager ecm;
	private final EnchantifyEffectManager effectManager;
	private final EnchantShopManager shopManager;

	@Inject
	public EnchantCommand(@NotNull EnchantManager ecm, EnchantifyEffectManager effectManager, EnchantShopManager shopManager) {
		this.ecm = ecm;
		this.effectManager = effectManager;
		this.shopManager = shopManager;
	}

	@Override
	public boolean onCommand(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String s, @NotNull String @NotNull [] args) {
		if (!(commandSender instanceof Player p)) return true;
		// Players enchant at the anvil; the shop NPC runs "강화 shop" with op.
		if (!Perms.admin(p, "enchant")) return true;
		if (args.length == 0) {
			EnchantUserInterface eui = new EnchantUserInterface(ecm, p);
			p.openInventory(eui.getInventory());
		} else if (args.length == 1 && args[0].equalsIgnoreCase("start")) {
			var item = p.getInventory().getItemInMainHand();
			if (item.getType().isAir()) return true;
			ecm.setEnchantable(item);
		} else if (args.length == 1 && args[0].equalsIgnoreCase("test")) {
			effectManager.playEnchantifyEffect(p, p.getLocation());
		} else if (args.length == 1 && args[0].equalsIgnoreCase("here")) {
			var block = p.getTargetBlockExact(10);
			if (block == null) {
				InfoUtils.error(p, "블록을 보고 사용해주세요.");
				return true;
			}
			var loc = block.getLocation();
			effectManager.setAnvilLocation(loc);
		} else if (args.length == 1 && args[0].equalsIgnoreCase("shop")) {
			p.openInventory(shopManager.getMaterialShop().getInventory());
		} else if (args.length == 1 && args[0].equalsIgnoreCase("booster")) {
			InventoryHelper.giveItemOrDrop(p, EnchantMaterial.BoosterFivePercent());
			InventoryHelper.giveItemOrDrop(p, EnchantMaterial.BoosterTenPercent());
		} else if (args[0].equalsIgnoreCase("초월석")) {
			int amount = args.length > 1 && args[1].matches("\\d{1,3}") ? Math.max(1, Integer.parseInt(args[1])) : 1;
			while (amount > 0) {
				int stack = Math.min(64, amount);
				InventoryHelper.giveItemOrDrop(p, EnchantMaterial.TranscendenceStone(stack));
				amount -= stack;
			}
		} else {
			if (Perms.admin(p, "enchant")) p.getInventory().addItem(EnchantMaterial.PrismFractal());
		}
		return true;
	}
}
