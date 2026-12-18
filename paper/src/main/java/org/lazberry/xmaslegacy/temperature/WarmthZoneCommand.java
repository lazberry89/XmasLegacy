package org.lazberry.xmaslegacy.temperature;

import org.bukkit.Chunk;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Commands;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.Perms;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Admin: /온기구역 설정 (등급) [반경] | 삭제 [반경] | 목록. Zones are whole chunks around the admin and never expire. */
@Commands(command = "온기구역")
@Components.Include(type = ServerType.MAIN)
public class WarmthZoneCommand implements CommandExecutor, TabCompleter {
	private static final String SET = "설정", REMOVE = "삭제", LIST = "목록";
	/** Chunks each way; 4 is a 9x9 chunk square, already 144 blocks wide. */
	private static final int MAX_RADIUS = 4;

	private final WarmthManager manager;

	@Inject
	public WarmthZoneCommand(WarmthManager manager) {
		this.manager = manager;
	}

	@Override
	public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		if (!(sender instanceof Player p)) return true;
		if (!Perms.admin(p, "warmth")) {
			InfoUtils.error(p, "권한이 없습니다!");
			return true;
		}
		if (args.length >= 2 && args[0].equals(SET)) {
			WarmthLevel level = Arrays.stream(WarmthLevel.values()).filter(l -> l.name().equalsIgnoreCase(args[1])).findFirst().orElse(null);
			Integer radius = radius(p, args, 2);
			if (level == null) InfoUtils.error(p, "등급은 WARM, HIGH, AVERAGE, LOW 중 하나예요.");
			else if (radius != null) {
				int done = 0, taken = 0;
				for (Chunk c : around(p, radius)) {
					if (manager.setPermanent(c, level)) done++;
					else taken++;
				}
				InfoUtils.info(p, "청크 " + done + "개를 " + level.name() + " 온기 구역으로 정했습니다.");
				if (taken > 0) InfoUtils.warn(p, taken + "개는 다른 월드의 같은 좌표 청크가 이미 온기 구역이라 건너뛰었습니다.");
			}
		} else if (args.length >= 1 && args[0].equals(REMOVE)) {
			Integer radius = radius(p, args, 1);
			if (radius != null) {
				int done = 0;
				for (Chunk c : around(p, radius)) if (manager.remove(c)) done++;
				InfoUtils.info(p, "온기 구역 청크 " + done + "개를 지웠습니다.");
			}
		} else if (args.length == 1 && args[0].equals(LIST)) {
			var zones = manager.getZones();
			if (zones.isEmpty()) InfoUtils.info(p, "온기 구역이 없습니다.");
			for (WarmthZone z : zones) {
				int x = (int) z.getId(), cz = (int) (z.getId() >> 32);
				InfoUtils.info(p, z.getWorld().getName() + " &7(" + (x << 4) + ", " + (cz << 4) + ") &f" + z.getLevel().name()
						+ (z.getExpiresAt() == 0 ? " &a영구" : " &7구독"));
			}
		} else InfoUtils.error(p, "사용법: /온기구역 설정 (WARM|HIGH|AVERAGE|LOW) [반경 0~" + MAX_RADIUS + "] | 삭제 [반경] | 목록");
		return true;
	}

	/** @return null after telling the player, if the radius is not a number in range; 0 when not given. */
	private static Integer radius(Player p, String[] args, int index) {
		if (args.length <= index) return 0;
		try {
			int r = Integer.parseInt(args[index]);
			if (r >= 0 && r <= MAX_RADIUS) return r;
		} catch (NumberFormatException ignored) {}
		InfoUtils.error(p, "반경은 0~" + MAX_RADIUS + " 사이 숫자예요. (청크 단위, 0이면 지금 서 있는 청크만)");
		return null;
	}

	private static List<Chunk> around(Player p, int radius) {
		Chunk center = p.getChunk();
		List<Chunk> chunks = new ArrayList<>();
		for (int dx = -radius; dx <= radius; dx++)
			for (int dz = -radius; dz <= radius; dz++)
				chunks.add(p.getWorld().getChunkAt(center.getX() + dx, center.getZ() + dz));
		return chunks;
	}

	@Override
	public @NotNull List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		if (!Perms.admin(sender, "warmth")) return List.of();
		if (args.length == 1) return List.of(SET, REMOVE, LIST);
		if (args.length == 2 && args[0].equals(SET)) return Arrays.stream(WarmthLevel.values()).map(Enum::name).toList();
		return List.of();
	}
}
