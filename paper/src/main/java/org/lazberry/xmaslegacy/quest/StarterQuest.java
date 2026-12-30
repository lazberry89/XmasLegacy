package org.lazberry.xmaslegacy.quest;

import org.lazberry.xmaslegacy.balance.Balance;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The 9 quests every player does first, in any order. Daily quests stay locked until all are done.
 * Most listen to an advancement that the content already grants each time it is used.
 */
public enum StarterQuest {
	TALK_NPC("첫 인사", Material.EMERALD, "adv", "talk_npc",
			List.of("마을 사람(NPC)에게 말을 걸어보세요.", "필요한 건 대부분 마을 사람들이 알려줍니다."),
			3_000, new Reward(Material.BREAD, 16)),
	CHOOSE_ROLE("직업 선택", Material.WRITABLE_BOOK, "role", null,
			List.of("마법 책을 눌러 직업을 정하세요.", "직업마다 돈을 버는 방법이 다릅니다."),
			5_000, new Reward(Material.COOKED_BEEF, 8)),
	FIRST_SALE("첫 수입", Material.LECTERN, "adv", "use_role_shop",
			List.of("직업 상점에서 물건을 팔아보세요.", "직업이 있어야 팔 수 있습니다."),
			10_000, null),
	OPEN_BAG("내 가방", Material.CHEST, "bag", null,
			List.of("&6/가방&f 으로 개인 저장공간을 열어보세요.", "인벤토리가 가득 차면 보상이 여기로 들어옵니다."),
			2_000, new Reward(Material.CHEST, 4)),
	FIRST_CATALOG("첫 기록", Material.BOOK, "adv", "catalog_first",
			List.of("도감에 처음으로 기록을 남겨보세요.", "모은 기록은 보상으로 돌아옵니다."),
			3_000, new Reward(Material.EXPERIENCE_BOTTLE, 8)),
	FIRST_ENCHANT("기를 깃들이다", Material.ANVIL, "adv", "first_enchant",
			List.of("장비를 처음으로 강화해보세요.", "크리아 사람들은 도구에 기를 깃들입니다."),
			5_000, new Reward(Material.IRON_INGOT, 8)),
	BUY_STOCK("주식 투자자", Material.FLOW_BANNER_PATTERN, "adv", "buy_stock",
			List.of("주식을 한 주 사보세요.", "&6[속보]&f 뉴스를 잘 읽으면 시세가 보입니다."),
			10_000, null),
	VISIT_WILD("설원으로", Material.SPRUCE_SAPLING, "server", "WILD",
			List.of("야생 서버로 나가보세요.", "데일리 퀘스트는 대부분 야생에서 합니다."),
			3_000, new Reward(Material.TORCH, 32)),
	EAT_SUNFLOWER_BREAD("한기에 대적", Material.BREAD, "adv", "consume_sunflower_bread",
			List.of("태양초 빵을 먹어 몸을 녹여보세요.", "추위는 이 세계에서 가장 무서운 적입니다."),
			3_000, new Reward(Material.CAMPFIRE, 2));

	public static final int EXP = 100;

	public record Reward(@NotNull Material material, int amount) {}

	private final String title;
	private final Material icon;
	private final String trigger;
	private final @Nullable String subject;
	private final List<String> description;
	private final Balance.Num money;
	private final @Nullable Reward item;

	StarterQuest(String title, Material icon, String trigger, @Nullable String subject, List<String> description,
			long money, @Nullable Reward item) {
		this.title = title;
		this.icon = icon;
		this.trigger = trigger;
		this.subject = subject;
		this.description = description;
		this.money = Balance.of("quest.starter-money." + name(), money);
		this.item = item;
	}

	public boolean matches(@NotNull String trigger, @NotNull String subject) {
		return this.trigger.equals(trigger) && (this.subject == null || this.subject.equals(subject));
	}

	public @NotNull String id() { return name(); }
	public @NotNull String title() { return title; }
	public @NotNull Material icon() { return icon; }
	public @NotNull List<String> description() { return description; }
	public long money() { return money.getAsInt(); }
	public @Nullable Reward item() { return item; }
}
