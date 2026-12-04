package org.lazberry.xmaslegacy.blueprint.command;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.blueprint.BluePrint;
import org.lazberry.xmaslegacy.blueprint.BluePrintManager;
import org.lazberry.xmaslegacy.blueprint.BlueprintGrade;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.Perms;
import org.lazberry.xmaslegacy.utils.SubCommand;

import java.util.*;

/** /bp detail &lt;건축물&gt; [price:&lt;가격&gt;] [builder:&lt;제작자&gt;] [grade:&lt;상급|중급|하급&gt;] — any number of tags, in any order. */
public record BlueprintCommandDetail(BluePrintManager manager) implements SubCommand {
	static final List<String> TAGS = List.of("price:", "builder:", "grade:");

	@Override
	public void execute(@NotNull Player player, @NotNull String @NotNull ... args) {
		if (!Perms.admin(player, "blueprint")) {
			InfoUtils.error(player, "명령어를 사용할 권한이 없습니다.");
			return;
		}
		if (args.length < 2) {
			InfoUtils.error(player, "사용법: /bp detail <건축물> [price:<가격>] [builder:<제작자>] [grade:<상급|중급|하급>]");
			return;
		}
		BluePrint bp = manager.getBluePrint(args[1]).orElse(null);
		if (bp == null) {
			InfoUtils.error(player, "존재하지 않는 도면입니다. ({})", args[1]);
			return;
		}
		Parsed parsed = parse(Arrays.copyOfRange(args, 2, args.length));
		parsed.errors().forEach(e -> InfoUtils.error(player, e));
		if (parsed.price() != null) bp.setPrice(parsed.price());
		if (parsed.builder() != null) bp.setBuilder(parsed.builder());
		if (parsed.grade() != null) bp.setFixedGrade(parsed.grade());
		if (parsed.price() != null || parsed.builder() != null || parsed.grade() != null) {
			manager.save(bp);
			InfoUtils.info(player, "도면 &6{}&f을(를) 수정했습니다.", bp.getStructureName());
		}
		InfoUtils.info(player, "&6{}&f - 가격: &6{}$&f, 제작자: &6{}&f, 등급: {}",
				bp.getStructureName(), bp.getPrice(), bp.getBuilder(), bp.getGrade().name());
	}

	record Parsed(Integer price, String builder, BlueprintGrade grade, List<String> errors) {}

	/** Bad tags become messages instead of failing the whole command; a repeated tag keeps the last value. */
	static Parsed parse(String... tags) {
		Integer price = null;
		String builder = null;
		BlueprintGrade grade = null;
		List<String> errors = new ArrayList<>();
		for (String tag : tags) {
			if (tag.isBlank()) continue;
			int colon = tag.indexOf(':');
			String key = colon < 0 ? tag.toLowerCase() : tag.substring(0, colon).toLowerCase();
			String value = colon < 0 ? "" : tag.substring(colon + 1);
			if (value.isBlank()) {
				errors.add("값이 비어 있는 태그입니다: " + tag);
				continue;
			}
			switch (key) {
				case "price" -> {
					try {
						int p = Integer.parseInt(value.replace(",", ""));
						if (p < 0) errors.add("가격은 0 이상이어야 합니다: " + value);
						else price = p;
					} catch (NumberFormatException e) {
						errors.add("가격은 숫자여야 합니다: " + value);
					}
				}
				case "builder" -> builder = value;
				case "grade" -> {
					BlueprintGrade g = BlueprintGrade.parse(value);
					if (g == null) errors.add("등급은 상급, 중급, 하급 중 하나입니다: " + value);
					else grade = g;
				}
				default -> errors.add("모르는 태그입니다: " + key + " (price, builder, grade)");
			}
		}
		return new Parsed(price, builder, grade, errors);
	}
}
