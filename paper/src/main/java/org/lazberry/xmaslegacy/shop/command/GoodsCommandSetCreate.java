package org.lazberry.xmaslegacy.shop.command;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.shop.showcase.ShowCaseManager;
import org.lazberry.xmaslegacy.shop.showcase.ShowCaseSetInterface;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.SubCommand;

import java.util.Arrays;
import java.util.List;

/** goods setcreate <set> <goods...>: makes a set; used again with the same name it adds to it. The first goods are displayed. */
public record GoodsCommandSetCreate(ShowCaseManager showCaseManager) implements SubCommand {

	@Override
	public void execute(@NotNull Player player, @NotNull String @NotNull ... args) {
		if (args.length < 3) {
			InfoUtils.error(player, "/goods setcreate <세트이름> <상품...>");
			return;
		}
		String name = args[1];
		if (name.contains(".")) { // a dot would split the config key
			InfoUtils.error(player, "세트 이름에는 점(.)을 쓸 수 없습니다.");
			return;
		}
		List<String> names = Arrays.asList(args).subList(2, args.length);
		var goods = showCaseManager.getGoodsNames();
		if (goods.contains(name)) {
			InfoUtils.error(player, "같은 이름의 상품이 이미 있습니다. &6({})", name);
			return;
		}
		List<String> unknown = names.stream().filter(n -> !goods.contains(n)).toList();
		if (!unknown.isEmpty()) {
			InfoUtils.error(player, "존재하지 않는 상품입니다. &6({})", String.join(", ", unknown));
			return;
		}
		if (!showCaseManager.addToSet(name, names)) {
			InfoUtils.error(player, "한 세트에는 {}개까지 넣을 수 있습니다.", ShowCaseSetInterface.MAX_GOODS);
			return;
		}
		InfoUtils.info(player, "세트에 등록했습니다. &6({}, 총 {}개)", name, showCaseManager.getSetSize(name));
	}
}
