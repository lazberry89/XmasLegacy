package org.lazberry.xmaslegacy.enchant.material;

import io.th0rgal.oraxen.api.OraxenItems;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.utils.BookUtils;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.ItemBuilder;
import org.lazberry.xmaslegacy.utils.KeyUtils;

public class EnchantMaterial {
	public static final NamespacedKey key = KeyUtils.get("enchant_material");
	public static final NamespacedKey bufferKey = KeyUtils.get("booster");

    private EnchantMaterial() {}

	public static ItemStack TotemOfEnchant() {
		var builder = OraxenItems.getItemById("totem_of_enchant");
		ItemStack item = builder == null ? new ItemStack(Material.DIAMOND) : builder.build();

		return ItemBuilder.of(XmasLegacy.getInstance(), item)
				.name(ColorUtils.chat("&b&l강화 결정"))
				.lore(
						ColorUtils.chat("&7강화의 정수가 결합된 형태이며, "),
						ColorUtils.chat("&79개를 재결합하여 확률 강화서(1차)를 제작할 수 있다.")
				)
				.setGlint(true)
				.setMaxStackSize(16)
				.setTag(key, PersistentDataType.STRING, "totem_of_enchant")
				.hideAllFlags()
				.build();
	}

	public static ItemStack DowngradeProtector() {
		var builder = OraxenItems.getItemById("downgrade_protector");
		ItemStack item = builder == null ? new ItemStack(Material.AMETHYST_SHARD) : builder.build();

		return ItemBuilder.of(XmasLegacy.getInstance(), item)
				.name(ColorUtils.chat("&d&l등급 하락 억제기"))
				.lore(
						ColorUtils.chat("&7강화 중 등급 하락 시 하락을 취소하며,"),
						ColorUtils.chat("&7억제기는 소멸합니다.(일회성)")
				)
				.setGlint(true)
				.setMaxStackSize(16)
				.setTag(key, PersistentDataType.STRING, "downgrade_protector")
				.hideAllFlags()
				.build();
	}

	public static ItemStack BreakProtector() {
		var builder = OraxenItems.getItemById("break_protector");
		ItemStack item = builder == null ? new ItemStack(Material.BARRIER) : builder.build();

		return ItemBuilder.of(XmasLegacy.getInstance(), item)
				.name(ColorUtils.chat("&6&l부활의 표식"))
				.lore(
						ColorUtils.chat("&7강화 중 아이템 파괴시 해당 파괴를 취소하며,"),
						ColorUtils.chat("&7해당 표식은 소멸합니다.(일회성)")
				)
				.setGlint(true)
				.hideAllFlags()
				.setMaxStackSize(1)
				.setTag(key, PersistentDataType.STRING, "break_protector")
				.build();
	}

	public static ItemStack InfoBook() {
		ItemStack book = ItemBuilder.of(XmasLegacy.getInstance(), Material.WRITTEN_BOOK)
				.name(ColorUtils.chat("&e&l강화 설명서"))
				.lore(
						ColorUtils.chat("&7강화와 필요 재료에 관한 자료입니다."),
						ColorUtils.chat("&7해당 문서에 결제 약관, 규칙, 혹은 배상 조건이 모두 기입되어 있으므로"),
						ColorUtils.chat("&7미필독으로 인한 피해는 배상하지 않습니다.")
				)
				.setMaxStackSize(1)
				.setTag(key, PersistentDataType.STRING, "info_book")
				.hideAllFlags()
				.build();

		return BookUtils.create(
				book,
				ColorUtils.chat("&c라즈베리"),
				ColorUtils.chat("&e&l강화 안내서"),

				ColorUtils.chat("""
                &0&l[ 강화 시스템 안내 ]

                &8■ &1강화 시작하기
                &8일반 장비는 바로 강화할
                &8수 없습니다. 대장간을
                &8방문해 &9[마법강화 적용]&8을
                &8진행해야 합니다.

                &8■ &1강화 재료
                &8강화에는 &#C822FF강화 프리즘&f이
                &8소모됩니다.

                &8■ &1강화 효과
                &8- 무기: 공격력 대폭 증가
                &8- 도구: 채광 속도 증가
                """),

				ColorUtils.chat("""
                &0&l[ 강화 수치 (1~5강) ]

                &81강: 프리즘 1개 | &2100%
                &82강: 프리즘 1개 | &285%
                &83강: 프리즘 1개 | &270%
                &84강: 프리즘 3개 | &255%
                &85강: 프리즘 3개 | &240%

                &7(배율: x1.10 ~ x1.65)

                &c※ 4강부터 실패 시
                &c   강화 단계가 하락합니다.
                """),

				ColorUtils.chat("""
                &0&l[ 강화 수치 (6~10강) ]

                &86강: 프리즘 7개 | &230% &7(&c파괴 1%&7)
                &87강: 프리즘 7개 | &220% &7(&c파괴 2%&7)
                &88강: 프리즘 15개| &212% &7(&c파괴 3%&7)
                &89강: 프리즘 30개| &25%  &7(&c파괴 5%&7)
                &810강: &#C822FF최대 강화 (x3.50)&r
                &8- 10강 곡괭이: 자동 제련

                &c※ 6강부터 파괴 위험 발생!
                &c※ 9강 실패 시 2단계 하락!
                &7(방지권 아이템 사용 가능)
                """),

				ColorUtils.chat("""
                &0&l[ 장비 초월 ]

                &810강 장비를 들고 강화대를
                &8클릭하면 초월합니다.
                &7(실패와 파괴 없음)

                &8초월한 장비를 들고 다시
                &8클릭한 뒤 &5초월석&8을 올리면
                &8능력 3개 중 하나를 고릅니다.

                &8최대 10번까지 가능하며, 모두
                &8채우면 &5완전 초월&8이 됩니다.
                """),

				ColorUtils.chat("""
                &0&l[ 유료 서비스 약관 ]

                &8■ &0디지털 콘텐츠 규정
                &8본 서버의 유료 재화 및
                &8아이템은 전자상거래법상
                &8디지털 콘텐츠에 해당합니다.

                &8■ &0청약철회 제한
                &8구매 즉시 계정에 적용 및
                &8지급이 완료되므로, 지급 후
                &c단순 변심으로 인한 환불은
                &c법적으로 불가합니다.
                """),

				ColorUtils.chat("""
                &0&l[ 환불 규정 및 예외 ]

                &8■ &0환불 가능 조건
                &8- 시스템 오류로 미지급
                &8- 중복 결제 오류발생 시
                &7(오류 발생 7일 이내 문의)

                &8■ &0미성년자 결제
                &8법정대리 동의 없는 결제는
                &8취소 청구가 가능하나, 명의
                &8도용 시 제한될 수 있습니다.
                """),

				ColorUtils.chat("""
                &0&l[ 부정 이용 및 문의 ]

                &8■ &0부정 결제 제재
                &8강제 환불(차지백) 및 결제
                &8도용 적발 시 계정 영구
                &8정지 및 법적 조치됩니다.

                &8■ &0약관 동의 및 문의
                &8결제 진행 시 본 약관에
                &8동의한 것으로 간주합니다.
                &8문의: 공식 디스코드
                """)
		);
	}

	public static ItemStack PrismFractal() {
		var oraxen = OraxenItems.getItemById("prism_fractal");
		var item = oraxen == null ? new ItemStack(Material.PAPER) : oraxen.build();

		return ItemBuilder.of(XmasLegacy.getInstance(), item)
				.name(ColorUtils.chat("&b&l프리즘 조각"))
				.lore(ColorUtils.chat("&7무한한 힘을 가진 아이템이다."),
						ColorUtils.chat("&7장비강화에 사용하여 성장할 수 있으며"),
						ColorUtils.chat("&7강한 힘에는 큰 책임이 따른다."))
				.hideAllFlags()
				.setTag(key, "prism_fractal")
				.setGlint(true)
				.setMaxStackSize(99)
				.addAttribute(Attribute.MOVEMENT_SPEED, -0.1, AttributeModifier.Operation.ADD_NUMBER)
				.addAttribute(Attribute.CAMERA_DISTANCE, -0.1, AttributeModifier.Operation.ADD_NUMBER)
				.build().clone();

	}

	public static ItemStack EssenceOfEnchant() {
		var builder = OraxenItems.getItemById("essence_enchant");
		var item = builder == null ? new ItemStack(Material.GHAST_TEAR) : builder.build();

		return ItemBuilder.of(XmasLegacy.getInstance(), item)
				.name(ColorUtils.chat("&b&l강화의 정수"))
				.lore(
						ColorUtils.chat("&7강화 도중 발생한 마력 파편."),
						ColorUtils.chat("&79개를 결합하여 강화 결정을 제작할 수 있다.")
				)
				.setGlint(true)
				.setRarity(ItemRarity.UNCOMMON)
				.hideAllFlags()
				.setGlint(true)
				.setTag(key, "essence_enchant")
				.build();
	}

	public static ItemStack BoosterFivePercent() {
		var builder = OraxenItems.getItemById("booster_five_percent");
		var item = builder == null ? new ItemStack(Material.PAPER) : builder.build();

		return ItemBuilder.of(XmasLegacy.getInstance(), item)
				.name(ColorUtils.chat("&9&l확률 강화서"))
				.lore(ColorUtils.chat("&7인벤토리에 보유시 강화 확률 5% 증가"))
				.setGlint(true)
				.hideAllFlags()
				.setTag(key, "booster_five_percent")
				.build();
	}

	public static ItemStack BoosterTenPercent() {
		var builder = OraxenItems.getItemById("booster_ten_percent");
		var item = builder == null ? new ItemStack(Material.PAPER) : builder.build();

		return ItemBuilder.of(XmasLegacy.getInstance(), item)
				.name(ColorUtils.chat("&e&l확률 강화서"))
				.lore(
						ColorUtils.chat("&7인벤토리에 보유시 강화 확률 10% 증가"),
						ColorUtils.chat("&74개를 결합하여 강화서(2차) 제작가능")
				)
				.setGlint(true)
				.hideAllFlags()
				.setTag(key, "booster_ten_percent")
				.build();
	}

	public static ItemStack TranscendenceStone(int amount) {
		var oraxen = OraxenItems.getItemById("transcendence_stone");
		return ItemBuilder.of(XmasLegacy.getInstance(), oraxen == null ? new ItemStack(Material.AMETHYST_SHARD) : oraxen.build())
				.name(ColorUtils.chat(ColorUtils.gradient("초월석", true, "#C822FF", "#007AE1")))
				.lore(ColorUtils.chat("&7한계를 넘은 장비만이 품을 수 있는 결정."), ColorUtils.chat(""),
						ColorUtils.chat("&f초월한 장비를 들고 강화대를 클릭해"), ColorUtils.chat("&f새로운 힘을 하나씩 새길 수 있다."))
				.setGlint(true)
				.setRarity(ItemRarity.EPIC)
				.setTag(key, "transcendence_stone")
				.setAmount(amount)
				.build();
	}

	public static boolean isTranscendenceStone(@Nullable ItemStack item) {
		return KeyUtils.hasKey(item, key, PersistentDataType.STRING, "transcendence_stone");
	}

	public static boolean isMaterial(ItemStack item) {
		return KeyUtils.hasKey(item, key, PersistentDataType.STRING, "prism_fractal");
	}
}
