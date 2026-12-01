package org.lazberry.xmaslegacy.rank.command;

import org.bukkit.FluidCollisionMode;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.rank.RankType;
import org.lazberry.xmaslegacy.rank.board.RankBoard;
import org.lazberry.xmaslegacy.rank.board.RankBoardManager;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.ParseEnum;
import org.lazberry.xmaslegacy.utils.SubCommand;

public record BoardCommandSpawn(RankBoardManager boardManager) implements SubCommand {

    @Override
    public void execute(@NotNull Player player, @NotNull String @NotNull ... args) {
        if (args.length >= 3) {
            String value = args[1].toUpperCase();
            RankType type = ParseEnum.of(RankType.class).parse(value);
            if (type == null) {
                InfoUtils.error(player, "올바른 랭크 타입이 아닙니다. ('{}')", value);
                return;
            }
            int limit;
            try {
                limit = Integer.parseInt(args[2]);
            } catch (NumberFormatException e) {
                InfoUtils.error(player, "올바른 숫자를 입력해주세요. ('{}')", args[2]);
                return;
            }
            if (limit < 1 || limit > 20) {
                InfoUtils.error(player, "표시 인원은 1~20명이어야 합니다.");
                return;
            }
            var eye = player.getEyeLocation();
            var hit = eye.getWorld().rayTraceBlocks(eye, eye.getDirection(), 10, FluidCollisionMode.NEVER, true);
            if (hit == null || hit.getHitBlockFace() == null) {
                InfoUtils.error(player, "랭킹보드를 붙일 블록을 바라봐주세요. (10블록 이내)");
                return;
            }
            var location = RankBoard.mount(eye.getWorld(), hit.getHitPosition(), hit.getHitBlockFace(), player.getFacing());
            if (boardManager.createRankBoard(type, location, limit)) InfoUtils.info(player, "랭킹보드를 생성했습니다.");
            else InfoUtils.error(player, "랭킹보드를 표시했지만 저장하지 못했습니다. 재시작하면 사라집니다.");
        } else InfoUtils.error(player, "사용법: /board spawn <종류> <인원>");
    }
}
