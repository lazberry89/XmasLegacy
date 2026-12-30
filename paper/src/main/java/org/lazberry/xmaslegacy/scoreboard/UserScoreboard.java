package org.lazberry.xmaslegacy.scoreboard;

import io.th0rgal.oraxen.utils.AdventureUtils;
import lombok.extern.slf4j.Slf4j;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Task;
import org.lazberry.xmaslegacy.knockout.KnockoutPlayer;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.party.PartyManager;
import org.lazberry.xmaslegacy.plugin.Tasks;
import org.lazberry.xmaslegacy.user.User;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.BoardUtils;
import org.lazberry.xmaslegacy.utils.ProxyBukkit;
import org.lazberry.xmaslegacy.utils.ServerUtils;
import org.lazberry.xmaslegacy.utils.FloodgateUtils;
import org.lazberry.xmaslegacy.utils.UserHandler;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.ServerType;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Task
@Components.Exclude(type = ServerType.LOBBY)
public class UserScoreboard implements Tasks {
	/** In a party the own board and the party's take turns, this many ticks each. */
	private static final int TURN = 20 * 7;

	private final @NotNull PartyManager pm;
	private final @NotNull UserManager um;
	private @Nullable BukkitTask task;

	@Inject
	public UserScoreboard(@NotNull UserManager um, @NotNull PartyManager pm) {
		this.pm = pm;
		this.um = um;
	}

	@Override
	public void startTask(@NotNull XmasLegacy plugin) {
		if (this.task != null) return;
		this.task = Bukkit.getScheduler().runTaskTimer(plugin, () ->
			Bukkit.getOnlinePlayers().stream()
					.filter(Objects::nonNull)
					.filter(Entity::isValid)
				.forEach(p -> {
				var user = um.getUser(p.getUniqueId());
				if (user == null) return;
				if (user.isShowBoard()) this.updateUserBoard(p);
			}), 0L, 10L);
	}

	@Override
	public void stopTask() {
		if (this.task == null) return;
		this.task.cancel();
		this.task = null;
	}

	public void updateUserBoard(@NotNull Player player) {
		User user = um.getUser(player.getUniqueId());
		if (user == null) {
			UserHandler.sendReloadNotice(player);
			log.error("Tried to create user board with null User!");
			return;
		}
		var party = pm.getParty(player.getUniqueId());
		if (party == null || Bukkit.getCurrentTick() / TURN % 2 == 0) {
			BoardUtils.getOrCreate(player, soloTitle(player), b -> {
				b.setLine(1, ColorUtils.chat(""));
				b.setLine(2, ColorUtils.chat("&6&l소지금&f " + user.getDollars() + " &6$"));
				b.setLine(3, ColorUtils.chat(""));
				b.setLine(4, ColorUtils.chat("&6&l경험치&f " + user.getExp() + " &c(" + user.getLevel() + ")"));
				b.setLine(5, ColorUtils.chat(""));
				var role = user.getRole();
				b.setLine(6, ColorUtils.chat("&6&l직업&f " + role.getKor()));
				b.setLine(7, ColorUtils.chat(""));
				b.setLine(8, ColorUtils.chat("&6&l마스터리&f " + user.getRoleExp() + " &6Rxp"));
				b.setLine(9, ColorUtils.chat(""));
				int line = 10;
				if (ServerUtils.is(ServerType.WILD)) b.setLine(line++, IceLogo().appendSpace().append(iceStateBar(user))); // the cold is only there
				b.setLine(line++, SinLogo().appendSpace().append(sinStateBar(user)));

				for (int i = line; i < 15; i++) {
					b.removeLine(i);
				}
			});
		} else {
			List<UUID> partyUsers = party.getMembers();
			BoardUtils.getOrCreate(player, ColorUtils.chat("&6&l[ PARTY ]"), b -> {
				int line = 1;

				for (UUID member : partyUsers) {
					if (line > 14) break;
					Player memberPlayer = Bukkit.getPlayer(member);
					var elsewhere = memberPlayer == null ? ProxyBukkit.find(member) : null;
					String nameStr = memberPlayer != null ? memberPlayer.getName() : elsewhere != null ? elsewhere.name() : "&k???";

					String leaderPrefix = "";
					if (member.equals(party.getLeader())) leaderPrefix = "&7&l[&6★&7&l]";
					b.setLine(line++, ColorUtils.chat(leaderPrefix + "&e" + nameStr));

					if (memberPlayer != null && memberPlayer.isOnline()) b.setLine(line++, healthBar(memberPlayer));
					else if (elsewhere != null) b.setLine(line++, ColorUtils.chat("&7&l[&b" + serverName(elsewhere.server()) + "&7&l]"));
					else b.setLine(line++, ColorUtils.chat("&7&l[&c오프라인&7&l]"));

					if (line <= 14) b.setLine(line++, ColorUtils.chat(" "));
				}
				for (int i = line; i <= 14; i++) {
					b.removeLine(i);
				}
			});
		}
	}

	private static @NotNull String serverName(@NotNull String server) {
		return switch (ServerType.getServerType(server)) {
			case MAIN -> "메인";
			case WILD -> "야생";
			case LOBBY -> "로비";
			default -> server;
		};
	}

	/**
	 * Animated Oraxen glyph (XmasResourcePack/oraxen, sidebar_snow): snow draped over the title row, snowfall below.
	 * Shifts make it advance exactly 100px and cover the box's 2px padding on both sides.
	 */
	private static final String SNOW_TITLE = "<white><shift:-2><glyph:sidebar_snow><shift:-3>";

	private @NotNull Component soloTitle(@NotNull Player player) {
		// Bedrock gets no Java resource pack; without Oraxen the glyph tag can't be resolved
		if (FloodgateUtils.isFloodgate(player) || !Bukkit.getPluginManager().isPluginEnabled("Oraxen"))
			return ColorUtils.chat("&6&l" + player.getName());
		return AdventureUtils.MINI_MESSAGE.deserialize(SNOW_TITLE);
	}

	private @NotNull Component IceLogo() {
		return ColorUtils.chat("&7&l[&b❄&7&l]");
	}
	private @NotNull Component SinLogo() {
		return ColorUtils.chat("&7&l[&c⚠&7&l]");
	}

	private @NotNull Component sinStateBar(User user) {
		int point = user.getSinPoints();
		int max = 100;

		int filledCount = Math.clamp(point * 10 / max, 0, 10);
		int emptyCount = 10 - filledCount;

		StringBuilder bar = new StringBuilder("&7&l[&r");
		String color = "&c";

		if (filledCount > 0) {
			bar.append(color);
			bar.repeat("■", filledCount);
		}

		if (emptyCount > 0) {
			bar.append("&7");
			bar.repeat("■", emptyCount);
		}
		bar.append("&7&l]");
		return ColorUtils.chat(bar.toString());
	}

	private @NotNull Component healthBar(@NotNull Player player) {
		double health = player.getHealth();
		var maxHealthAttribute = player.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH);
		double maxHealth = (maxHealthAttribute != null) ? maxHealthAttribute.getValue() : 20.0;

		int filledCount = Math.clamp((int) ((health / maxHealth) * 10), 0, 10);
		int emptyCount = 10 - filledCount;

		StringBuilder bar = new StringBuilder("&7&l[&r");
		String color = KnockoutPlayer.isKnockedOut(player) ? "&e" : "&c";

		if (filledCount > 0) {
			bar.append(color);
			bar.repeat("■", filledCount);
		}

		if (emptyCount > 0) {
			bar.append("&7");
			bar.repeat("■", emptyCount);
		}
		bar.append("&7&l]");
		return ColorUtils.chat(bar.toString());
	}

	private @NotNull Component iceStateBar(@NotNull User user) {
		int icing = user.getIcingState();

		int filledCount = Math.clamp(icing / 10, 0, 10);
		int emptyCount = 10 - filledCount;

		StringBuilder bar = new StringBuilder("&7&l[&r");

		if (filledCount > 0) {
			bar.append("&b");
			bar.repeat("■", filledCount);
		}

		if (emptyCount > 0) {
			bar.append("&7");
			bar.repeat("■", emptyCount);
		}
		bar.append("&7&l]");
		return ColorUtils.chat(bar.toString());
	}
}
