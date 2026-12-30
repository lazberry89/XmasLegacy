package org.lazberry.xmaslegacy.wild;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.role.shop.role.farmer.guide.BookLayout;
import org.lazberry.xmaslegacy.role.shop.role.farmer.guide.BookLayout.Section;
import org.lazberry.xmaslegacy.utils.BookUtils;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ItemBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * What a player reads on their first day in the wild: how the world froze, then how to live in it.
 * The numbers are copied from wild/frozen, icing, airdrop and MaterialRecipeManager: change them here too.
 */
public final class WildGuideBook {
	private static final String TITLE = "크리아 야생 기록"; // plain: Oraxen fails on color codes in a book's title
	private static final int FIRST_PAGE = 3; // after the cover and the contents

	private static final String HINT = "&8차례 (누르면 이동)";

	private WildGuideBook() {}

	private static final Section COVER = new Section("&1&l" + TITLE, List.of(
			"&8마을 밖으로 나서는 이에게",
			"",
			"&0앞쪽에는 세계가 얼어붙은 이야기를, 뒤쪽에는 야생에서 살아남는 법을 적었다.",
			"",
			"&0추위는 서두르는 사람부터 데려간다. 천천히 읽어 두자."));

	/** One section is one page; those with a title begin a chapter. */
	static final List<Section> PAGES = List.of(
			new Section("1. 봄을 붙든 사람들", List.of(
					"&0고대 대백야 시대, 세계에는 아직 봄이 있었다.",
					"",
					"&0꽃이 피고 강이 흘렀지만 기온은 해마다 낮아졌다. 빙하기가 다가오고 있었다.")),
			new Section(null, List.of(
					"&0과학자들은 봄을 떠나보내지 않기로 했다.",
					"",
					"&0모든 수단을 쏟아부어, 추위를 온기로 바꿀 장치를 만들었다.",
					"",
					"&8그 계획의 이름은 어느 기록에서나 지워져 있다.")),
			new Section("2. 실패한 실험", List.of(
					"&0장치가 깨어난 날, 봄은 오지 않았다.",
					"",
					"&0붙잡아 둔 추위가 한꺼번에 터져 나왔다. 막으려던 빙하기를 제 손으로 앞당긴 것이다.")),
			new Section(null, List.of(
					"&0숲이 먼저 잿빛으로 바랬다. 짐승이 하나둘 사라지고 사람도 빠르게 줄었다.",
					"",
					"&0100년 뒤, 인간의 문명은 흔적도 없이 사라졌다.")),
			new Section(null, List.of(
					"&0그래도 살아남은 이들이 있었다. 그들이 세운 마을이 &1크리아&0다.",
					"",
					"&0과학을 잃은 그들은 &1기&0를 익혀 도구에 깃들였고, 일을 나누어 서로를 도왔다.")),
			new Section(null, List.of(
					"&0그러나 추위는 끝나지 않았다.",
					"",
					"&0세계는 지금도 조금씩 얼어붙는 중이다.",
					"",
					"&0마을 밖 야생에 나가면 그 끝자락이 보인다.")),
			new Section("3. 프로즌 미스트", List.of(
					"&0실험이 터뜨린 마력은 흩어지지 않았다. 안개가 되어 땅 위에 눌어붙었다.",
					"",
					"&0사람들은 그 안개를 &3프로즌 미스트&0라 부른다.")),
			new Section(null, List.of(
					"&0안개 속은 한낮에도 어둑하다. 풀은 잿빛이고, 하늘에는 거대한 얼음 조각이 떠 있다.",
					"",
					"&8바람 사이로 비명이 들려도 따라가지 말 것.")),
			new Section("4. 변종 프로즌", List.of(
					"&0마력은 땅속에도 스며들어 오래 고였다. 그 안에서 무언가가 눈을 떴다.",
					"",
					"&0마력이 빚어낸 변종, &3프로즌&0이다.")),
			new Section(null, List.of(
					"&0프로즌은 땅속에 잠들어 있다. 깨어나면 도끼를 들고 얼음전사를 거느린다.",
					"",
					"&8그 몸이 부서졌다고 해서 끝났다고 믿지 말 것.")),
			new Section(null, List.of(
					"&0안개 속에서 얼어 죽은 사람은 편히 잠들지 못한다.",
					"",
					"&0갈비뼈 안에 프로즌의 심장 조각이 박힌 채 떠돈다. &3서리 망령&0이다.")),
			new Section("5. 얼어붙은 엔드", List.of(
					"&0엔드는 이 세계가 언젠가 닿게 될 미래다.",
					"",
					"&0그리고 그 미래는 이미 얼어붙어 있다.")),
			new Section(null, List.of(
					"&0그곳의 군주는 본래 엔더 드래곤이었다.",
					"",
					"&0그러나 얼어붙은 드래곤과 싸워 패했다. 지금 엔드의 군주는 &3서리 드래곤&0이다.")),
			new Section(null, List.of(
					"&0서리 드래곤이 다스리는 미래에는 봄이 없다.",
					"",
					"&0크리아 사람들은 믿는다. 미래의 겨울을 끝내는 날, 지금의 겨울도 끝낼 수 있다고.")),
			new Section("6. 한기", List.of(
					"&0안개 속에서는 한기 수치가 100에서 3초마다 1씩 줄어든다.",
					"",
					"&0눈보라를 맞으면 2씩 줄어든다.",
					"",
					"&4땅을 파고 들어가도 피할 수 없다.")),
			new Section(null, List.of(
					"&020 이하: 몸이 얼기 시작한다.",
					"",
					"&40: 빙결 저주가 3초마다 목숨을 깎는다.",
					"",
					"&0좌표 0, 0에서 1000블록 안에는 안개가 없다. 멀리 갈수록 많아진다.")),
			new Section(null, List.of(
					"&2몸을 녹이는 법",
					"",
					"&0- 안개 밖: 3초마다 5 회복",
					"&0- 태양초 빵: 먹으면 10~15 회복",
					"&0- 서리 망령 처치: 5 회복")),
			new Section("7. 얼어붙은 심장", List.of(
					"&0서리 망령은 안개 낀 땅에서 낮에도 나온다. 쓰러뜨리면 가끔 얼어붙은 심장 조각을 떨어뜨린다.",
					"",
					"&8아무도 보지 않을 때 다가온다.")),
			new Section(null, List.of(
					"&2얼어붙은 심장 조합",
					"&0가운데: 다이아몬드",
					"&0상하좌우: 심장 조각 4개",
					"&0모서리: 프리즘 조각 4개",
					"",
					"&8프리즘 조각은 강화 재료 상점과 보급 상자에서 구한다.")),
			new Section("8. 프로즌 깨우기", List.of(
					"&0얼어붙은 심장을 안개 낀 땅의 바닥에 던지면 프로즌이 깨어난다.",
					"",
					"&0넓고 평평하며 하늘이 트인 곳이어야 한다.")),
			new Section(null, List.of(
					"&0소환한 사람과 그 파티원만 싸울 수 있다. (최대 4명)",
					"",
					"&0봉인이 닫히기 전에 눈보라 고리 안에 있어야 한다.",
					"",
					"&4닫히면 싸움이 끝날 때까지 나갈 수 없다.")),
			new Section(null, List.of(
					"&0얼음전사가 살아 있는 동안 프로즌은 다치지 않는다. 얼음전사부터 모두 쓰러뜨리자.",
					"",
					"&0내려찍기는 위를 보고 방패를 들어야 막는다.",
					"",
					"&4파티가 모두 쓰러지면 프로즌은 사라지고 심장도 돌아오지 않는다.")),
			new Section(null, List.of(
					"&0프로즌을 쓰러뜨리면 함께 싸운 사람마다 &3프로즌의 마력&0과 &5초월석&0을 1~2개씩 얻는다.",
					"",
					"&0마력은 엔더의 눈을 만드는 재료이고, 초월석은 초월한 장비에 쓴다.")),
			new Section("9. 엔더의 눈", List.of(
					"&0옛 조합법은 이제 통하지 않는다.",
					"",
					"&2새 조합 (세로 한 줄)",
					"&0위: 블레이즈 가루",
					"&0가운데: 엔더 진주",
					"&0아래: 프로즌의 마력",
					"",
					"&0한 번에 1개가 나온다.")),
			new Section(null, List.of(
					"&0안개 낀 땅에는 엔더맨이 없다. 엔더 진주는 다른 땅에서 구하자.",
					"",
					"&0엔드의 얼음 수정이 남아 있는 동안 서리 드래곤은 다치지 않는다.")),
			new Section("10. 야생 살림", List.of(
					"&2보급 상자",
					"&030분마다 하늘에서 떨어진다.",
					"&0좌표는 채팅에 나온다. x와 z 모두 -500에서 500 사이다.")),
			new Section(null, List.of(
					"&2주민 상점 (우클릭)",
					"&0농부: 농부 상점",
					"&0어부: 어부 상점",
					"&0석공, 갑옷 제조인: 광부 상점",
					"&0도살자, 가죽 세공인, 화살 제조인: 사냥꾼 상점")),
			new Section(null, List.of(
					"&0기를 다듬고, 동료를 모으고, 온기를 아껴라.",
					"",
					"&0봄은 되찾으러 가는 사람에게만 돌아온다.",
					"",
					"&8- 크리아 마을에서")));

	/** The pages as {@code &} text, without the links of the contents. */
	static List<String> texts() {
		List<Section> all = new ArrayList<>(List.of(COVER, new Section(null, contents())));
		for (Section page : PAGES) all.add(page.title() == null ? page : new Section("&1&l" + page.title(), page.paragraphs()));
		return BookLayout.paginate(all);
	}

	private static List<String> contents() {
		List<String> lines = new ArrayList<>(List.of(HINT));
		for (int i = 0; i < PAGES.size(); i++) if (PAGES.get(i).title() != null) lines.add(entry(i));
		return lines;
	}

	/** With its page number, because Bedrock's book has no links. */
	private static String entry(int i) {
		return "&1" + PAGES.get(i).title() + " &8" + (i + FIRST_PAGE);
	}

	static List<Component> pages() {
		List<Component> pages = new ArrayList<>(texts().stream().map(ColorUtils::chat).toList());
		var linked = Component.text().append(ColorUtils.chat(HINT));
		for (int i = 0; i < PAGES.size(); i++)
			if (PAGES.get(i).title() != null) linked.appendNewline().append(ColorUtils.chat(entry(i)).clickEvent(ClickEvent.changePage(i + FIRST_PAGE)));
		pages.set(1, linked.build());
		return pages;
	}

	public static @NotNull ItemStack create() {
		ItemStack book = ItemBuilder.of(XmasLegacy.getInstance(), Material.WRITTEN_BOOK)
				.name(ColorUtils.chat(ColorUtils.gradient(TITLE, true, "#8FD3FF", "#E8F7FF")))
				.lore(ColorUtils.chat("&7세계가 얼어붙은 이야기와"), ColorUtils.chat("&7야생에서 살아남는 법이 적혀 있다."))
				.hideAllFlags()
				.build();
		return BookUtils.create(book, Component.text("크리아 마을"), Component.text(TITLE), pages().toArray(Component[]::new));
	}
}
