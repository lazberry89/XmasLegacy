package org.lazberry.xmaslegacy.region.command;

import org.lazberry.xmaslegacy.utils.Perms;

import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.settings.Alert;
import org.lazberry.xmaslegacy.region.Region;
import org.lazberry.xmaslegacy.region.RegionManager;
import org.lazberry.xmaslegacy.region.RegionPermission;

import java.util.Arrays;
import java.util.stream.Collectors;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.SubCommand;

@Slf4j
public class RegionCommandSetting implements SubCommand {
	private final @NotNull RegionManager rm;

	public RegionCommandSetting(@NotNull RegionManager rm) {
		this.rm = rm;
	}

	@Override
    public void execute(@NotNull Player player, @NotNull String @NotNull ... args) {
        try {
            if (args.length < 3) {
                InfoUtils.error(player, "사용법: /구역 <ID> <설정> <값>");
                return;
            }

            Region region = rm.getRegion(args[0]);
            if (region == null) {
                player.sendMessage(ColorUtils.chat(Alert.RED + " 아이디가 잘못되었습니다!"));
                return;
            }

            if (!Perms.admin(player, "region") && !region.getOwner().equals(player.getUniqueId())) {
                player.sendMessage(ColorUtils.chat(Alert.RED + " 권한이 없습니다!"));
                return;
            }

            boolean isAllow = args[2].equals("허용") || args[2].equalsIgnoreCase("allow");
            boolean isDeny = args[2].equals("차단") || args[2].equalsIgnoreCase("deny") || args[2].equalsIgnoreCase("block");

            RegionPermission permission = RegionPermission.parse(args[1]);
            if (permission == null) {
                InfoUtils.error(player, "유효하지 않은 설정 종류입니다. ({})", Arrays.stream(RegionPermission.values())
                        .map(RegionPermission::getDisplayName).collect(Collectors.joining("/")));
                return;
            }
            if (!isAllow && !isDeny) {
                InfoUtils.error(player, "유효하지 않은 값입니다. (허용/차단)");
                return;
            }
            region.setAllowed(permission, isAllow);
            player.sendMessage(ColorUtils.chat((isAllow ? Alert.GREEN : Alert.YELLOW) + " "
                    + permission.getDisplayName() + "을(를) " + (isAllow ? "허용" : "차단") + "했습니다."));
                rm.save();
        } catch (Exception e) {
            log.error("Exception occurred while executing Region Setting Command.", e);
        }
    }
}
