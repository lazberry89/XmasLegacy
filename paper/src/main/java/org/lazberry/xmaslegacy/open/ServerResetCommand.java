package org.lazberry.xmaslegacy.open;

import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.JedisService;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Commands;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.utils.ColorUtils;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.util.concurrent.ThreadLocalRandom;

/**
 * OP or console: /서버초기화, then /서버초기화 확인 (code) within a minute.
 * Kicks everyone, stops main and wild, and leaves a marker so each wipes its user data on its next start
 * ({@link ServerResetter}). Wiping while running is not safe: managers write what they hold in memory when they stop.
 */
@Slf4j
@Commands(command = "서버초기화")
@Components.Include(type = ServerType.MAIN)
public class ServerResetCommand implements CommandExecutor {
	private static final long CONFIRM_MILLIS = 60_000;
	static final ServerType[] SERVERS = {ServerType.MAIN, ServerType.WILD};

	private final XmasLegacy plugin;
	private String code;
	private long codeUntil;

	@Inject
	public ServerResetCommand(XmasLegacy plugin) {
		this.plugin = plugin;
	}

	@Override
	public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		if (!sender.isOp()) {
			sender.sendMessage(ColorUtils.chat("&cOP만 쓸 수 있습니다."));
			return true;
		}
		if (args.length == 2 && args[0].equals("확인")) {
			if (code == null || System.currentTimeMillis() > codeUntil || !code.equals(args[1])) {
				sender.sendMessage(ColorUtils.chat("&c확인 코드가 틀렸거나 만료되었습니다. /서버초기화 부터 다시 해 주세요."));
				return true;
			}
			code = null;
			start(sender);
			return true;
		}
		code = String.valueOf(ThreadLocalRandom.current().nextInt(1000, 10000));
		codeUntil = System.currentTimeMillis() + CONFIRM_MILLIS;
		sender.sendMessage(ColorUtils.chat("""
				&c&l[서버 초기화] &f되돌릴 수 없는 작업입니다. 지워지는 것:
				&7- 유저 DB(유저·가방·도감·칭호·도전과제·별칭 신청·문의·추천), HuskSync 인벤토리·코스튬
				&7- Redis 유저 캐시·랭킹·파티·문의, 월드의 플레이어 파일(main·wild·lobby), 구역·데스박스
				&7- OP, 화이트리스트, LuckPerms 유저 권한(main·wild)
				&7남는 것: 후원 결제 기록, 도감 틀, 추천 보상, 공지, 그룹 권한, 설정 파일, 차단 목록
				&e모두 내보낸 뒤 main과 wild가 꺼지고, 다시 켜질 때 지워집니다. 지운 데이터는 backups 폴더에 남습니다.
				&f계속하려면 1분 안에: &e/서버초기화 확인 """ + code));
		return true;
	}

	private void start(CommandSender sender) {
		File root = ServerResetter.networkRoot(plugin);
		String stamp = LocalDateTime.now().toString();
		for (ServerType server : SERVERS) {
			File folder = new File(root, server.getName() + "/plugins/XmasLegacy");
			if (!folder.isDirectory()) {
				sender.sendMessage(ColorUtils.chat("&c" + folder + " 폴더가 없어 " + server.getName() + " 는 초기화하지 않습니다."));
				continue;
			}
			try {
				Files.writeString(new File(folder, ServerResetter.MARKER).toPath(), stamp);
			} catch (IOException e) {
				sender.sendMessage(ColorUtils.chat("&c" + server.getName() + " 초기화 표시를 남기지 못해 중단합니다: " + e.getMessage()));
				return;
			}
		}
		log.warn("[ServerReset] {} started the server reset.", sender.getName());
		Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
			try {
				JedisService.sadd(ServerState.RESET_PENDING, java.util.Arrays.stream(SERVERS).map(ServerType::getName).toArray(String[]::new));
				JedisService.removeKey(ServerState.OPEN);
				JedisService.publish(ServerState.CHANNEL, ServerState.MSG_RESET);
				sender.sendMessage(ColorUtils.chat("&e초기화를 시작했습니다. main과 wild가 5초 뒤 꺼집니다. 다시 켜면 데이터를 지우고, 그동안 프록시는 접속을 막습니다."));
			} catch (Exception e) {
				sender.sendMessage(ColorUtils.chat("&cRedis에 알리지 못했습니다: " + e.getMessage() + " 표시 파일은 남았으니 main과 wild를 직접 재시작하면 지워집니다."));
				log.error("[ServerReset] Could not announce the reset.", e);
			}
		});
	}
}
