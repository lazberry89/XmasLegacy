package org.lazberry.xmaslegacy.inquiry;

import org.lazberry.xmaslegacy.utils.Perms;
import lombok.extern.slf4j.Slf4j;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.lazberry.xmaslegacy.RuleManager;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.KeyUtils;

import java.util.UUID;
import java.util.function.Consumer;

@Slf4j
@Components.Include(type = ServerType.GLOBAL)
public class ServerInquiryManager extends AbstractInquirySubscriber implements Initiator {
    private static final NamespacedKey key = KeyUtils.get("inquiry-alert");
    private final InquiryManager inquiryManager;
    private final RuleManager ruleManager;

    @Inject
    public ServerInquiryManager(InquiryManager inquiryManager, RuleManager ruleManager) {
        this.inquiryManager = inquiryManager;
        this.ruleManager = ruleManager;
    }

    @Override
    public void init() {
        subscribeJedisService(this);
    }

    @Override
    public void close() {
        unsubscribeJedisService(this);
    }

    /** Seconds until the player may send again; 0 when they may now. */
    public long cooldownSeconds(Player player) {
        var uuid = player.getUniqueId();
        return inquiryManager.canInquire(uuid) ? 0 : Math.max(1, inquiryManager.getInquiryCooldown(uuid));
    }

    public void sendInquiry(Player player, String message) {
        var uuid = player.getUniqueId();
        if (inquiryManager.canInquire(uuid)) {
            String inquiry = message;
            if (ruleManager.checkBadWords(message)) {
                inquiry = ruleManager.hideBadWords(message);
                InfoUtils.error(player, "욕설이 포함된 문의는 제재될 수 있습니다.");
            }
            inquiryManager.sendInquiry(player.getName(), uuid, inquiry);
	        InfoUtils.info(player, "문의가 접수되었습니다.");
        } else InfoUtils.warn(player, String.format("아직 문의할 수 없습니다. &7(%d초 남음)", (int) inquiryManager.getInquiryCooldown(uuid)));
    }

    public void answerInquiry(Player p, long id, String message) {
        Inquiry inquiry = inquiryManager.getInquiry(id);
        if (inquiry == null) {
            InfoUtils.error(p, "존재하지 않는 문의입니다.");
            return;
        }
        String answer = ruleManager.hideBadWords(message);
        inquiryManager.answerInquiry(id, answer);
        InfoUtils.info(p, "등록된 문의 &e#{}&f를 답변하였습니다.", id);
    }

    @Override
    protected void onInquiryReceived(String playerName, String ticketId) {
        Component alert = ColorUtils.chat("&b#" + ticketId + " &f" + playerName + "님의 문의");
        forEachActiveOperators(p -> {
            if (isAlertBlock(p)) return;
            p.sendMessage(alert);
            p.playSound(p, Sound.ITEM_BOOK_PAGE_TURN, 1.0f, 1.0f);
        });
    }

    @Override
    protected void onInquiryAnswered(UUID userUuid, String ticketId) {
        try {
            long value = Long.parseLong(ticketId);

            String message = String.format("문의 &e#%s&f가 답변되었습니다. &6'/문의함'&f에서 확인하세요.", value);
            OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(userUuid);
            if (offlinePlayer.isOnline() && offlinePlayer.isConnected()) {
                var player = offlinePlayer.getPlayer();
                if (player == null) {
					log.warn("Target player is not valid! Cannot send inquiry alert.");
                    return;
                }
                InfoUtils.info(player, ColorUtils.chat(message));
				inquiryManager.setInquiryRead(userUuid, value);
            }
        } catch (NumberFormatException e) {
            log.error("Failed to send inquiry alert to target player. (id: {})", ticketId);
        }
    }

    public static boolean isAlertBlock(Player p) {
        return Boolean.FALSE.equals(KeyUtils.get(p, key, PersistentDataType.BOOLEAN));
    }

    public static void setAlertState(Player p, boolean value) {
        KeyUtils.set(p, key, value);
    }

    private void forEachActiveOperators(Consumer<Player> consumer) {
        Bukkit.getOnlinePlayers().stream()
                .filter(Player::isValid)
                .filter(Player::isOnline)
		        .filter(p -> Perms.admin(p, "inquiry"))
                .forEach(consumer);
    }
}
