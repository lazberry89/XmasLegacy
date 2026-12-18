# 오픈 전 점검 보고서 (2026-12-17, 오픈 D-8)

이번 점검은 두 가지를 봤습니다. 하나는 부실하거나 위험한 코드이고, 다른 하나는 컨텐츠끼리 이어지지 않는 곳입니다.
고칠 수 있는 것은 고쳤고, 기획 결정이 필요한 것은 아래 "결정이 필요한 것"에 모았습니다.

## 점검 방법과 한계

- 2026-11-29 전체 점검(`.claude/notes/audit-2026-11-29.md`) 이후 바뀐 코드를 다시 봤습니다. 파일 288개, 약 1만 2천 줄입니다.
- 프로젝트 전체를 놓고 확인한 것은 다섯 가지입니다.
  - 명령어 등록: plugin.yml과 코드가 일치하는지
  - 아무 곳에서도 쓰지 않는 클래스
  - 권한 검사가 빠진 명령어
  - 돈이 생기는 곳
  - 퀘스트·칭호·후원이 실제로 연결되어 있는지
- 정적 분석만 했습니다. 게임 안이나 실제 DB·Redis·웹 API에서는 확인하지 않았습니다.
- 홈서버(192.168.45.51)에 SSH로 접속되지 않아, 서버 설정과 NPC 플러그인 설정은 보지 못했습니다.
- `collectors`와 `huntingZone`은 CLAUDE.md에 따라 제외했습니다.
- 검증: `:common:test`, `:paper:test`, `:velocity:test`, 두 `shadowJar` 빌드가 모두 통과했습니다.

## 1. 고친 것

### 보안·악용 (오픈 전 필수)

| 위치 | 문제 | 수정 |
|---|---|---|
| `ghost/GhostCommand` (`/vanish`) | 권한 검사가 없었습니다. 일반 유저도 투명 상태가 되고 이름을 숨길 수 있었습니다. | `Perms.admin(p, "vanish")` 검사를 넣었습니다. |
| `role/passive/.../BlackSmithPassiveListener` | 대장장이 도구를 우클릭하면 30초마다 최상위 재료인 PrismFractal 5개가 공짜로 나왔습니다. 커밋 "todo: blacksmith logics"에 들어간 테스트 코드입니다. | 지급 부분을 지웠습니다. 강화창이 열리고 30초 쿨다운이 걸리는 동작은 그대로입니다. |
| `role/passive/.../HunterPassiveListener` | 스포너에서 나온 몹을 잡아도 사냥꾼 처치 보상(50~1,200원)이 나왔습니다. 스포너 앞에 잠수 농장을 두면 돈이 계속 생깁니다. | 스폰 원인이 `SPAWNER`, `SPAWNER_EGG`, `TRIAL_SPAWNER`인 몹은 보상하지 않습니다. 퀘스트 처치 수에는 그대로 들어갑니다. |
| `rank/command/RankCommand` | `/rank <이름>`이 메인 스레드에서 `Bukkit.getOfflinePlayer(String)`을 불렀습니다. 서버가 모르는 이름이면 Mojang에 묻느라 서버가 멈추므로, 이름을 바꿔 가며 연타하면 서버를 멈출 수 있었습니다. | `getOfflinePlayerIfCached`로 바꿨습니다. |

### 데이터 손실

| 위치 | 문제 | 수정 |
|---|---|---|
| `teleporter/command/TeleporterCommand` | 포탈은 서버를 정상 종료할 때만 저장됐습니다. 크래시가 나면 그동안 만든 포탈이 사라졌습니다. | `/portal create`와 `/portal remove` 직후 바로 저장합니다. |

### 연결이 끊겨 있던 것

| 위치 | 문제 | 수정 |
|---|---|---|
| 직업 숙련도 → 수입 | 숙련도와 티어를 올려도 칭호만 받았고 게임에는 아무 효과가 없었습니다. README에 적힌 "작물/광물/생선 판매 추가금"도 구현되어 있지 않았습니다. | 자기 직업 상점에 팔면 +10%, 숙련도 한 단계마다 +2.5%를 더 받습니다. INFINITE에서 +30%입니다. 판매할 때 액션바에 보너스가 표시됩니다. (`RoleShop.sellValue`, 테스트 `RoleShopBonusTest`) |
| 미션 칭호 4종 + 숨김 1종 | `/미션칭호`에 획득 조건은 보이는데, 실제로 지급하는 코드는 SUPER_RICH 하나뿐이었습니다. | 아래 표의 조건대로 지급합니다. |
| 사전예약 보상 | 최근 100명만 확인해서, 일찍 예약한 사람은 보상을 받지 못했습니다. | 목록 전체를 100명씩 끝까지 읽고 5분간 캐시합니다. 웹이 `offset`을 무시하면 같은 페이지가 반복되는데, 이때는 더 읽지 않고 멈춥니다. 웹 요청이 실패하면 보상하지 않고, 다음 접속 때 다시 확인합니다. |
| 명령어 안내 | 유저가 쓸 수 있는 명령어를 게임 안에서 알려 주는 곳이 없었습니다. | `/도움말`(`/명령어`, `/메뉴`)을 추가했습니다. 명령어를 클릭하면 채팅창에 입력됩니다. 필수 퀘스트가 남은 유저에게는 접속할 때 `/도움말`도 안내합니다. |
| plugin.yml | 코드가 없는 명령어 5개(`/직업선택`, `/log`, `/second`, `/wild`, `/nightmare`)가 등록되어 있었습니다. 입력하면 사용법만 나오고 아무 일도 일어나지 않았고, 특히 `/직업선택`은 README에도 안내되어 있었습니다. | plugin.yml에서 지우고 README를 고쳤습니다. 직업 선택은 원래대로 직업책으로 합니다. |

미션 칭호 지급 조건 (`prefix/MissionPrefixListener`, `prefix/MissionPrefixTask`, `ProductActionManager`):

| 칭호 | 지급 조건 | 주인 수 |
|---|---|---|
| FIRST_JOINER (세계최초) | 웹이 서버를 오픈 상태(`addressRevealed`)로 알린 뒤, 처음 접속한 유저 | 1명 |
| THOUSAND_RICH (천만부자) | 보유 금액이 1천만원 이상인 첫 유저 (30초마다 확인) | 1명 |
| DIRT_SAND_GRAVEL (흙흙모래모래자갈자갈) | 흙·모래·자갈 종류를 합쳐 1,000블록 채굴 | 누구나 |
| FROZE_TO_DEATH (Let It Go, 숨김) | 동상(FREEZE)으로 처음 사망한 유저 | 1명 |
| VIP / V_VIP | 웹 후원 상품을 1회 / 5회 지급받음 | 누구나 |

- 주인이 1명인 칭호는 OP나 `xmaslegacy.admin.prefix` 권한이 있는 사람에게는 지급하지 않습니다. 관리자가 오픈 전 테스트 중에 먼저 가져가는 것을 막기 위해서입니다.
- 주인이 1명인 칭호를 누가 얻으면 서버 전체에 공지합니다.

## 2. 결정이 필요한 것 (코드는 그대로 둠)

1. **시즌 패스(`ProductType.SEASON_PASS`)는 지급 코드가 없습니다.** 웹 상점에서 팔고 있다면 결제가 "대기" 상태로 영원히 남고 아무것도 지급되지 않습니다. 오픈 전에 판매를 내리거나 내용을 정해야 합니다. 다른 상품은 `api/donate/action`에 액션 클래스를 하나 추가하는 방식으로 붙습니다.
2. **유저가 직업 상점을 어떻게 여는지 코드로는 알 수 없습니다.** 상점은 `/shop <farmer|miner|fisherman|hunter>`로만 열립니다. plugin.yml 설명은 "test shop open command"이고 권한 검사가 없습니다.
   - 외부 NPC 플러그인이 이 명령어를 실행하는 구조라면 문제없지만, 직접 입력하면 어디서나 모든 직업 상점을 쓸 수 있습니다.
   - 서버의 NPC 설정을 확인해 주세요. `/도움말`에는 넣지 않았습니다.
3. **개인 상인(`role/shop/RegionShop`)은 연결되어 있지 않습니다.** 스폰알 아이템과 상인 생성 코드는 있습니다. 하지만 스폰알을 주는 곳, 우클릭으로 상인을 소환하는 리스너, 상인을 클릭하면 상점을 여는 처리가 모두 없습니다. 판매처와 가격을 정하면 리스너 하나로 연결할 수 있습니다.
4. **개인 주식 보관함(`stock/container`)을 여는 곳이 없습니다.** 저장과 불러오기만 돌고 있습니다. 쓰지 않을 거라면 지워도 됩니다.
5. **가챠 번들은 `/gacha` 관리자 명령어로만 만들어집니다.** 관리자가 진열대 상점(쇼케이스)에 번들을 등록해서 파는 구조라면 괜찮습니다. 그렇지 않다면 유저가 번들을 얻을 방법이 없습니다.
6. **`/강화`는 누구나 어디서나 강화창을 엽니다.** 2026-11-21 커밋에서 의도적으로 연 것입니다. 그래서 README의 "대장장이: 어디서든 무기 강화"는 대장장이만의 혜택이 아닙니다. 대장장이에게 남은 혜택은 강화 경험치와 마법 정수입니다.
7. **레벨과 티어에는 아직 효과가 없습니다.** 칭호만 받습니다. 숙련도는 이번에 판매 보너스가 생겼습니다. 티어에도 혜택을 줄지 정해 주세요. 예: 가방 칸 확장, 상점 할인, 데일리 퀘스트 보상 배율.
8. **직업은 한 번 정하면 유저가 바꿀 수 없습니다.** 관리자 `/role`로만 바꿀 수 있습니다. 비싼 비용을 받고 바꿔 주는 기능을 둘지 정해 주세요. 돈을 쓰게 만드는 곳도 됩니다.
9. 2026-11-29 점검에서 남아 있던 결정들입니다.
   - 광부는 직접 설치한 광석을 다시 캐도 경험치를 받습니다.
   - 시체상자는 아무나 열 수 있습니다.
   - 진행 중인 건축은 정상 종료할 때만 저장됩니다.
   - 서버가 꺼질 때 열려 있던 코인플립·강화창의 아이템은 사라집니다.

## 3. 작은 것 (오픈 후에 해도 됨)

- 도면 건축이 오프라인 중에 끝나면 완공 알림이 가지 않습니다 (`BluePrintManager`의 TODO).
- 후원 지급이 "지급됨"으로 기록된 뒤 실제 지급에 실패하면 복구하는 처리가 없습니다 (`ProductActionManager`의 TODO). 로그에는 남습니다.
- 쓰지 않는 빈 클래스가 있습니다: `TranscendenceManager`, `PrefixMission`, `RegionPermissionChangeEvent`(`getHandlers()`가 null을 반환해서 호출하면 오류), `PortalModuleConfig`, `ShopSelectionGui`, `utils`의 `BarCreator`, `FireworkCreator`, `ParseItem`, `ParseUser`, `Spectate`, `Volatile`, `PlaytimeData`.
- 주인이 1명인 칭호를 줄 때 DB 오류가 나면, 그 서버는 재시작할 때까지 그 칭호를 "이미 주인이 있음"으로 보고 다시 시도하지 않습니다.

## 4. 오픈 전 확인할 것 (게임 안에서)

1. 일반 계정으로 `/vanish`를 입력하면 거부되는지
2. 직업 상점에서 팔 때 액션바에 "직업 보너스 +10%"가 뜨는지, 다른 직업 상점에서는 뜨지 않는지
3. `/도움말` 클릭이 Java와 Bedrock에서 모두 동작하는지
4. `/portal create` 직후 서버를 강제 종료해도 포탈이 남는지
5. 사전예약 보상이 예약 순서와 상관없이 지급되는지 (웹이 `prereg/list?offset=`을 지원하는지)
6. 웹의 서버 정보가 오픈 순간에 `addressRevealed=true`로 바뀌는지. 이 값이 세계최초 칭호의 기준입니다.
7. 서버의 NPC가 직업 상점을 어떻게 여는지 (위 결정 2번)

## 바뀐 파일

- 공용: `ProductRecordRepository`, `ProductRecordManager` (지급 횟수 조회), `MissionPrefix` (설명 문구)
- paper:
  - 새 파일: `HelpCommand`, `MissionPrefixListener`, `MissionPrefixTask`
  - 수정: `GhostCommand`, `BlackSmithPassiveListener`, `HunterPassiveListener`, `RankCommand`, `TeleporterCommand`, `RoleShop` 외 상점 4개, `ProductActionManager`, `ServerApiManager`, `WebApiClient`, `QuestListener`, `plugin.yml`
- 테스트: `RoleShopBonusTest`
- 문서: `README.md`, 이 보고서
