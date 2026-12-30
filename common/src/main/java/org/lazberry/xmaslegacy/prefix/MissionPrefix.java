package org.lazberry.xmaslegacy.prefix;

import lombok.Getter;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.utils.ColorUtils;

import java.util.List;
import java.util.Locale;

@Getter
public enum MissionPrefix implements ServerPrefix {
	FIRST_JOINER("&#F0EEA8&l[&#F3E286&l세&#F6D565&l계&#F9C943&l최&#FCBC22&l초&#FFB000&l]",
			"서버에 처음으로 접속하여 획득", false, true),
	// No color may start with red FE: the resource pack's text shader skips drawing those letters (only the shadow shows).
	VIP("&#FC5799&l[&#FD6D73&lV&#FF844D&lI&#FF9A26&lP&#FFB000&l]",
			"웹후원 1회를 달성하여 획득 가능", true, true),
	V_VIP("&#FC5799&l[&#FD697A&lV&#FD7B5C&lV&#FF8C3D&lI&#FF9E1F&lP&#FFB000&l]",
			"웹후원 5회를 달성하여 획득 가능", true, true),
	THOUSAND_RICH("&#57FC8A[&#79F96E천&#9AF653만&#BCF437부&#DDF11C자&#FFEE00]",
			"서버 최초로 1천만원을 모으세요.", false, true),
	DIRT_SAND_GRAVEL("&#FAAF0A[&#E29F0A흙&#CA8E09흙&#B37E09모&#9B6D08래&#835D08모&#6B4C07래&#6F490F자&#734617갈&#76441E자&#7A4126갈&#7E3E2E]",
			"흙, 모래, 자갈을 합쳐 1000블록 캐세요.", true, true),
	SUPER_RICH("&#FF8600&l[&#FF9100&lS&#FF9C00&lU&#FFA700&lP&#FFB200&lE&#FFBD00&lR &#FDD300&lR&#FDDE00&lI&#FDE900&lC&#FCF400&lH&#FCFF00&l]",
			"웹에서 서포터 상품을 구매하여 획득", true, true),
	FROZE_TO_DEATH("&#99E2F8[&#8CDAF9L&#7ED3F9e&#71CBFAt &#56BCFCI&#48B4FCt &#2DA4FEG&#209DFEo&#1295FF]",
			"", false, false),

	// Handed out with /prefix grant only.
	NAVY_HERO(ColorUtils.gradient("『 해군영웅 』", true, "#D6F1FF", "#5BB0FF", "#2F6BFF"),
			"관리자가 직접 지급하는 칭호입니다.", true, true),
	PONGPONG_MAN(ColorUtils.gradient("『 퐁퐁남 』", true, "#FFF27A", "#8BE36B", "#6FD8FF"),
			"관리자가 직접 지급하는 칭호입니다.", true, true),

	// One owner on the whole network: the first to get there.
	SAMDAEJANG_MINER("『 삼대장 · 곡괭이 』", "&l#FFB75E,#ED4B1F", "서버 최초로 돌을 20,000개 캐세요.", false, true, "break", Names.STONE, 20_000),
	SAMDAEJANG_HUNTER("『 삼대장 · 검 』", "&l#FF6A88,#B0124B", "서버 최초로 몬스터를 3,000마리 처치하세요.", false, true, "kill_monster", "*", 3_000),
	SAMDAEJANG_FISHER("『 삼대장 · 낚싯대 』", "&l#7DE2FC,#2F6BFF", "서버 최초로 낚시에 1,500번 성공하세요.", false, true, "fish", "*", 1_500),
	SACHEONWANG_EAST("【 사천왕 · 동 】", "&l#7BFFB2,#12A5A0", "서버 최초로 야생 동쪽 10,000블록 지점에 도달하세요.", false, true, "pos", "EAST", 10_000),
	SACHEONWANG_WEST("【 사천왕 · 서 】", "&l#FFFFFF,#8FA3BF", "서버 최초로 야생 서쪽 10,000블록 지점에 도달하세요.", false, true, "pos", "WEST", 10_000),
	SACHEONWANG_SOUTH("【 사천왕 · 남 】", "&l#FFD36E,#F0303A", "서버 최초로 야생 남쪽 10,000블록 지점에 도달하세요.", false, true, "pos", "SOUTH", 10_000),
	SACHEONWANG_NORTH("【 사천왕 · 북 】", "&l#9D8CFF,#3F4CC9", "서버 최초로 야생 북쪽 10,000블록 지점에 도달하세요.", false, true, "pos", "NORTH", 10_000),
	GOD_FARMER("『 농신(農神) 』", "&l#F9F871,#4CC552", "서버 최초로 농부 숙련도 INFINITE를 달성하세요.", false, true, "mastery", "FARMER", 8),
	GOD_MINER("『 광신(鑛神) 』", "&l#8EF6FF,#8A6BFF", "서버 최초로 광부 숙련도 INFINITE를 달성하세요.", false, true, "mastery", "MINER", 8),
	GOD_FISHERMAN("『 어신(漁神) 』", "&l#6DF2D6,#2680FF", "서버 최초로 어부 숙련도 INFINITE를 달성하세요.", false, true, "mastery", "FISHERMAN", 8),
	GOD_HUNTER("『 엽신(獵神) 』", "&l#FF9A5A,#D81E5B", "서버 최초로 사냥꾼 숙련도 INFINITE를 달성하세요.", false, true, "mastery", "HUNTER", 8),
	GOD_BLACKSMITH("『 야신(冶神) 』", "&l#FFE0B5,#C1440E", "서버 최초로 대장장이 숙련도 INFINITE를 달성하세요.", false, true, "mastery", "BLACKSMITH", 8),
	FIRST_TEN_STAR("『 최초의 10강 』", "&l#FFF6A9,#FFB300,#FF5E3A", "서버 최초로 장비를 10강까지 강화하세요.", false, true, "enhance", "SUCCEED_10", 1),
	FIRST_DRAGON("『 초대 용살자 』", "&l#E28BFF,#6D28D9", "서버 최초로 엔더 드래곤을 처치하세요.", false, true, "kill", "ENDER_DRAGON", 1),
	FIRST_WARDEN("『 심층의 정복자 』", "&l#37E6D3,#14708C", "서버 최초로 워든을 처치하세요.", false, true, "kill", "WARDEN", 1),
	FROZEN_RULER("『 빙결의 군주 』", "&l#FFFFFF,#8BE9FF,#3D7BFF", "서버 최초로 프로즌을 500마리 처치하세요.", false, true, "frozen", "*", 500),
	BEST_SWORD("『 천하제일검 』", "&l#FFE29A,#FF4E50", "서버 최초로 카지노 대결에서 50번 승리하세요.", false, true, "adv", "casino_versus", 50),
	FIRST_JACKPOT("[ 잭팟의 신 ]", "&l#FFF200,#FF8A00", "서버 최초로 슬롯머신 잭팟을 터뜨리세요.", false, true, "adv", "casino_jackpot", 1),
	CHAEBOL("[ 재벌집 막내 ]", "&l#FFE259,#FFA751,#FFF3B0", "서버 최초로 1억원을 모으세요.", false, true, "money", "*", 100_000_000),
	FIRST_ETERNAL("『 영원의 첫 페이지 』", "&l#A8EDEA,#FFD6F3", "서버 최초로 레벨 80을 달성하세요.", false, true, "level", "*", 80),
	FINAL_BOSS("『 최종보스 』", "&l#FF5F6D,#7A1FA2", "서버 최초로 레벨 100을 달성하세요.", false, true, "level", "*", 100),
	FIRST_CATALOG("『 만물박사 』", "&l#C6FFDD,#FBD786,#F7797D", "서버 최초로 농사·낚시·광물·사냥 도감을 모두 완성하세요.", false, true, "adv", "catalog_all", 1),
	ABYSS_GAZER("『 심연을 본 자 』", "&l#B993D6,#5B5FC7", "서버 최초로 세계 밖으로 떨어져 죽으세요.", false, false, "death", "out_of_world", 1),
	FIRST_THUNDER("『 벼락 맞은 자 』", "&l#FFFBA8,#5BC0FF", "서버 최초로 번개에 맞아 죽으세요.", false, false, "death", "lightning_bolt", 1),
	FIRST_BETRAYER("[ 배신자 제1호 ]", "#FF7E5F,#C0392B", "서버 최초로 주민을 죽이세요.", false, false, "kill", "VILLAGER", 1),

	// Text emoticons: only letters Minecraft's own font has, and none the client reorders or stacks (Arabic, combining marks).
	EMO_CAT("(=ↀωↀ=)", "#FFD3A5,#FD6585", "고양이를 3마리 길들이세요.", true, true, "tame", "CAT", 3),
	EMO_PAW("ฅ(=•ω•=)ฅ", "#FBC2EB,#A6C1EE", "동물을 20마리 길들이세요.", true, true, "tame", "*", 20),
	EMO_PUPPY("▼・ᴥ・▼", "#E8C39E,#B07D4F", "늑대를 3마리 길들이세요.", true, true, "tame", "WOLF", 3),
	EMO_BEAR("ʕ•ᴥ•ʔ", "#FFD86F,#C98B4B", "꿀이 든 병을 20번 마시세요.", true, true, "eat", "HONEY_BOTTLE", 20),
	EMO_RABBIT("₍ᐢ.ˬ.ᐢ₎", "#FFFFFF,#FFB6D5", "토끼를 20번 번식시키세요.", true, true, "breed", "RABBIT", 20),
	EMO_PIG("(´・(oo)・`)", "#FFC3D8,#FF7EB3", "돼지를 타고 1km 이동하세요.", true, true, "stat", "PIG_ONE_CM", 100_000),
	EMO_CHICK("(•ө•)♡", "#FFF59D,#FFB347", "달걀을 200개 던지세요.", true, true, "shoot", "EGG", 200),
	EMO_FISH(">゜))))彡", "#8EF6E4,#3A8DFF", "낚시에 100번 성공하세요.", true, true, "fish", "*", 100),
	EMO_SQUID("<コ:彡", "#FFB199,#FF0844", "오징어를 50마리 잡으세요.", true, true, "kill", "SQUID|GLOW_SQUID", 50),
	EMO_SPIDER("/╲/\\(•‿•)/\\╱\\", "#C9A7FF,#7A5CFF", "거미를 100마리 처치하세요.", true, true, "kill", "SPIDER|CAVE_SPIDER", 100),
	EMO_ZOMBIE("[¬º-°]¬", "#B4EC51,#429321", "좀비를 300마리 처치하세요.", true, true, "kill", Names.ZOMBIE, 300),
	EMO_STARE("( ⚆ _ ⚆ )", "#E0B0FF,#9B30FF", "엔더맨을 50마리 처치하세요.", true, true, "kill", "ENDERMAN", 50),
	EMO_FLIP("(╯°□°)╯︵ ┻━┻", "#FFAF7B,#E53935", "강화하다 장비를 깨뜨리세요.", true, true, "enhance", "BREAK_*", 1),
	EMO_UNFLIP("┬─┬ノ( º _ ºノ)", "#D4FC79,#63C08F", "강화하다 장비를 5번 깨뜨리세요.", true, false, "enhance", "BREAK_*", 5),
	EMO_RAGE("ლ(ಠ益ಠლ)", "#FF9966,#FF2E4C", "강화에 50번 실패하세요.", true, true, "enhance", "FAIL_*", 50),
	EMO_SHRUG("¯\\_(ツ)_/¯", "#A1C4FD,#C2E9FB", "슬롯머신에서 30번 꽝을 뽑으세요.", true, true, "casino", "SLOT_LOSE", 30),
	EMO_SMIRK("(¬‿¬)", "#F6D365,#FDA085", "코인플립에서 30번 승리하세요.", true, true, "adv", "casino_coinflip", 30),
	EMO_MONEY("($_$)", "#F9D423,#5BD75B", "100만원을 모으세요.", true, true, "money", "*", 1_000_000),
	EMO_CRY("(ಥ﹏ಥ)", "#89F7FE,#66A6FF", "주식을 10번 손해 보고 파세요.", true, true, "stock", "LOSS|HALF", 10),
	EMO_SUSPECT("ಠ_ಠ", "#FFD89B,#D9A7C7", "주민에게 100번 말을 거세요.", true, true, "stat", "TALKED_TO_VILLAGER", 100),
	EMO_SQUINT("(눈_눈)", "#D7DDE8,#8FA5C4", "30분 동안 웅크리고 다니세요.", true, true, "stat", "SNEAK_TIME", 36_000),
	EMO_WALK("ᕕ( ᐛ )ᕗ", "#FAD961,#F76B1C", "50km를 걷거나 달리세요.", true, true, "stat", "WALK_ONE_CM|SPRINT_ONE_CM", 5_000_000),
	EMO_MUSCLE("ᕦ(ò_óˇ)ᕤ", "#FFB88C,#DE6262", "맨손으로 몬스터를 50마리 처치하세요.", true, true, "kill_fist", "*", 50),
	EMO_FIST("(ง •_•)ง", "#FF9A9E,#FF5252", "카지노 대결에서 5번 승리하세요.", true, true, "adv", "casino_versus", 5),
	EMO_HUG("(づ｡◕‿‿◕｡)づ", "#FFDEE9,#FF9AC8", "기절한 파티원을 10번 소생시키세요.", true, true, "revive", "*", 10),
	EMO_SPARKLE("(ﾉ◕ヮ◕)ﾉ*:･ﾟ✧", "#FFF1A8,#FF9CEE,#9CC9FF", "치장 번들에서 전설 등급 이상을 뽑으세요.", true, true, "gacha", "LEGENDARY|ULTIMATE", 1),
	EMO_DEAD("(✖╭╮✖)", "#CFD9DF,#8E9EAB", "50번 죽으세요.", true, true, "stat", "DEATHS", 50),
	EMO_SUNGLASSES("(⌐■_■)", "#43E8D8,#7F7FD5", "체력이 반 칸 이하일 때 몬스터를 처치하세요.", true, false, "clutch", "*", 1),
	EMO_RUNAWAY("ε=ε=┌(;･_･)┘", "#B2FEFA,#56B4D3", "몹에게 30번 죽으세요.", true, true, "killed_by", "*", 30),
	EMO_FLOAT("〜(꒪꒳꒪)〜", "#84FAB0,#8FD3F4", "5km를 헤엄치세요.", true, true, "stat", "SWIM_ONE_CM", 500_000),
	EMO_ANGEL("꒰ঌ(˶ˆᗜˆ˵)໒꒱", "#FFFDE4,#AEE1F9", "불사의 토템으로 살아나세요.", true, true, "totem", "*", 1),
	EMO_DANCE("♪┌(・。・)┘♪", "#F8B5FF,#7AC7FF", "소리 블록을 100번 연주하세요.", true, true, "stat", "NOTEBLOCK_PLAYED", 100),
	EMO_MUSIC("d[ o_0 ]b", "#A8FF78,#78FFD6", "주크박스로 음반을 20번 트세요.", true, true, "stat", "RECORD_PLAYED", 20),
	EMO_PEEK("|ω・`)", "#C9D6FF,#A18CD1", "다른 사람의 시체 상자를 열려고 해보세요.", true, false, "grave", "*", 1),
	EMO_SLEEP("( ˘ω˘ )zzZ", "#C3CFE2,#8EA6F0", "침대에서 30번 주무세요.", true, true, "stat", "SLEEP_IN_BED", 30),
	EMO_SNOWMAN("☃(´・ω・`)☃", "#FFFFFF,#9BE7FF", "눈덩이를 500개 던지세요.", true, true, "throw", "SNOWBALL", 500),
	EMO_SHIVER("{{{(>_<)}}}", "#E0F7FF,#5AB9EA", "프로즌 미스트에서 눈보라를 3분 동안 맞으세요.", true, true, "storm_time", "*", 180),
	EMO_SNIPER("(ﾒ￣▽￣)︻┳═一", "#D1C4A7,#7FA36B", "화살을 1,000발 쏘세요.", true, true, "shoot", "ARROW|SPECTRAL_ARROW", 1_000),
	EMO_FLOWER("(◕‿◕✿)", "#FFE0F0,#FF7AB8", "꽃을 100송이 심으세요.", true, true, "place", Names.FLOWER, 100),
	EMO_LAZY("_(:3」∠)_", "#FFECD2,#FCB69F", "20시간 동안 플레이하세요.", true, true, "playtime", "*", 20 * Names.HOUR),
	EMO_FALL("(」゜ロ゜)」", "#FCCB90,#D57EEB", "5번 떨어져 죽으세요.", true, true, "death", "fall", 5),
	EMO_FLY("⊂二二二( ^ω^)⊃", "#B8F2FF,#58A6FF", "겉날개로 50km를 날아가세요.", true, true, "stat", "AVIATE_ONE_CM", 5_000_000),
	EMO_SHOCK("Σ(°△°|||)", "#A8E063,#4FB86B", "크리퍼에게 3번 죽으세요.", true, true, "killed_by", "CREEPER", 3),
	EMO_LOVE("(♥ω♥*)", "#FF9A9E,#FF4D8D", "동물을 50번 번식시키세요.", true, true, "breed", "*", 50),
	EMO_ANGRY("(ʘ言ʘ╬)", "#4FD1C5,#2C7A9B", "워든에게 죽으세요.", true, false, "killed_by", "WARDEN", 1),
	EMO_SIGH("( ´Д`)=3", "#BDC3C7,#7F9CB5", "낚시 입질을 30번 놓치세요.", true, false, "fish_fail", "*", 30),
	EMO_YUM("(っ˘ω˘ς)", "#FFE29F,#FF8C6B", "음식을 200번 드세요.", true, true, "eat", "*", 200),
	EMO_WIZARD("(∩｀-´)⊃━☆ﾟ.*･｡ﾟ", "#E0C3FC,#8EC5FC", "마법 부여를 30번 하세요.", true, true, "enchant", "*", 30),
	EMO_SALUTE("(￣^￣)ゞ", "#C1DFC4,#6FA58B", "데일리 퀘스트를 30번 완료하세요.", true, true, "daily", "*", 30),
	EMO_WRITER("φ(．．;)", "#E6DADA,#A88BEB", "채팅을 500번 치세요.", true, true, "chat", "*", 500),
	EMO_WAVE("～(つˆДˆ)つ｡☆", "#A1FFCE,#4FACFE", "보트로 5km를 이동하세요.", true, true, "stat", "BOAT_ONE_CM", 500_000),
	EMO_STAR("☆彡(ノ゜▽゜)ノ", "#FFF9A5,#FFC371", "10,000번 점프하세요.", true, true, "stat", "JUMP", 10_000),
	EMO_SMOKE("(-.-)y-~~~", "#D3CCE3,#9A97A8", "숯을 100개 구우세요.", true, false, "smelt", "CHARCOAL", 100),

	// Show-off titles.
	FIRST_STEP("〔 첫걸음 〕", "#C2FFD8,#5EC6FF", "필수 퀘스트를 모두 끝내고 보상을 받으세요.", true, true, "moment", "starter_all", 1),
	DILIGENT("〔 성실한 모험가 〕", "#FCE38A,#95E1D3", "데일리 퀘스트를 10번 완료하세요.", true, true, "daily", "*", 10),
	PROMISE_KEEPER("『 약속을 지키는 자 』", "#F6D365,#FF7EB3", "데일리 퀘스트를 150번 완료하세요.", true, true, "daily", "*", 150),
	WANDERER("〔 방랑자 〕", "#D4B483,#5FAF8B", "200km를 걷거나 달리세요.", true, true, "stat", "WALK_ONE_CM|SPRINT_ONE_CM", 20_000_000),
	MARATHONER("〔 마라토너 〕", "#FFE000,#4FC3A1", "42.195km를 전력 질주하세요.", true, true, "stat", "SPRINT_ONE_CM", 4_219_500),
	CAVALRY("〔 기마대장 〕", "#E6B980,#B5651D", "말을 타고 20km를 달리세요.", true, true, "stat", "HORSE_ONE_CM", 2_000_000),
	NAVIGATOR("〔 항해사 〕", "#89F7FE,#2E8BC0", "보트로 30km를 항해하세요.", true, true, "stat", "BOAT_ONE_CM", 3_000_000),
	RAILROAD("〔 은하철도 〕", "#A18CD1,#FBC2EB", "광산 수레로 5km를 이동하세요.", true, true, "stat", "MINECART_ONE_CM", 500_000),
	SKY_LORD("『 창공의 지배자 』", "&l#E0FFFF,#4FA8FF", "겉날개로 300km를 날아가세요.", true, true, "stat", "AVIATE_ONE_CM", 30_000_000),
	DEEP_WALKER("『 심해를 걷는 자 』", "#5EE7DF,#3B6CB7", "물속에서 3km를 걸으세요.", true, true, "stat", "WALK_UNDER_WATER_ONE_CM", 300_000),
	CLIMBER("『 벽을 넘는 자 』", "#E2E2E2,#9AA7B8", "사다리나 덩굴을 2km 오르세요.", true, true, "stat", "CLIMB_ONE_CM", 200_000),
	LAVA_RIDER("『 용암의 기수 』", "&l#FFD200,#F7402B", "스트라이더를 타고 2km를 이동하세요.", true, false, "stat", "STRIDER_ONE_CM", 200_000),
	SKY_ROOF("『 세상의 지붕 』", "#FFFFFF,#A5C8FF", "야생에서 높이 319 이상에 올라가세요.", true, true, "pos", "HIGH", 319),
	ROCK_BOTTOM("『 바닥의 바닥 』", "#A9B7C6,#6C7A9C", "야생에서 높이 -60 이하로 내려가세요.", true, true, "pos", "DEEP", 60),
	BORDERLINE("『 지도 밖의 사람 』", "#F7F0AC,#6BBF8A", "야생 중심에서 5,000블록 이상 떨어지세요.", true, true, "pos", "FAR", 5_000),
	HOUND("〔 사냥개 〕", "#FFB997,#B5475A", "몬스터를 500마리 처치하세요.", true, true, "kill_monster", "*", 500),
	NIGHT_HUNTER("『 밤의 사냥꾼 』", "#A9A4FF,#5B4FD1", "몬스터를 2,000마리 처치하세요.", true, true, "kill_monster", "*", 2_000),
	SLAUGHTERER("『 학살자 』", "&l#FF6B6B,#A4161A", "몬스터를 10,000마리 처치하세요.", true, true, "kill_monster", "*", 10_000),
	EXORCIST("〔 퇴마사 〕", "#FFF6B7,#F6416C", "언데드를 1,000마리 처치하세요.", true, true, "kill", Names.UNDEAD, 1_000),
	HELL_KEEPER("『 지옥의 문지기 』", "&l#FF9A44,#C62828", "블레이즈와 위더 스켈레톤을 합쳐 100마리 처치하세요.", true, true, "kill", "BLAZE|WITHER_SKELETON", 100),
	END_TRAVELER("〔 엔드 여행자 〕", "#F3E7A9,#C18CFF", "셜커를 30마리 처치하세요.", true, true, "kill", "SHULKER", 30),
	DRAGON_SLAYER("『 龍을 벤 자 』", "&l#F093FB,#8E54E9", "엔더 드래곤을 처치하세요.", true, true, "kill", "ENDER_DRAGON", 1),
	WITHERED_STAR("『 시든 별 』", "&l#EAEAEA,#8D99AE", "위더를 처치하세요.", true, true, "kill", "WITHER", 1),
	SILENCE_BREAKER("『 침묵을 깬 자 』", "&l#48F3DB,#2A8C9C", "워든을 처치하세요.", true, true, "kill", "WARDEN", 1),
	FROZEN_SLAYER("『 프로즌 슬레이어 』", "#E3FDFD,#71C9CE", "프로즌을 10마리 처치하세요.", true, true, "frozen", "*", 10),
	MIST_TRAGEDY("『 안개 속 참극 』", "&l#FFFFFF,#9BE4FF,#5B7FD6,#C2183F", "프로즌을 쓰러뜨리세요.", true, true, "frozen", "*", 1),
	ICE_BREAKER("『 빙결을 부수는 자 』", "&l#FFFFFF,#5CC8FF", "프로즌을 100마리 처치하세요.", true, true, "frozen", "*", 100),
	MIST_WALKER("『 안개를 걷는 자 』", "#EAF6FF,#8FB8DE", "프로즌 미스트에서 1시간을 보내세요.", true, true, "mist_time", "*", 3_600),
	STORM_HEART("『 눈보라의 심장 』", "&l#DFF6FF,#4F8DF5", "프로즌 미스트에서 눈보라를 15분 동안 맞으세요.", true, true, "storm_time", "*", 900),
	VILLAGE_GUARD("〔 마을의 수호자 〕", "#D4FC79,#3AA76D", "습격을 3번 막아내세요.", true, true, "stat", "RAID_WIN", 3),
	IRON_WALL("『 철벽 』", "&l#ECE9E6,#94A3B8", "방패로 피해를 1,000만큼 막으세요.", true, true, "stat", "DAMAGE_BLOCKED_BY_SHIELD", 10_000),
	MYRIAD_BLADES("『 만검의 주인 』", "&l#FDFCFB,#E2545E", "피해를 합쳐 100,000만큼 입히세요.", true, true, "stat", "DAMAGE_DEALT", 1_000_000),
	MARKSMAN("〔 명사수 〕", "#FFF3B0,#E09F3E", "과녁을 200번 맞히세요.", true, true, "stat", "TARGET_HIT", 200),
	PHOENIX("『 불사조 』", "&l#FFF275,#FF6B35,#E0115F", "불사의 토템으로 5번 살아나세요.", true, true, "totem", "*", 5),
	UNDEFEATED("『 무패 』", "&l#FFD700,#FF6F61", "카지노 대결에서 3연승하세요.", true, true, "adv", "casino_versus_streak", 1),
	STONEMASON("〔 석공 〕", "#DADADA,#8C9AA8", "돌을 5,000개 캐세요.", true, true, "break", Names.STONE, 5_000),
	LUMBER_KING("〔 벌목왕 〕", "#C6EA8D,#8B6B3D", "원목을 2,000개 캐세요.", true, true, "break", "*_LOG|CRIMSON_STEM|WARPED_STEM", 2_000),
	ICE_MINER("『 얼음 광부 』", "#E8FBFF,#6FC3FF", "얼음을 500개 깨세요.", true, true, "break", "ICE|PACKED_ICE|BLUE_ICE", 500),
	GOLD_SPOON("『 금수저 』", "&l#FFF3A0,#FFB300", "금 광석을 300개 캐세요.", true, true, "break", "*GOLD_ORE", 300),
	DIAMOND_SPOON("『 다이아수저 』", "&l#C9FFFB,#2EC4E6", "다이아몬드 광석을 200개 캐세요.", true, true, "break", "*DIAMOND_ORE", 200),
	EMERALD_EXPERT("〔 에메랄드 감정사 〕", "#B9FBC0,#1DB954", "에메랄드 광석을 20개 캐세요.", true, true, "break", "*EMERALD_ORE", 20),
	ANCIENT_DIGGER("『 고대의 발굴자 』", "&l#E0A899,#8D5B4C", "고대 잔해를 30개 캐세요.", true, true, "break", "ANCIENT_DEBRIS", 30),
	ARCHITECT("〔 건축가 〕", "#FFDDB0,#D98E73", "블록을 5,000개 설치하세요.", true, true, "place", "*", 5_000),
	CITY_PLANNER("『 도시 설계자 』", "&l#F5F7FA,#7F9CF5", "블록을 50,000개 설치하세요.", true, true, "place", "*", 50_000),
	CONTRACTOR("〔 시공사 대표 〕", "#8FD3F4,#4A7BD0", "설계도로 건물을 3채 지으세요.", true, true, "blueprint", "*", 3),
	LANDLORD("〔 대지주 〕", "#E9F5B8,#86A845", "땅을 3번 점유하세요.", true, true, "adv", "buy_region", 3),
	GOLDEN_FIELD("〔 황금 들녘 〕", "#FFF1A1,#E6A817", "밀을 2,000개 수확하세요.", true, true, "harvest", "WHEAT", 2_000),
	ANGLER("『 강태공 』", "#BDFFF3,#4AC29A", "낚시에 500번 성공하세요.", true, true, "fish", "*", 500),
	SEA_KING("『 용왕의 사위 』", "&l#6EF3FF,#5164FF", "낚시에 2,500번 성공하세요.", true, true, "fish", "*", 2_500),
	TREASURE_HUNTER("〔 보물 사냥꾼 〕", "#FFE9A0,#D4853B", "낚시로 보물을 20개 건지세요.", true, true, "fish", "ENCHANTED_BOOK|NAME_TAG|NAUTILUS_SHELL|SADDLE|BOW", 20),
	HEAD_CHEF("〔 수석 셰프 〕", "#FFFFFF,#FF8A65", "요리를 1,000개 구우세요.", true, true, "smelt", "COOKED_*|BAKED_POTATO|DRIED_KELP", 1_000),
	ARCHMAGE("〔 대마도사 〕", "#D9AFFF,#6A5AE0", "마법 부여를 200번 하세요.", true, true, "enchant", "*", 200),
	SAGE("〔 현자 〕", "#E4FFB0,#7BCF6A", "마인크래프트 경험치 레벨 50을 달성하세요.", true, true, "xp_level", "*", 50),
	ENLIGHTENED("『 깨달은 자 』", "&l#F5FFC6,#3DDC84", "마인크래프트 경험치 레벨 100을 달성하세요.", true, true, "xp_level", "*", 100),
	STAR_SMITH("『 별을 두드리는 자 』", "&l#FFF5BA,#FFB347", "장비를 7강까지 강화하세요.", true, true, "enhance", "SUCCEED_7", 1),
	ONE_STEP_AWAY("『 한 걸음 앞 』", "&l#FFE5D0,#FF7043", "장비를 9강까지 강화하세요.", true, true, "enhance", "SUCCEED_9", 1),
	TRANSCENDENT("『 초월자 』", "&l#FFFFFF,#FFD54F,#FF4081", "장비를 10강까지 강화하세요.", true, true, "enhance", "SUCCEED_10", 1),
	RISING_STAR("〔 유망주 〕", "#D0F4DE,#A9DEF9", "레벨 30을 달성하세요.", true, true, "level", "*", 30),
	BIG_SHOT("『 거물 』", "&l#FFD3B6,#FF6F91", "레벨 50을 달성하세요.", true, true, "level", "*", 50),
	SKILLED_HAND("〔 숙련공 〕", "#FFE8A3,#C49A3A", "직업 숙련도 GOLD를 달성하세요.", true, true, "adv", "role_gold", 1),
	IMMORTAL_ARTISAN("『 불멸의 장인 』", "&l#FFB8B8,#D7263D", "직업 숙련도 IMMORTAL을 달성하세요.", true, true, "adv", "role_immortal", 1),
	OLD_TIMER("『 터줏대감 』", "#E7D7C1,#A5805C", "100시간 동안 플레이하세요.", true, true, "playtime", "*", 100 * Names.HOUR),
	LIVING_HISTORY("『 살아있는 역사 』", "&l#FFF8DC,#D4AF37", "500시간 동안 플레이하세요.", true, true, "playtime", "*", 500 * Names.HOUR),
	INVESTOR("『 투자의 귀재 』", "&l#A8FF78,#1FAB89", "주식을 산 값의 2배 이상에 파세요.", true, true, "stock", "DOUBLE", 1),
	YEOUIDO_WOLF("〔 여의도의 늑대 〕", "#D3E0EA,#5C7AEA", "주식을 50번 이득 보고 파세요.", true, true, "stock", "PROFIT|DOUBLE", 50),
	SUPPLY_HUNTER("〔 보급품 수집가 〕", "#FFCF9F,#E4572E", "보급상자를 5개 비우세요.", true, true, "airdrop", "*", 5),
	CHOSEN_ONE("『 선택받은 자 』", "&l#FF00B1,#A800FF,#5BC0FF", "치장 번들에서 ULTIMATE 등급을 뽑으세요.", true, true, "gacha", "ULTIMATE", 1),
	CHRONICLER("『 엘리안의 기록자 』", "&l#FCEABB,#8FC1A9", "농사·낚시·광물·사냥 도감을 모두 완성하세요.", true, true, "adv", "catalog_all", 1),

	// The seven sins, all hidden.
	SIN_PRIDE("『 칠대죄 · 교만 』", "&l#FFE985,#B8860B", "9강 장비를 더 강화하려다 실패하세요.", true, false, "enhance", "FAIL_9|BREAK_9", 1),
	SIN_GREED("『 칠대죄 · 탐욕 』", "&l#F9F586,#3FA34D", "3,000만원을 모으세요.", true, false, "money", "*", 30_000_000),
	SIN_ENVY("『 칠대죄 · 질투 』", "&l#B7F8DB,#2A9D6F", "카지노 대결에서 10번 지세요.", true, false, "casino", "VERSUS_LOSE", 10),
	SIN_WRATH("『 칠대죄 · 분노 』", "&l#FF8A5C,#C9184A", "맨손으로 몬스터를 300마리 처치하세요.", true, false, "kill_fist", "*", 300),
	SIN_LUST("『 칠대죄 · 색욕 』", "&l#FFB3D9,#C2185B", "동물을 300번 번식시키세요.", true, false, "breed", "*", 300),
	SIN_GLUTTONY("『 칠대죄 · 폭식 』", "&l#FFC48C,#A0522D", "음식을 2,000번 드세요.", true, false, "eat", "*", 2_000),
	SIN_SLOTH("『 칠대죄 · 나태 』", "&l#C7CEEA,#6C6FB5", "침대에서 200번 주무세요.", true, false, "stat", "SLEEP_IN_BED", 200),

	// Jokes: the "X신" series.
	ICE_GOD("[ 빙신(氷神) ]", "&l#F0FBFF,#4FC3F7", "3번 얼어 죽으세요.", true, false, "death", "freeze", 3),
	LAMP_GOD("[ 등신(燈神) ]", "&l#FFF7AE,#FF9F1C", "횃불과 랜턴을 1,000개 설치하세요.", true, false, "place", "*TORCH|*LANTERN", 1_000),
	SHAME_GOD("[ 망신 ]", "#FFC0CB,#D46A8C", "죽은 지 1분 안에 또 죽으세요.", true, false, "moment", "twice_dead", 1),
	GHOST_GOD("[ 귀신 ]", "#F2F2F2,#9D8DF1", "100번 죽으세요.", true, true, "stat", "DEATHS", 100),
	BETRAYAL_GOD("[ 배신 ]", "#F2A65A,#772F1A", "직접 길들인 동물을 죽이세요.", true, false, "moment", "betray_pet", 1),
	DRESSUP_GOD("[ 변신 ]", "#FF9DE2,#8C82FC", "치장 번들을 30번 여세요.", true, true, "gacha", "*", 30),
	BLIND_FAITH_GOD("[ 맹신 ]", "#FFE66D,#C06C84", "코인플립에서 50번 지세요.", true, false, "casino", "COIN_LOSE", 50),
	POSSESSED_GOD("[ 접신 ]", "#FFFF9C,#7F7FFF", "번개에 맞아 죽으세요.", true, false, "death", "lightning_bolt", 1),
	EATING_GOD("[ 먹신 ]", "#FFD194,#E4572E", "음식을 1,000번 드세요.", true, true, "eat", "*", 1_000),
	SLEEP_GOD("[ 잠신 ]", "#D6D6FF,#7579E7", "침대에서 100번 주무세요.", true, true, "stat", "SLEEP_IN_BED", 100),
	GOLD_HAND_GOD("[ 금손신 ]", "&l#FFF6A3,#F5A623", "강화에 100번 성공하세요.", true, true, "enhance", "SUCCEED_*", 100),
	BAD_HAND_GOD("[ 똥손신 ]", "&l#D9B48F,#8B5E34", "강화에 150번 실패하세요.", true, true, "enhance", "FAIL_*", 150),

	// Jokes: ways to die.
	GRAVITY_VICTIM("[ 중력 피해자 ]", "#E6E9F0,#8CA0D7", "15번 떨어져 죽으세요.", true, true, "death", "fall", 15),
	WALL_HIT_ME("[ 벽이 먼저 박음 ]", "#FFDEE9,#B5A7D6", "겉날개로 날다가 벽에 부딪혀 죽으세요.", true, false, "death", "fly_into_wall", 1),
	LAVA_SPA("[ 용암 온천 VIP ]", "#FFD54F,#FF3D00", "용암에서 5번 죽으세요.", true, true, "death", "lava", 5),
	BEER_BOTTLE("[ 맥주병 ]", "#FFE08A,#5FA8D3", "3번 익사하세요.", true, true, "death", "drown", 3),
	DIET_SUCCESS("[ 다이어트 성공 ]", "#D8F3DC,#74C69D", "굶어 죽으세요.", true, false, "death", "starve", 1),
	CACTUS_HUG("[ 선인장 프리허그 ]", "#CFF09E,#3B8D4F", "선인장에 찔려 죽으세요.", true, false, "death", "cactus", 1),
	BERRY_ACCIDENT("[ 딸기밭 참사 ]", "#FFB3BA,#D7263D", "달콤한 열매 덤불에서 죽으세요.", true, false, "death", "sweet_berry_bush", 1),
	ANVIL_MOLE("[ 모루 맞은 두더지 ]", "#D7CCC8,#8D6E63", "떨어지는 모루에 맞아 죽으세요.", true, false, "death", "falling_anvil", 1),
	HONEYCOMB("[ 벌집 피자 ]", "#FFF176,#FFA000", "벌에 쏘여 죽으세요.", true, false, "death", "sting", 1),
	TELEPORT_FAIL("[ 순간이동 실패 ]", "#B2F7EF,#5E60CE", "엔더 진주의 충격으로 죽으세요.", true, false, "death", "ender_pearl", 1),
	BED_BOOM("[ 꿀잠 예약 실패 ]", "#FFC6FF,#EF476F", "네더나 엔드에서 침대를 터뜨려 죽으세요.", true, false, "death", "bad_respawn_point", 1),
	SANDWICH("[ 인간 샌드위치 ]", "#F4E1C1,#C08552", "블록에 끼여 질식사하세요.", true, false, "death", "in_wall", 1),
	ICICLE_SHOP("[ 고드름 맛집 ]", "#E3F6F5,#7FA9C9", "떨어지는 종유석에 맞아 죽으세요.", true, false, "death", "falling_stalactite", 1),
	NOISE_VICTIM("[ 층간소음 피해자 ]", "#A7FFEB,#1D7874", "워든의 음파에 맞아 죽으세요.", true, false, "death", "sonic_boom", 1),
	KARMA("[ 자업자득 ]", "#D0BFFF,#E8590C", "가시 갑옷에 되받아 죽으세요.", true, false, "death", "thorns", 1),
	BURNT_SOLES("[ 발바닥 화상 ]", "#FFCDB2,#E63946", "마그마 블록 위에서 죽으세요.", true, false, "death", "hot_floor", 1),
	CREEPER_FRIEND("[ 크리퍼 절친 ]", "#C5F277,#3BB143", "크리퍼에게 10번 죽으세요.", true, true, "killed_by", "CREEPER", 10),
	EXP_DONOR("[ 경험치 기부왕 ]", "#EDFFAB,#80C904", "경험치 레벨 30 이상을 들고 죽으세요.", true, false, "moment", "death_rich", 1),
	BLACKLIST("[ 보험사 블랙리스트 ]", "#E0E0E0,#EF5350", "사망 처리 비용을 30번 내세요.", true, true, "adv", "death_insurance", 30),
	FLOOR_BUDDY("[ 바닥과 한 몸 ]", "#DDD6F3,#FAACA8", "파티 중에 20번 기절하세요.", true, true, "knockout", "*", 20),

	// Jokes: everything else.
	DIRT_SPOON("[ 흙수저 ]", "#C8A27A,#8A5A3C", "인벤토리 36칸을 모두 흙으로 채우세요.", true, false, "moment", "all_dirt", 1),
	EXCAVATOR("[ 인간 포크레인 ]", "#FFD95A,#C07F00", "흙, 모래, 자갈을 합쳐 10,000개 캐세요.", true, true, "break", Names.SOIL, 10_000),
	EMPTY_WALLET("[ 통장이 텅장 ]", "#E5E5BE,#B08968", "레벨 10 이상에서 전 재산이 0원이 되세요.", true, false, "moment", "zero_money", 1),
	BITTEN_ANT("[ 물린 개미 ]", "#A7C7E7,#3366CC", "주식을 산 값의 절반 이하에 파세요.", true, false, "stock", "HALF", 1),
	TAZZA("[ 타짜 ]", "#FFD6A5,#D00000", "코인플립에서 5연승하세요.", true, true, "adv", "casino_coinflip_streak", 1),
	LEVER_LIFE("[ 레버에 건 인생 ]", "#FFF3B0,#9D4EDD", "슬롯머신을 300번 돌리세요.", true, true, "adv", "casino_slot", 300),
	NOT_COLD("[ 안 추운데요? ]", "#FFFFFF,#FFADAD", "갑옷 없이 프로즌 미스트에서 3분을 버티세요.", true, false, "mist_bare", "*", 180),
	CHATTERBOX("[ 입이 근질근질 ]", "#FFDAC1,#FF6F91", "채팅을 3,000번 치세요.", true, true, "chat", "*", 3_000),
	KEKEKE("[ ㅋㅋㅋㅋㅋ ]", "#FFFB7D,#85FFBD", "'ㅋ'을 10개 이상 넣은 채팅을 30번 치세요.", true, false, "moment", "laugh", 30),
	DAWN_MOOD("[ 새벽감성 ]", "#C3B1E1,#4B6CB7", "새벽 3시에서 5시 사이에 채팅을 30번 치세요.", true, false, "moment", "dawn_chat", 30),
	SEA_CLEANER("[ 바다 환경미화원 ]", "#BFFCC6,#2A9D8F", "낚시로 쓰레기를 50개 건지세요.", true, true, "fish", Names.JUNK, 50),
	BIG_CATCH("[ 월척인 줄 ]", "#A0E7E5,#FF8A5B", "낚싯대로 다른 플레이어를 낚으세요.", true, false, "hook", "PLAYER", 1),
	SNOWBALL_CAPTAIN("[ 눈싸움 대장 ]", "#F8FDFF,#6EC6FF", "다른 플레이어를 눈덩이로 100번 맞히세요.", true, true, "snowball_hit", "*", 100),
	ART_IS_BOOM("[ 예술은 폭발이다 ]", "#FFE066,#F03A47", "TNT를 100개 점화하세요.", true, true, "tnt", "*", 100),
	PAST_LIFE_RABBIT("[ 전생에 토끼 ]", "#FFF0F5,#E88DA8", "30,000번 점프하세요.", true, true, "stat", "JUMP", 30_000),
	NOT_A_THIEF("[ 도둑 아닙니다 ]", "#B8C0D4,#68728F", "3시간 동안 웅크리고 다니세요.", true, false, "stat", "SNEAK_TIME", 3 * Names.HOUR),
	STORAGE_INSPECTOR("[ 창고 감사관 ]", "#E8C07D,#9C6B30", "상자와 통을 1,000번 여세요.", true, true, "stat", "CHEST_OPENED|OPEN_BARREL", 1_000),
	LITTERER("[ 무단투기범 ]", "#D5E1A3,#8A9A5B", "아이템을 2,000번 버리세요.", true, false, "stat", "DROP_COUNT", 2_000),
	CAKE_LIE("[ 케이크는 진짜였다 ]", "#FFF1E6,#FF7096", "케이크를 30조각 드세요.", true, true, "stat", "CAKE_SLICES_EATEN", 30),
	DINGDONG("[ 딩동댕 ]", "#FFF3A3,#E6B422", "종을 100번 치세요.", true, true, "stat", "BELL_RING", 100),
	HAGGLER("[ 흥정의 달인 ]", "#D8F8B7,#3AAFA9", "주민과 300번 거래하세요.", true, true, "stat", "TRADED_WITH_VILLAGER", 300),
	STILL_EDIBLE("[ 아직 먹을 만함 ]", "#D0D98F,#8E6C4E", "썩은 살점을 30번 드세요.", true, true, "eat", "ROTTEN_FLESH", 30),
	NO_LICENSE("[ 복어 조리 무면허 ]", "#FFE97F,#F08A4B", "복어를 그냥 드세요.", true, false, "eat", "PUFFERFISH", 1),
	SPROUTED("[ 싹 난 감자 ]", "#E9E4A6,#7FB069", "독이 있는 감자를 5번 드세요.", true, false, "eat", "POISONOUS_POTATO", 5),
	DOCTOR_AWAY("[ 의사 출입금지 ]", "#FFF2B2,#F4A100", "황금 사과를 30번 드세요.", true, true, "eat", "GOLDEN_APPLE|ENCHANTED_GOLDEN_APPLE", 30),
	CHICKEN_DINNER("[ 오늘 저녁은 치킨 ]", "#FFE5B4,#E07A29", "닭을 100마리 잡으세요.", true, true, "kill", "CHICKEN", 100),
	SCRAP_DEALER("[ 고철상 ]", "#E3E3E3,#B07C5A", "철 골렘을 30마리 처치하세요.", true, true, "kill", "IRON_GOLEM", 30),
	SHEEP_BARBER("[ 양 전문 미용사 ]", "#FFFFFF,#F7A8C4", "양털을 100번 깎으세요.", true, true, "shear", "SHEEP", 100),
	PICKAXE_FUNERAL("[ 곡괭이 장의사 ]", "#CBC5B1,#7D8597", "곡괭이를 10개 부러뜨리세요.", true, true, "item_break", "*_PICKAXE", 10),
	GOLD_DIGGER("[ 금으로 땅 파는 사람 ]", "#FFF8B5,#FFC300", "금 도구를 5개 부러뜨리세요.", true, false, "item_break", "GOLDEN_PICKAXE|GOLDEN_SHOVEL|GOLDEN_AXE|GOLDEN_HOE|GOLDEN_SWORD", 5),
	PUMPKIN_HEAD("[ 호박이 넝쿨째 ]", "#FFD08A,#F77F00", "조각한 호박을 쓰고 5분을 지내세요.", true, false, "moment", "pumpkin_head", 10),
	AXOLOTL_BUTLER("[ 우파루파 집사 ]", "#FFD1DC,#C77DFF", "아홀로틀을 양동이에 담으세요.", true, true, "bucket", "AXOLOTL", 1),
	CLOUD_TAXI("[ 구름 택시 손님 ]", "#FFFFFF,#9AD0EC", "행복한 가스트를 타고 5km를 이동하세요.", true, true, "stat", "HAPPY_GHAST_ONE_CM", 500_000),
	FACTORY_CHIEF("[ 공장장 ]", "#F2E8C9,#E76F51", "물건을 10,000개 만드세요.", true, true, "craft", "*", 10_000),
	LOGGED_OUT_LIFE("[ 현생 로그아웃 ]", "#9BF6FF,#BDB2FF", "200시간 동안 플레이하세요.", true, true, "playtime", "*", 200 * Names.HOUR),
	MERRY_XMAS("[ 메리 크리스마스 ]", "&l#FF5C5C,#FFFFFF,#4CBB6C", "12월 25일에 접속하세요.", true, true, "moment", "christmas", 1),
	NEW_YEAR("[ 새해 첫 출석 ]", "#FFF4B8,#FF6B6B", "1월 1일에 접속하세요.", true, true, "moment", "new_year", 1),
	APRIL_FOOL("[ 진짜 관리자 아님 ]", "#B9FFB7,#FF9CF5", "4월 1일에 접속하세요.", true, false, "moment", "april_fool", 1),

	// Idols and their fandoms, for whoever says the name in the chat. Their other spellings count too, all without spaces and signs.
	GROUP_ISEGYE("〔 이세계아이돌 〕", "&l#FFB3DA,#B69CFF,#7FD8FF", "이세계아이돌|이세돌|ISEGYEIDOL"),
	FANDOM_ISEGYE("〔 이파리 〕", "&l#FFB3DA,#B69CFF,#7FD8FF", "이파리|IPARI"),
	GROUP_STELLIVE("〔 스텔라이브 〕", "&l#FFC2E2,#C9B8FF,#A6E3FF", "스텔라이브|STELLIVE"),
	FANDOM_STELLIVE("〔 파스텔 〕", "&l#FFC2E2,#C9B8FF,#A6E3FF", "파스텔|PASTEL"),
	GROUP_PLAVE("〔 플레이브 〕", "&l#8FE3FF,#A79BFF,#FF9ED2", "플레이브|PLAVE"),
	FANDOM_PLAVE("〔 플리 〕", "&l#8FE3FF,#A79BFF,#FF9ED2", "플리|PLLI"),
	GROUP_HONEYZ("〔 허니즈 〕", "&l#FFF0A0,#FFB938,#FF8A3D", "허니즈|HONEYZ"),
	FANDOM_HONEYZ("〔 젤리 〕", "&l#FFF0A0,#FFB938,#FF8A3D", "젤리|ZELLY"),
	GROUP_SKINZ("〔 스킨즈 〕", "&l#E8ECF5,#8C9BFF,#4A3FC9", "스킨즈|SKINZ"),
	FANDOM_SKINZ("〔 킨디 〕", "&l#E8ECF5,#8C9BFF,#4A3FC9", "킨디|KINDY"),
	GROUP_OWIS("〔 오위스 〕", "&l#D9C8FF,#8AA8FF,#4C62C9", "오위스|OWIS"),
	FANDOM_OWIS("〔 이즈 〕", "&l#D9C8FF,#8AA8FF,#4C62C9", "이즈|IZZ"),
	GROUP_SKIPHIX("〔 스키픽스 〕", "&l#FFE38A,#FF9A4D,#E8476B", "스키픽스|SKIPHIX"),
	FANDOM_SKIPHIX("〔 솔라리스 〕", "&l#FFE38A,#FF9A4D,#E8476B", "솔라리스|SOLARIS"),
	GROUP_MAVE("〔 메이브 〕", "&l#C8FFF4,#6FD3FF,#9A6BFF", "메이브|MAVE"),
	FANDOM_MAVE("〔 메이즈 〕", "&l#C8FFF4,#6FD3FF,#9A6BFF", "메이즈|MAZE"),
	GROUP_BTS("〔 방탄소년단 〕", "&l#D9B8FF,#8E5BE8", "방탄소년단|방탄|BTS"),
	FANDOM_BTS("〔 아미 〕", "&l#D9B8FF,#8E5BE8", "아미|ARMY"),
	GROUP_BLACKPINK("〔 블랙핑크 〕", "&l#FFC0DC,#F2559B", "블랙핑크|블핑|BLACKPINK"),
	FANDOM_BLACKPINK("〔 블링크 〕", "&l#FFC0DC,#F2559B", "블링크|BLINK"),
	GROUP_TWICE("〔 트와이스 〕", "&l#FFCF9E,#FF5FA2", "트와이스|TWICE"),
	FANDOM_TWICE("〔 원스 〕", "&l#FFCF9E,#FF5FA2", "원스|ONCE"),
	GROUP_EXO("〔 엑소 〕", "&l#F2F2F2,#A9B0BD", "엑소|EXO"),
	FANDOM_EXO("〔 엑소엘 〕", "&l#F2F2F2,#A9B0BD", "엑소엘|EXOL"),
	GROUP_SEVENTEEN("〔 세븐틴 〕", "&l#FBC9C6,#92A8D1", "세븐틴|세봉|SEVENTEEN"),
	FANDOM_SEVENTEEN("〔 캐럿 〕", "&l#FBC9C6,#92A8D1", "캐럿|CARAT"),
	GROUP_NCT("〔 엔시티 〕", "&l#DAFF9E,#5FD13A", "엔시티|NCT"),
	FANDOM_NCT("〔 시즈니 〕", "&l#DAFF9E,#5FD13A", "시즈니|NCTZEN|엔시티즌"),
	GROUP_NEWJEANS("〔 뉴진스 〕", "&l#CFE4FF,#5B8DEF", "뉴진스|NEWJEANS"),
	FANDOM_NEWJEANS("〔 버니즈 〕", "&l#CFE4FF,#5B8DEF", "버니즈|BUNNIES"),
	GROUP_IVE("〔 아이브 〕", "&l#FFD0D8,#F0386B", "아이브|IVE"),
	FANDOM_IVE("〔 다이브 〕", "&l#FFD0D8,#F0386B", "다이브|DIVE"),
	GROUP_AESPA("〔 에스파 〕", "&l#D8D4FF,#8D7BE8,#5B4FA8", "에스파|AESPA"),
	FANDOM_AESPA("〔 마이 〕", "&l#D8D4FF,#8D7BE8,#5B4FA8", "마이|MY"),
	GROUP_LESSERAFIM("〔 르세라핌 〕", "&l#CFE0FF,#4169E1", "르세라핌|LESSERAFIM"),
	FANDOM_LESSERAFIM("〔 피어나 〕", "&l#CFE0FF,#4169E1", "피어나|FEARNOT"),
	GROUP_IDLE("〔 아이들 〕", "&l#FFA0A8,#C4122F", "아이들|여자아이들|IDLE|GIDLE"),
	FANDOM_IDLE("〔 네버랜드 〕", "&l#FFA0A8,#C4122F", "네버랜드|NEVERLAND"),
	GROUP_ITZY("〔 있지 〕", "&l#FF9AD5,#FF5C8A,#FFB84D", "있지|ITZY"),
	FANDOM_ITZY("〔 믿지 〕", "&l#FF9AD5,#FF5C8A,#FFB84D", "믿지|MIDZY"),
	GROUP_STRAYKIDS("〔 스트레이 키즈 〕", "&l#FF8A7A,#C41E3A", "스트레이키즈|스키즈|STRAYKIDS"),
	FANDOM_STRAYKIDS("〔 스테이 〕", "&l#FF8A7A,#C41E3A", "스테이|STAY"),
	GROUP_TXT("〔 투모로우바이투게더 〕", "&l#C4F1FF,#74C7EC", "투모로우바이투게더|투바투|TXT|TOMORROWXTOGETHER"),
	FANDOM_TXT("〔 모아 〕", "&l#C4F1FF,#74C7EC", "모아|MOA"),
	GROUP_ENHYPEN("〔 엔하이픈 〕", "&l#F5E6D3,#C79A6B", "엔하이픈|ENHYPEN"),
	FANDOM_ENHYPEN("〔 엔진 〕", "&l#F5E6D3,#C79A6B", "엔진|ENGENE"),
	GROUP_REDVELVET("〔 레드벨벳 〕", "&l#FFC2A8,#E8504A", "레드벨벳|레벨|REDVELVET"),
	FANDOM_REDVELVET("〔 레베럽 〕", "&l#FFC2A8,#E8504A", "레베럽|REVELUV"),
	GROUP_SHINEE("〔 샤이니 〕", "&l#C9FFF2,#4FD6C0", "샤이니|SHINEE"),
	FANDOM_SHINEE("〔 샤월 〕", "&l#C9FFF2,#4FD6C0", "샤월|SHAWOL|샤이니월드"),
	GROUP_BIGBANG("〔 빅뱅 〕", "&l#FFF29A,#F2C200", "빅뱅|BIGBANG"),
	FANDOM_BIGBANG("〔 V.I.P 〕", "&l#FFF29A,#F2C200", "VIP|브이아이피"),
	GROUP_SNSD("〔 소녀시대 〕", "&l#FFD6EC,#F48FB8", "소녀시대|소시|SNSD|GIRLSGENERATION"),
	FANDOM_SNSD("〔 소원 〕", "&l#FFD6EC,#F48FB8", "소원|SONE"),
	GROUP_SUPERJUNIOR("〔 슈퍼주니어 〕", "&l#BFD4FF,#2F6BE0", "슈퍼주니어|슈주|SUPERJUNIOR"),
	FANDOM_SUPERJUNIOR("〔 엘프 〕", "&l#BFD4FF,#2F6BE0", "엘프|ELF"),
	GROUP_2NE1("〔 투애니원 〕", "&l#FFB0D8,#E6007E", "투애니원|2NE1"),
	FANDOM_2NE1("〔 블랙잭 〕", "&l#FFB0D8,#E6007E", "블랙잭|BLACKJACK"),
	GROUP_TVXQ("〔 동방신기 〕", "&l#FFA59B,#D7141A", "동방신기|TVXQ"),
	FANDOM_TVXQ("〔 카시오페아 〕", "&l#FFA59B,#D7141A", "카시오페아|CASSIOPEIA"),
	GROUP_GOT7("〔 갓세븐 〕", "&l#D5FFC2,#57B947", "갓세븐|GOT7"),
	FANDOM_GOT7("〔 아가새 〕", "&l#D5FFC2,#57B947", "아가새|IGOT7"),
	GROUP_MONSTAX("〔 몬스타엑스 〕", "&l#E3C3FF,#A64DE0", "몬스타엑스|몬엑|MONSTAX"),
	FANDOM_MONSTAX("〔 몬베베 〕", "&l#E3C3FF,#A64DE0", "몬베베|MONBEBE"),
	GROUP_ATEEZ("〔 에이티즈 〕", "&l#FFC58A,#F2701D", "에이티즈|ATEEZ"),
	FANDOM_ATEEZ("〔 에이티니 〕", "&l#FFC58A,#F2701D", "에이티니|ATINY"),
	GROUP_THEBOYZ("〔 더보이즈 〕", "&l#FFC4CB,#E8304A", "더보이즈|THEBOYZ"),
	FANDOM_THEBOYZ("〔 더비 〕", "&l#FFC4CB,#E8304A", "더비|THEB"),
	GROUP_TREASURE("〔 트레저 〕", "&l#CFEBFF,#4FA8E8", "트레저|TREASURE"),
	FANDOM_TREASURE("〔 트메 〕", "&l#CFEBFF,#4FA8E8", "트메|TREASUREMAKER|트레저메이커"),
	GROUP_NMIXX("〔 엔믹스 〕", "&l#FFE08A,#7FD6C2,#6E8BFF", "엔믹스|NMIXX"),
	FANDOM_NMIXX("〔 엔써 〕", "&l#FFE08A,#7FD6C2,#6E8BFF", "엔써|NSWER"),
	GROUP_KISSOFLIFE("〔 키스오브라이프 〕", "&l#FFA8B8,#D81E5B", "키스오브라이프|키오프|KISSOFLIFE|KIOF"),
	FANDOM_KISSOFLIFE("〔 키씨 〕", "&l#FFA8B8,#D81E5B", "키씨|KISSY"),
	GROUP_BABYMONSTER("〔 베이비몬스터 〕", "&l#FF9C8F,#C91F37", "베이비몬스터|베몬|BABYMONSTER"),
	FANDOM_BABYMONSTER("〔 몬스티즈 〕", "&l#FF9C8F,#C91F37", "몬스티즈|MONSTIEZ"),
	GROUP_ILLIT("〔 아일릿 〕", "&l#FFE3F1,#C9A6FF", "아일릿|ILLIT"),
	FANDOM_ILLIT("〔 글릿 〕", "&l#FFE3F1,#C9A6FF", "글릿|GLLIT"),
	GROUP_RIIZE("〔 라이즈 〕", "&l#FFD09A,#FF7A1F", "라이즈|RIIZE"),
	FANDOM_RIIZE("〔 브리즈 〕", "&l#FFD09A,#FF7A1F", "브리즈|BRIIZE"),
	GROUP_BOYNEXTDOOR("〔 보이넥스트도어 〕", "&l#CFE8FF,#3C8DFF", "보이넥스트도어|보넥도|BOYNEXTDOOR"),
	FANDOM_BOYNEXTDOOR("〔 원도어 〕", "&l#CFE8FF,#3C8DFF", "원도어|ONEDOOR"),
	GROUP_ZEROBASEONE("〔 제로베이스원 〕", "&l#C7F3FF,#4A8CFF,#2F4FBF", "제로베이스원|제베원|ZEROBASEONE|ZB1"),
	FANDOM_ZEROBASEONE("〔 제로즈 〕", "&l#C7F3FF,#4A8CFF,#2F4FBF", "제로즈|ZEROSE"),
	GROUP_TWS("〔 투어스 〕", "&l#D6FBFF,#6CC8F2", "투어스|TWS"),
	FANDOM_TWS("〔 사이 〕", "&l#D6FBFF,#6CC8F2", "사이|SAI|42"),
	GROUP_FROMIS9("〔 프로미스나인 〕", "&l#D4F5FF,#6BC4E8", "프로미스나인|프롬|FROMIS9"),
	FANDOM_FROMIS9("〔 플로버 〕", "&l#D4F5FF,#6BC4E8", "플로버|FLOVER"),
	GROUP_MAMAMOO("〔 마마무 〕", "&l#E8F7A0,#7FC241", "마마무|MAMAMOO"),
	FANDOM_MAMAMOO("〔 무무 〕", "&l#E8F7A0,#7FC241", "무무|MOOMOO"),
	GROUP_OHMYGIRL("〔 오마이걸 〕", "&l#FFE6F0,#B5D8FF,#C6B3FF", "오마이걸|OHMYGIRL"),
	FANDOM_OHMYGIRL("〔 미라클 〕", "&l#FFE6F0,#B5D8FF,#C6B3FF", "미라클|MIRACLE"),
	GROUP_APINK("〔 에이핑크 〕", "&l#FFE0EA,#FF8FB1", "에이핑크|APINK"),
	FANDOM_APINK("〔 판다 〕", "&l#FFE0EA,#FF8FB1", "판다|PANDA"),
	GROUP_GFRIEND("〔 여자친구 〕", "&l#D8FFF0,#4FC3C9,#8E7BE0", "여자친구|GFRIEND"),
	FANDOM_GFRIEND("〔 버디 〕", "&l#D8FFF0,#4FC3C9,#8E7BE0", "버디|BUDDY"),
	GROUP_STAYC("〔 스테이씨 〕", "&l#FFCBE6,#FF6FAE,#FFA24D", "스테이씨|STAYC"),
	FANDOM_STAYC("〔 스윗 〕", "&l#FFCBE6,#FF6FAE,#FFA24D", "스윗|SWITH"),
	GROUP_KEP1ER("〔 케플러 〕", "&l#E4DAFF,#8F7BEA", "케플러|KEP1ER"),
	FANDOM_KEP1ER("〔 케플리안 〕", "&l#E4DAFF,#8F7BEA", "케플리안|KEP1IAN"),
	GROUP_DAY6("〔 데이식스 〕", "&l#D7F7DC,#3FB68B", "데이식스|DAY6"),
	FANDOM_DAY6("〔 마이데이 〕", "&l#D7F7DC,#3FB68B", "마이데이|MYDAY"),
	GROUP_WINNER("〔 위너 〕", "&l#CFE6FF,#2D6FD0", "위너|WINNER"),
	FANDOM_WINNER("〔 이너서클 〕", "&l#CFE6FF,#2D6FD0", "이너서클|INNERCIRCLE"),
	GROUP_IKON("〔 아이콘 〕", "&l#FFB59E,#E23B2E", "아이콘|IKON"),
	FANDOM_IKON("〔 아이코닉 〕", "&l#FFB59E,#E23B2E", "아이코닉|IKONIC"),
	GROUP_BTOB("〔 비투비 〕", "&l#C9E9FF,#3FA2E8", "비투비|BTOB"),
	FANDOM_BTOB("〔 멜로디 〕", "&l#C9E9FF,#3FA2E8", "멜로디|MELODY"),
	GROUP_INFINITE("〔 인피니트 〕", "&l#F2DFA8,#B8923A", "인피니트|INFINITE"),
	FANDOM_INFINITE("〔 인스피릿 〕", "&l#F2DFA8,#B8923A", "인스피릿|INSPIRIT"),
	GROUP_HIGHLIGHT("〔 하이라이트 〕", "&l#F5F5F5,#8F9DB0", "하이라이트|HIGHLIGHT"),
	FANDOM_HIGHLIGHT("〔 라이트 〕", "&l#F5F5F5,#8F9DB0", "라이트|LIGHT"),
	GROUP_VIXX("〔 빅스 〕", "&l#DCE3FF,#2E4A9E", "빅스|VIXX"),
	FANDOM_VIXX("〔 별빛 〕", "&l#DCE3FF,#2E4A9E", "별빛|STARLIGHT"),
	GROUP_WJSN("〔 우주소녀 〕", "&l#FFD9E8,#9B8CFF", "우주소녀|우소|WJSN"),
	FANDOM_WJSN("〔 우정 〕", "&l#FFD9E8,#9B8CFF", "우정|UJUNG"),
	GROUP_LOONA("〔 이달의 소녀 〕", "&l#F5F0D8,#A8B4D8", "이달의소녀|이달소|LOONA"),
	FANDOM_LOONA("〔 오빛 〕", "&l#F5F0D8,#A8B4D8", "오빛|ORBIT"),
	GROUP_TRIPLES("〔 트리플에스 〕", "&l#C8D0FF,#6A5CFF", "트리플에스|TRIPLES"),
	FANDOM_TRIPLES("〔 웨이브 〕", "&l#C8D0FF,#6A5CFF", "웨이브|WAV"),
	GROUP_IU("〔 아이유 〕", "&l#E3CCFF,#9A6BE0", "아이유|IU"),
	FANDOM_IU("〔 유애나 〕", "&l#E3CCFF,#9A6BE0", "유애나|UAENA"),
	GROUP_IZONE("〔 아이즈원 〕", "&l#FFC8DD,#F1388F", "아이즈원|IZONE"),
	FANDOM_IZONE("〔 위즈원 〕", "&l#FFC8DD,#F1388F", "위즈원|WIZONE"),
	GROUP_WANNAONE("〔 워너원 〕", "&l#FFD6E0,#E0559A", "워너원|WANNAONE"),
	FANDOM_WANNAONE("〔 워너블 〕", "&l#FFD6E0,#E0559A", "워너블|WANNABLE"),
	GROUP_HOT("〔 H.O.T. 〕", "&l#FFFFFF,#C9D3E0", "HOT|에이치오티"),
	FANDOM_HOT("〔 클럽 H.O.T. 〕", "&l#FFFFFF,#C9D3E0", "클럽HOT|클럽에이치오티"),
	GROUP_SECHSKIES("〔 젝스키스 〕", "&l#FFF6A8,#F5C400", "젝스키스|젝키|SECHSKIES"),
	FANDOM_SECHSKIES("〔 옐로우키스 〕", "&l#FFF6A8,#F5C400", "옐로우키스|옐키|YELLOWKIES"),
	GROUP_GOD("〔 god 〕", "&l#C9E4FF,#5CA8F0", "GOD|지오디"),
	FANDOM_GOD("〔 팬지오디 〕", "&l#C9E4FF,#5CA8F0", "팬지오디|FANGOD"),
	GROUP_QWER("〔 QWER 〕", "&l#FFB3C1,#8FB8FF,#B7F0A8", "QWER|큐떱|큐더블유이알"),
	FANDOM_QWER("〔 바위게 〕", "&l#FFB3C1,#8FB8FF,#B7F0A8", "바위게|BAWIGE"),
	GROUP_HEARTS2HEARTS("〔 하츠투하츠 〕", "&l#FFD3E4,#FF6F91", "하츠투하츠|하투하|HEARTS2HEARTS|H2H"),
	FANDOM_HEARTS2HEARTS("〔 하츄 〕", "&l#FFD3E4,#FF6F91", "하츄|S2U"),
	GROUP_KIIIKIII("〔 키키 〕", "&l#D9FFB8,#4CCB7A", "키키|KIIIKIII"),
	FANDOM_KIIIKIII("〔 티키 〕", "&l#D9FFB8,#4CCB7A", "티키|TIIIKIII"),
	GROUP_IZNA("〔 이즈나 〕", "&l#D5E1FF,#7A8CFF", "이즈나|IZNA"),
	FANDOM_IZNA("〔 나야 〕", "&l#D5E1FF,#7A8CFF", "나야|NAYA"),
	GROUP_CORTIS("〔 코르티스 〕", "&l#E6FF9A,#6BCB3D", "코르티스|CORTIS"),
	FANDOM_CORTIS("〔 코어 〕", "&l#E6FF9A,#6BCB3D", "코어|COER"),
	GROUP_CRAVITY("〔 크래비티 〕", "&l#E0E4EC,#7D8CA8", "크래비티|CRAVITY"),
	FANDOM_CRAVITY("〔 러비티 〕", "&l#E0E4EC,#7D8CA8", "러비티|LUVITY"),
	;

	private final String prefix;
	private final String description;
	private final boolean reusable;
	private final boolean  isPublic;
	/** What has to happen, reported by the paper module and counted in its MissionPrefixTracker. Null: granted by code of its own. */
	private final @Nullable String trigger;
	private final @NotNull List<String> subjects;
	private final int goal;

	MissionPrefix(String prefix, String description, boolean reusable, boolean isPublic) {
		this.prefix = prefix;
        this.description = description;
        this.reusable = reusable;
        this.isPublic = isPublic;
		this.trigger = null;
		this.subjects = List.of();
		this.goal = 0;
    }

	/**
	 * @param colors   gradient stops like {@code "#FF0000,#FFFF00"}, with {@code "&l"} in front for bold
	 * @param subjects names split by {@code |}; a {@code *} at the start or the end stands for anything
	 */
	MissionPrefix(String text, String colors, String description, boolean reusable, boolean isPublic,
			@NotNull String trigger, String subjects, int goal) {
		boolean bold = colors.startsWith("&l");
		this.prefix = ColorUtils.gradient(text, bold, (bold ? colors.substring(2) : colors).split(","));
		this.description = description;
		this.reusable = reusable;
		this.isPublic = isPublic;
		this.trigger = trigger;
		this.subjects = List.of(subjects.split("\\|"));
		this.goal = goal;
	}

	/** A name to call out in the chat. @param names as {@link #heard} hears them */
	MissionPrefix(String text, String colors, String names) {
		this(text, colors, "채팅으로 '" + text.substring(2, text.length() - 2) + "' 한 마디만 외치세요.", true, true, "cheer", names, 1);
	}

	/** What a whole chat message says, without spaces, signs and case. */
	public static @NotNull String heard(@NotNull String message) {
		return message.replaceAll("[^\\p{L}\\p{N}]", "").toUpperCase(Locale.ROOT);
	}

	/** Bukkit names used by more than one title. */
	private static final class Names {
		static final int HOUR = 72_000; // ticks
		static final String STONE = "STONE|COBBLESTONE|DEEPSLATE|COBBLED_DEEPSLATE|ANDESITE|DIORITE|GRANITE|TUFF|CALCITE";
		static final String SOIL = "DIRT|GRASS_BLOCK|COARSE_DIRT|PODZOL|ROOTED_DIRT|MUD|MYCELIUM|DIRT_PATH|SAND|RED_SAND|GRAVEL";
		static final String FLOWER = "*_TULIP|POPPY|DANDELION|BLUE_ORCHID|ALLIUM|AZURE_BLUET|OXEYE_DAISY|CORNFLOWER|LILY_OF_THE_VALLEY"
				+ "|SUNFLOWER|LILAC|ROSE_BUSH|PEONY|TORCHFLOWER";
		static final String ZOMBIE = "ZOMBIE|ZOMBIE_VILLAGER|HUSK|DROWNED";
		static final String UNDEAD = ZOMBIE + "|SKELETON|STRAY|BOGGED|WITHER_SKELETON|ZOMBIFIED_PIGLIN|PHANTOM";
		/** AIR: the fisherman's passive turns junk into money before anyone else sees it. */
		static final String JUNK = "LILY_PAD|BOWL|LEATHER|LEATHER_BOOTS|ROTTEN_FLESH|STICK|STRING|GLASS_BOTTLE|BONE|INK_SAC|TRIPWIRE_HOOK|AIR";
	}

	public boolean matches(@NotNull String subject) {
		for (String s : subjects) {
			if (s.equals("*") || s.equals(subject)) return true;
			if (s.startsWith("*") && subject.endsWith(s.substring(1))) return true;
			if (s.endsWith("*") && subject.startsWith(s.substring(0, s.length() - 1))) return true;
		}
		return false;
	}

	@Override
	public @NotNull Component prefix() {
		return ColorUtils.chat(this.prefix);
	}
}
