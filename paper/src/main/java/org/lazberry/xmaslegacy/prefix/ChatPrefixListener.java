package org.lazberry.xmaslegacy.prefix;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.lazberry.xmaslegacy.JedisService;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.RuleManager;
import org.lazberry.xmaslegacy.alias.AliasManager;
import org.lazberry.xmaslegacy.chat.ChatPacket;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.user.User;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.UserHandler;

@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class ChatPrefixListener implements Listener {
	private static final String CHANNEL = "global_chat";

	private final PrefixManager pfm;
	private final RuleManager rm;
	private final UserManager um;
	private final AliasManager aliases;

	@Inject
	public ChatPrefixListener(PrefixManager pm, RuleManager rm, UserManager um, AliasManager aliases) {
		this.pfm = pm;
		this.rm = rm;
		this.um = um;
		this.aliases = aliases;
	}

	@EventHandler
	public void onChatPrefix(AsyncChatEvent e) {
		e.setCancelled(true);

		var p = e.getPlayer();
		var uuid = p.getUniqueId();

		String server = JedisService.getUserServer(uuid);
		if (server == null) {
			// Async thread: kicking here throws. It is also normal for a moment right after a server switch.
			InfoUtils.error(p, "아직 접속 처리 중입니다. 잠시 후 다시 입력해주세요.");

			return;
		}

		User user = um.getUser(uuid);
		if (!aliases.canChat(p, user)) {
			InfoUtils.error(p, "별칭을 정해야 채팅할 수 있습니다. &6/별칭설정 <별칭> &7(한글·영어·숫자 2~8자)");
			return;
		}

		String rawMsg = ColorUtils.toLegacy(e.message());
		String msg;
		if (rm.checkBadWords(rawMsg)) {
			msg = rm.hideBadWords(rawMsg);
			InfoUtils.error(p, "욕설이 포함된 메시지는 제재를 받을 수 있습니다.");
		} else msg = rawMsg;

		Component publishMessage;
		if (user == null) publishMessage = Component.text()
				.append(p.name())
				.append(Component.text(" : "))
				.append(ColorUtils.chat(msg))
				.build();
		else {
			ServerPrefix prefix = user.getEquipPrefix();
			Component equipP = prefix == null ? Component.text("") : prefix.prefix().appendSpace();
			// the alias hides the Minecraft name; hovering shows it, for reports and admin commands
			Component name = user.isAliasSet()
					? Component.text(user.getAlias()).hoverEvent(HoverEvent.showText(Component.text("닉네임: " + p.getName())))
					: p.name();
			publishMessage = Component.text()
					.append(equipP)
					.append(name)
					.append(Component.text(" : "))
					.append(ColorUtils.chat(msg))
					.build();
		}
		ChatPacket newPacket = new ChatPacket(p.getName(), server, publishMessage);
		JedisService.publish(CHANNEL, newPacket.toJson());
	}

	@EventHandler
	public void PrefixGui(InventoryClickEvent e) {
		if (!(e.getInventory().getHolder() instanceof PrefixInterface pif)) return;
		var p = (Player) e.getWhoClicked();
		User user = um.getUser(p.getUniqueId());

		if (user == null) {
			p.closeInventory(InventoryCloseEvent.Reason.CANT_USE);
			UserHandler.sendReloadNotice(p);
			return;
		}

		e.setCancelled(true);
		int slot = e.getRawSlot();

		switch (slot) {
			case PrefixInterface.PREV -> pif.prevPage(p);
			case PrefixInterface.NEXT -> pif.nextPage(p);
			default -> {
				ServerPrefix prefix = pif.getPrefix(slot);
				if (prefix == null) return;
				if (!prefix.equals(user.getEquipPrefix())) pfm.equip(p, prefix);
				else pfm.unequip(p);

				pif.update(p);
				p.playSound(p, Sound.ENTITY_ARROW_HIT_PLAYER, 1.0f, 1.0f);
			}
		}
	}
}
