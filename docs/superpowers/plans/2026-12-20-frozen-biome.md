# 얼어붙은 안개 바이옴 + 한기 구현 계획

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 야생 땅에 `xmaslegacy:frozen_mist` 바이옴을 넓게 깔고, 한기가 그 안에서만 줄게 하며, 거기서는 낮밤 없이 프로즌만 소환되게 한다.

**Architecture:** 바이옴은 XmasEnchants jar 안의 데이터팩으로 등록한다. XmasLegacy의 `wild.frozen` 패키지(프로즌 몹이 이미 있음)가 배치(`BiomeProvider`)와 얼음(`BlockPopulator`)을 맡고, 기존 `icing` 패키지가 바이옴을 검사한다.

**Tech Stack:** Java 21, Paper API 1.21.11, JUnit 5 (본체는 BetterModel 때문에 Java 25 컴파일러로 Java 21용 빌드)

**Spec:** `docs/superpowers/specs/2026-12-20-frozen-biome-design.md`

## Global Constraints

- 데이터팩 형식 94.1. 안개·하늘·소리·입자는 `attributes`, 잔디·잎·물 색은 `effects`.
- 이 계획으로 새로 넣는 의존성 없음. `collectors`, `huntingZone`은 건드리지 않는다.
- 커밋 메시지는 영어 한 줄, Claude 관련 서명 줄은 넣지 않는다.
- 시작 전에 커밋되지 않은 프로즌 작업(`design/mobs/`, `wild/frozen/`, 빌드 설정)을 먼저 따로 커밋한다.
- 야생 서버는 상점 월드 `world`만 빼고 초기화해도 된다. **main과 lobby에는 사용자 확인 없이 배포하지 않는다.**
- 빌드는 `./gradlew build -x :velocity:jar` (`:velocity:jar`는 이 작업과 무관하게 실패 중).

## Review Focus

1. 서버 재시작 후 생성되는 청크: 처음과 같은 배치가 이어져야 한다 → Task 3
2. XmasEnchants가 빠진 채 시작: `wild`를 열지 않아야 한다 → Task 3
3. 새 땅에서 마법책으로 이동: 옛 땅의 좌표로 보내면 땅속에 끼거나 추락한다. 스폰으로 가야 한다 → Task 3
4. 청크 생성은 여러 스레드에서 동시에 돈다: 배치 계산에 바뀌는 상태가 없어야 한다 → Task 2
5. 한기가 깎인 채 바이옴을 나온 유저: 회복되고 100에서 보스바가 사라져야 한다 → Task 5
6. 프로즌이 벽 속, 시설 지붕, 물 위에 나오거나 유저 주변에 계속 쌓이면 안 된다 → Task 6

---

### Task 1: 바이옴 데이터팩

가장 불확실한 부분이라 먼저 한다.

**Files:**
- Create: `enchants/src/main/resources/frozen_mist_pack/pack.mcmeta`
- Create: `.../frozen_mist_pack/data/xmaslegacy/worldgen/biome/frozen_mist.json`
- Create: `.../frozen_mist_pack/data/xmaslegacy/worldgen/placed_feature/sparse_pale_oak.json`
- Create: `.../frozen_mist_pack/data/minecraft/tags/worldgen/biome/{is_overworld,has_structure/mineshaft}.json`
- Modify: `enchants/src/main/java/org/lazberry/xmasenchants/XmasEnchantsBootstrap.java`

**Interfaces:**
- Produces: 바이옴 키 `xmaslegacy:frozen_mist`

- [ ] **Step 1:** 1.21.11 클라이언트 jar의 `snowy_plains.json`을 바탕으로 `frozen_mist.json`을 쓴다. 광물 순서는 그대로 둔다(순서가 다르면 월드 생성이 실패한다). 바꾸는 값:
  - `visual/fog_color`, `visual/sky_color` = `#8E969A`; `visual/sky_light_factor` = 0.35; `gameplay/can_pillager_patrol_spawn` = false; `visual/fog_start_distance` = 0.0; `visual/fog_end_distance` = 56.0
  - `audio/ambient_sounds` = `soul_sand_valley.json`의 것을 그대로; `audio/background_music` = `{}`
  - `visual/ambient_particles` = `minecraft:white_ash`, probability 0.00625
  - `effects`: grass `#B4BABA`, foliage `#A9AFAE`, dry_foliage `#A9AFAE`, water `#8E9CA3`
  - 식생 단계 = `glow_lichen`, `xmaslegacy:sparse_pale_oak`만. `temperature` 0.0, `freeze_top_layer` 유지
  - `spawners`의 모든 분류를 빈 목록으로. `creature_spawn_probability`는 0.0
- [ ] **Step 2:** `sparse_pale_oak.json`: feature `minecraft:pale_oak`, 배치는 `rarity_filter` chance 12 → `count` uniform 1~2 → `in_square` → `surface_water_depth_filter` 0 → `heightmap` OCEAN_FLOOR → `biome` → `would_survive` pale_oak_sapling.
- [ ] **Step 3:** 두 태그 파일에 바이옴을 추가한다(`replace` 없이). 요새는 `is_overworld`를 따라온다.
- [ ] **Step 4:** `bootstrap()`에서 `LifecycleEvents.DATAPACK_DISCOVERY`에 `discoverPack(getClass().getResource("/frozen_mist_pack").toURI(), "frozen_mist")`를 등록한다. 실패하면 예외를 던지지 말고 에러 로그만 남긴다(인챈트까지 죽지 않게).
- [ ] **Step 5: 확인.** `./gradlew :enchants:build` 후 XmasEnchants만 넣은 빈 Paper 1.21.11을 로컬에서 켠다.
  - `datapack list enabled`에 `XmasEnchants/frozen_mist`가 보인다.
  - `fillbiome 0 0 0 4 4 4 xmaslegacy:frozen_mist`가 성공한다.
  - 로그에 registry 오류가 없다.
  - 등록이 안 되면 설계서의 대안(월드 폴더 `datapacks/`)으로 바꾸고 사용자에게 알린다.
- [ ] **Step 6:** 커밋 `Add frozen mist biome data pack`

### Task 2: 배치 규칙

**Files:**
- Create: `paper/src/main/java/org/lazberry/xmaslegacy/wild/frozen/FrozenMist.java`
- Create: `paper/src/main/java/org/lazberry/xmaslegacy/wild/frozen/FrozenMistBiomes.java`
- Test: `paper/src/test/java/org/lazberry/xmaslegacy/wild/frozen/FrozenMistTest.java`

**Interfaces:**
- Produces:
  - `FrozenMist.KEY: NamespacedKey` (`xmaslegacy:frozen_mist`)
  - `FrozenMist.biome(): @Nullable Biome` (레지스트리에 없으면 null)
  - `FrozenMist.isAt(Location): boolean`
  - `FrozenMist.covers(long seed, int x, int z): boolean`
  - `FrozenMist.replaceable(String vanillaKey): boolean`
  - `FrozenMistBiomes extends BiomeProvider`, 생성자 `(Biome mist)`

- [ ] **Step 1: 실패하는 테스트**
  - `nothingNearSpawn`: 시드 1~20, 원점 반경 1,000 안을 50블록 간격으로 검사해 `covers`가 모두 false
  - `coversAboutFortyPercent`: 시드 1~20, 3,000~60,000블록 구간을 500블록 간격으로 표본 조사해 전체 비율이 0.35~0.45
  - `sameSeedSameResult`: 같은 입력을 병렬 스트림으로 두 번 계산해 결과가 같다
  - `keepsWaterCavesAndMountains`: `ocean`, `deep_frozen_ocean`, `river`, `snowy_beach`, `stony_shore`, `mushroom_fields`, `lush_caves`, `dripstone_caves`, `deep_dark`, `jagged_peaks`, `frozen_peaks`, `stony_peaks`, `snowy_slopes`, `grove`, `windswept_hills`는 false. `plains`, `forest`, `desert`, `snowy_plains`, `taiga`는 true
- [ ] **Step 2:** `./gradlew :paper:test --tests '*FrozenMistTest'` → 컴파일 실패 확인
- [ ] **Step 3:** `covers` 구현. Paper API의 `SimplexOctaveGenerator`를 시드별로 만들어 재사용하고(`ConcurrentHashMap`), 한 덩어리가 1,500~3,000블록이 되게 주기를 잡는다. 문턱값은 40% 지점의 상수이고, 원점 거리 1,000에서 3,000까지 "절대 안 나옴"에서 그 상수로 직선으로 내려온다.
- [ ] **Step 4:** `FrozenMistBiomes.getBiome`: `covers`가 false면 바닐라 값, true면 바닐라 바이옴이 `replaceable`일 때만 `mist`. `getBiomes`는 바닐라 목록 + `mist`. `worldInfo.vanillaBiomeProvider()`는 한 번만 얻어 `volatile` 필드에 둔다.
- [ ] **Step 5:** 테스트 통과 확인, 커밋 `Add frozen mist placement rules`

### Task 3: 월드에 붙이기

**Files:**
- Modify: `paper/src/main/java/org/lazberry/xmaslegacy/wild/WildWorlds.java:48-50`
- Modify: `paper/src/main/java/org/lazberry/xmaslegacy/magic/BookListener.java` (`LAST_WILDERNESS`)

**Interfaces:**
- Consumes: Task 2의 `FrozenMist.biome()`, `FrozenMistBiomes`

- [ ] **Step 1:** `init()`에서 `FrozenMist.biome()`이 null이면 에러 로그를 남기고 `wild`를 만들지도 불러오지도 않는다. 나머지 초기화(상점 스폰)는 그대로 진행한다.
- [ ] **Step 2:** 아니면 `new WorldCreator(WILDERNESS).biomeProvider(new FrozenMistBiomes(mist)).createWorld()`. 이 줄은 매 시작마다 실행된다. 이미 다른 플러그인이 `wild`를 불러왔으면 에러 로그를 남긴다(배치 규칙이 빠진 상태이므로).
- [ ] **Step 3:** 마지막 위치의 PDC 키를 `last_wilderness_<월드 UUID>`로 바꿔, 새 땅에서는 기록이 없는 것으로 처리되어 스폰으로 가게 한다.
- [ ] **Step 4:** 전체 빌드 통과, 커밋 `Generate the wilderness with frozen mist`

### Task 4: 얼음

**Files:**
- Create: `paper/src/main/java/org/lazberry/xmaslegacy/wild/frozen/FrozenMistIce.java` (`extends BlockPopulator`)
- Modify: `WildWorlds.java` (월드 생성 직후 `world.getPopulators().add(...)`)
- Test: `paper/src/test/java/org/lazberry/xmaslegacy/wild/frozen/FrozenMistIceTest.java`

**Interfaces:**
- Produces: `static Set<BlockVector> chunkShape(Random random, int radius)` (중심 기준 상대 좌표)

- [ ] **Step 1: 실패하는 테스트** `shapeStaysInsideRadius`: 시드 1~200, 반지름 2~5에서 비어 있지 않고 모든 좌표의 절댓값이 반지름 이하
- [ ] **Step 2:** `chunkShape` 구현. 찌그러진 구에 표면을 무작위로 깎는다.
- [ ] **Step 3:** `populate(WorldInfo, Random, int, int, LimitedRegion)`:
  - 공중 덩어리: 1/5 확률, 중심은 지표면 12~30블록 위, 반지름 2~5. 꽁꽁 언 얼음에 푸른얼음을 약 20% 섞는다.
  - 바닥 파편: 0~3무더기. 높이 1~3의 꽁꽁 언 얼음 기둥과 주변의 하늘색 유리판. 바닥이 잔디·흙·돌·눈일 때만 놓는다(물, 잎, 원목 제외).
  - 놓을 자리마다 바이옴이 `frozen_mist`이고 `isInRegion`인지 확인한다.
- [ ] **Step 4:** 테스트와 빌드 통과, 커밋 `Add floating ice and ice shards to frozen mist`

### Task 5: 한기

**Files:**
- Modify: `paper/src/main/java/org/lazberry/xmaslegacy/icing/IcingSystem.java`, `IcingCommand.java`
- Modify: `paper/src/main/java/org/lazberry/xmaslegacy/scoreboard/UserScoreboard.java:86-91`
- Modify: `paper/src/main/java/org/lazberry/xmaslegacy/noticeroom/NoticeRoomManager.java:74-76`
- Test: `paper/src/test/java/org/lazberry/xmaslegacy/icing/IcingSystemTest.java`

**Interfaces:**
- Consumes: `FrozenMist.isAt(Location)`
- Produces: `static int nextState(int amount, boolean inMist)`

- [ ] **Step 1: 실패하는 테스트** `nextState(100,true)==99`, `(0,true)==0`, `(50,false)==55`, `(97,false)==100`, `(100,false)==100`
- [ ] **Step 2:** 두 클래스를 `@Components.Include(type = ServerType.WILD)`로 바꾼다.
- [ ] **Step 3:** 안이면 지금 흐름 그대로(이벤트, 경고, 피해). 밖이면 이벤트와 경고 없이 회복만 하고, 100이면 `bar.removeBar`, 아니면 `bar.updateBar`.
- [ ] **Step 4:** 점수판: 야생이 아니면 한기 줄을 빼고 죄 수치를 10번 줄로 올리며 11번 줄을 지운다.
- [ ] **Step 5:** 공지방의 한기 관련 세 문장을 다음 두 문장으로 바꾼다.
  - `야생에는 안개가 짙게 깔린 얼어붙은 땅이 있어요. 그 안에서는 한기 수치가 줄어들어요.`
  - `한기 수치가 0이 되면 얼어 죽을 수 있으니, 안개 밖으로 나오거나 태양초 빵을 드세요.`
- [ ] **Step 6:** 테스트와 빌드 통과, 커밋 `Drain the icing state only inside frozen mist`

### Task 6: 프로즌만 소환

**Files:**
- Create: `paper/src/main/java/org/lazberry/xmaslegacy/wild/frozen/FrozenSpawnTask.java` (`@Task`, `Tasks`, `ServerType.WILD`)
- Modify: `paper/src/main/java/org/lazberry/xmaslegacy/wild/frozen/FrozenListener.java`
- Test: `paper/src/test/java/org/lazberry/xmaslegacy/wild/frozen/FrozenSpawnTaskTest.java`

**Interfaces:**
- Consumes: `FrozenMist.isAt(Location)`, 기존 `FrozenMob.spawn(Location, boolean ice)`, `FrozenMob.isFrozen(Entity)`
- Produces: `static OptionalInt floor(IntPredicate ground, IntPredicate free, int y, int range)` (유저 높이에서 가까운 순서로 찾은, 바닥 위 첫 빈칸의 y)

- [ ] **Step 1: 실패하는 테스트** `floor`: 바로 아래가 바닥이면 그 위, 빈칸이 2칸뿐이면 건너뜀, 범위 12 안에 없으면 빈 값, 위아래에 다 있으면 가까운 쪽
- [ ] **Step 2:** 100틱마다 안개 안의 서바이벌·모험 유저를 돈다. 64블록 안에 프로즌이 3마리 이상이거나 평화로움이면 건너뛴다. 30~50블록 떨어진 임의 좌표를 하나 골라, 청크가 이미 로드됐고 안개 안이며 `floor`가 있고 블록 빛이 0이면 `spawn(위치, false)`. 빈칸은 공기와 얇은 눈만 인정한다.
- [ ] **Step 3:** `CreatureSpawnEvent`에서 종류가 `PHANTOM`이고 안개 안이면 취소한다.
- [ ] **Step 4:** 테스트와 빌드 통과, 커밋 `Spawn only Frozen in the frozen mist, day and night`

### Task 7: 야생 서버에서 테스트

- [ ] **Step 1:** 야생에 접속자가 없는지 확인하고 서버를 끈다. 다음을 `~/XmasLegacy/backups/frozen-mist-<날짜>/`로 옮긴다: `wild/wild`, 기존 두 jar, 옛 땅에 묶인 XmasLegacy 데이터(`regions.yml`, 온기구역 파일, 청사진 작업 기록). **`wild/world`는 건드리지 않는다.**
- [ ] **Step 2:** `XmasEnchants.jar`와 `XmasLegacy.jar`를 `wild/plugins`에 넣고 켠다. 야생은 자동 시작이 꺼져 있어 사용자가 MCSManager 패널에서 켜야 할 수 있다.
- [ ] **Step 3: 로그와 콘솔 확인:** `wild` 생성 성공, `/locate biome xmaslegacy:frozen_mist` 성공, 상점 월드 정상.
- [ ] **Step 4: 재시작 확인:** 껐다 켠 뒤 새 청크에도 바이옴과 얼음이 나온다. XmasEnchants를 잠시 빼면 `wild`가 열리지 않고 에러 로그가 남는다. 다시 넣는다.
- [ ] **Step 5: 사용자 확인:** 안개 거리, 색, 바람소리, 얼음 양, 나무 빈도, 바이옴 크기, 한기 감소와 회복, 낮과 밤의 어두운 정도, 프로즌이 나오는 빈도, 다른 몹이 안 나오는지, 베드락 화면. `/spark`로 새 땅을 날아다닐 때 틱 시간을 잰다.
- [ ] **Step 6:** 피드백대로 수치를 고치고 `wild`를 다시 만든다. 확정될 때까지 반복한다.

### Task 8: 메인 반영 (사용자 확인 후)

- [ ] **Step 1:** 메인에서 청사진이 로드되지 않는 문제(`BluePrintManager`가 야생 전용 `RegionManager`를 주입받음)를 먼저 해결한다. 방식은 사용자가 정한다.
- [ ] **Step 2:** 메인의 `notice_room.yml`은 저장된 문구를 쓰므로 `intro`의 한기 세 문장도 Task 5의 두 문장으로 바꾼다. 서버가 꺼진 동안 백업 후 수정한다.
- [ ] **Step 3:** 두 jar를 배포하고, 메인에서 한기가 줄지 않는지와 점수판을 확인한다.
