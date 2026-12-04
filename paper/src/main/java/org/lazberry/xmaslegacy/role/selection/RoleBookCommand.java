package org.lazberry.xmaslegacy.role.selection;

import org.bukkit.Color;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Commands;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.magic.MagicBook;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.KeyUtils;
import org.lazberry.xmaslegacy.utils.Perms;

/** /직업책 puts the job book (opens the job window) on the block you look at; /직업책 삭제 removes it. Admins. */
@Commands(command = "직업책")
@Components.Include(type = ServerType.MAIN)
public class RoleBookCommand implements CommandExecutor {
	static final NamespacedKey KEY = KeyUtils.get("role_book");
	private static final String MODEL = "magicbookopened_v3";

	@Override
	public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
		if (!(sender instanceof Player p)) return true;
		if (!Perms.admin(p, "magic")) {
			InfoUtils.error(p, "관리자용 명령어에요!");
			return true;
		}
		if (args.length > 0 && args[0].equals("삭제")) {
			var books = MagicBook.entities(KEY);
			books.forEach(Entity::remove);
			InfoUtils.info(p, "직업책을 삭제했어요. ({}개)", books.size());
			return true;
		}
		if (!MagicBook.entities(KEY).isEmpty()) {
			InfoUtils.error(p, "직업책이 이미 있어요. &6/직업책 삭제&f 후 다시 만들어주세요.");
			return true;
		}
		Block target = p.getTargetBlockExact(10);
		if (target == null) {
			InfoUtils.error(p, "블록을 보고 사용해주세요!");
			return true;
		}
		MagicBook.spawn(target.getLocation(), p.getYaw(), KEY, MODEL, Color.YELLOW, "&e&l직업 선택");
		InfoUtils.info(p, "직업책을 만들었어요.");
		return true;
	}
}
