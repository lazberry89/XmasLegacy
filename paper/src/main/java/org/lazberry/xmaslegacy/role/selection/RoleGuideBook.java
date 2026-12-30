package org.lazberry.xmaslegacy.role.selection;

import org.lazberry.xmaslegacy.balance.Balance;
import org.lazberry.xmaslegacy.role.passive.listeners.HunterPassiveListener.Bounty;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.roles.ServerRoles;
import org.lazberry.xmaslegacy.utils.BookUtils;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ItemBuilder;

import java.util.Arrays;

/**
 * 직업을 고르면 한 권 주는 직업 설명서. 내용은 role/passive/listeners 의 패시브를 그대로 옮긴 것이라
 * 패시브가 바뀌면 여기도 고쳐야 한다. 수치는 roles.yml 로 바뀌므로 고정값(사냥꾼 30%, 정수 10%)만 적는다.
 */
public final class RoleGuideBook {
	private RoleGuideBook() {}

	public static ItemStack of(ServerRoles role) {
		ItemStack book = ItemBuilder.of(XmasLegacy.getInstance(), Material.WRITTEN_BOOK)
				.name(ColorUtils.chat("&e&l" + role.getKor() + " 설명서"))
				.lore(ColorUtils.chat("&7" + role.getKor() + " 직업의 능력과 성장 방법이 적혀 있다."))
				.hideAllFlags()
				.build();
		Component[] pages = Arrays.stream(pages(role)).map(ColorUtils::chat).toArray(Component[]::new);
		return BookUtils.create(book, ColorUtils.chat("&c라즈베리"), ColorUtils.chat("&e&l" + role.getKor() + " 설명서"), pages);
	}

	private static final String COMMON = """
			&0&l[ 직업 공통 안내 ]

			&8■ &1직업 경험치
			&8직업 활동을 하면 화면 아래에
			&6직업 경험치 +N&8 이 뜹니다.
			&8경험치를 모아 직업을
			&8성장시킬 수 있습니다.

			&8■ &1능력 적용
			&8모든 능력은 별도 조작 없이
			&8직업 활동 중 자동으로
			&8발동합니다.
			""";

	private static String[] pages(ServerRoles role) {
		return switch (role) {
			case FARMER -> new String[]{"""
					&0&l[ &2농부&0&l ]

					&8농사로 성장하는 직업입니다.
					&8작물을 기르고 수확할수록
					&8더 많은 보상을 얻습니다.

					&8■ &1판매
					&8작물을 판매할 때
					&8추가금을 받습니다.
					""", """
					&0&l[ 농부 능력 ]

					&2■ 풍작
					&8다 자란 작물을 수확하면
					&8작물이 추가로 떨어지고
					&8경험치를 얻습니다.
					&7(덜 자란 작물은 제외)

					&2■ 비옥한 손
					&8작물을 심으면 확률적으로
					&8바로 몇 단계 자라거나
					&8한 번에 다 자랍니다.
					&8심을 때 경험치도 얻습니다.
					""", """
					&0&l[ 농부 능력 ]

					&2■ 사뿐한 발걸음
					&8농사 땅(경작지)을 밟아도
					&8흙으로 망가지지 않습니다.
					""", COMMON};
			case MINER -> new String[]{"""
					&0&l[ &7광부&0&l ]

					&8광물을 캐며 성장하는
					&8직업입니다.

					&8■ &1판매
					&8광물을 판매할 때
					&8추가금을 받습니다.
					""", """
					&0&l[ 광부 능력 ]

					&7■ 광맥 수확
					&8광석을 캐면 돌(심층암,
					&8네더랙)이 추가로 나오고
					&8경험치를 얻습니다.

					&8경험치는 광석이 귀할수록
					&8많습니다.
					&7석탄·구리 < 철·청금석·석영
					&7< 금·레드스톤 < 다이아·
					&7에메랄드 < 고대 잔해
					""", """
					&0&l[ 광부 능력 ]

					&7■ 광물 탐색기
					&8아무 블록이나 캘 때
					&8확률적으로 발동하여,
					&8주변에 숨은 광석을
					&c빨갛게 빛나게&8 보여줍니다.
					&7(고대 잔해는 표시 안 됨)
					""", COMMON};
			case FISHERMAN -> new String[]{"""
					&0&l[ &b어부&0&l ]

					&8낚시로 성장하는 직업입니다.
					&8무엇을 낚아도 경험치를
					&8얻으며, 보물일수록
					&8많이 얻습니다.

					&8■ &1판매
					&8생선을 판매할 때
					&8추가금을 받습니다.
					""", """
					&0&l[ 어부 능력 ]

					&b■ 입질 알림
					&8물고기가 미끼를 물면
					&8소리와 함께 찌가 빛납니다.
					&8남들보다 빨리 물립니다.

					&b■ 즉석 구이
					&8대구·연어가 확률적으로
					&8구워진 채로 낚입니다.

					&b■ 두 마리 낚기
					&8가끔 생선이 한 번에
					&8두 마리 낚입니다.
					""", """
					&0&l[ 어부 능력 ]

					&b■ 쓰레기 환전
					&8쓰레기(막대, 뼈, 가죽 등)를
					&8낚으면 바로 돈으로
					&8바뀝니다.

					&b■ 보물 즉시 판매
					&8보물(마법책, 이름표,
					&8안장 등)을 낚으면 채팅의
					&a[판매]&8를 눌러 바로 팔
					&8수 있습니다. &7(1분 이내)
					""", COMMON};
			case HUNTER -> new String[]{"""
					&0&l[ &c사냥꾼&0&l ]

					&8몬스터를 사냥하며
					&8성장하는 직업입니다.
					&8몹을 잡을수록 돈과
					&8경험치가 쌓입니다.
					""", """
					&0&l[ 사냥꾼 능력 ]

					&c■ 치명타
					&8플레이어가 아닌 생물을
					&8공격하면 &c30%&8 확률로
					&8추가 피해를 줍니다.

					&c■ 현상금
					&8몬스터를 처치하면 돈과
					&8경험치를 얻습니다.
					&8강한 몬스터일수록 많이
					&8받습니다.
					""", """
					&0&l[ 현상금 표 ]

					&8일반 몬스터: &7{COMMON}원
					&8엔더맨·마녀·가스트:
					&7  {UNCOMMON}원
					&8블레이즈·위더 스켈레톤·
					&8파괴수: &7{STRONG}원
					&8워든: &7{WARDEN}원
					&8엔더드래곤·위더:
					&7  {BOSS}원

					&c※ 스포너 몬스터는 제외
					&c※ 보상은 {SECONDS}초에 한 번
					""".replace("{SECONDS}", String.valueOf(Balance.BOUNTY_SECONDS.getAsInt())).replace("{COMMON}", Bounty.COMMON.moneyText()).replace("{UNCOMMON}", Bounty.UNCOMMON.moneyText())
					.replace("{STRONG}", Bounty.STRONG.moneyText()).replace("{WARDEN}", Bounty.WARDEN.moneyText()).replace("{BOSS}", Bounty.BOSS.moneyText()), COMMON};
			case BLACKSMITH -> new String[]{"""
					&0&l[ &8대장장이&0&l ]

					&8장비 강화로 성장하는
					&8직업입니다. 다른 유저의
					&8강화를 대신 해주거나,
					&8어디서든 직접 강화할 수
					&8있습니다.
					""", """
					&0&l[ 대장장이 능력 ]

					&8■ &1이동식 대장간
					&8대장장이 도구를 우클릭하면
					&8어디서든 강화창이 열립니다.
					&7(재사용 30초)
					&8웅크리고 우클릭하면
					&8강화 재료 상점이 열립니다.

					&8■ &1단련
					&8강화할 때마다 강화 단계만큼
					&8경험치를 얻습니다.
					""", """
					&0&l[ 강화의 정수 ]

					&8강화할 때 &c10%&8 확률로
					&b강화의 정수&8를 얻습니다.
					&8조합대에서 모아 강화서를
					&8만들 수 있습니다.

					&b정수 9개 &8(3x3)
					&8→ &b강화 결정
					&b결정 9개 &8(3x3)
					&8→ &9확률 강화서 &7(+5%)
					&9강화서 4개 &8(2x2)
					&8→ &e확률 강화서 &7(+10%)
					""", """
					&0&l[ 확률 강화서 ]

					&8강화서는 인벤토리에
					&8가지고 있기만 하면
					&8강화할 때 1장이 소모되며
					&8성공 확률이 올라갑니다.

					&8둘 다 있으면 &e10%&8 쪽이
					&8먼저 쓰입니다.
					""", COMMON};
			default -> new String[]{COMMON};
		};
	}
}
