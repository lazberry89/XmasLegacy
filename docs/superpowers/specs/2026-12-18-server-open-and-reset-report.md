# 서버 오픈 · 서버 초기화 보고서 (2026-12-18)

## 1. 한 줄 요약

- **오픈 전**: main과 wild는 화이트리스트를 켜 두고, 프록시는 OP·화이트리스트가 아닌 유저를 main/wild에 보내지 않고 로비 대기열에 세웁니다. ajQueue의 main 대기열은 멈춰 있습니다.
- **오픈**: main이 5초마다 웹(`ServerApiManager.isServerOpened()`, 주소 공개 여부)을 확인하다가 열리면 Redis에 오픈 시각을 기록하고 모든 서버에 알립니다. main·wild는 화이트리스트를 풀고, 프록시는 ajQueue 대기열을 풀어 로비에서 기다리던 유저를 순서대로 main에 보냅니다.
- **초기화**: `/서버초기화` → `/서버초기화 확인 코드`. 모두 내보내고 main·wild를 끈 뒤, **다시 켜질 때 플러그인이 아무 데이터도 읽기 전에** 지웁니다. 지운 것은 전부 `~/XmasLegacy/backups/server-reset-시각/`에 남습니다.
- **야생 땅만 초기화** (2026-12-22): `/서버초기화 야생` → `/서버초기화 확인 코드`. wild만 꺼지고, 다시 켜질 때 땅·구역·시체상자·짓던 건축물만 백업으로 옮긴 뒤 같은 시드로 새로 만듭니다. 유저 정보와 상점 월드는 그대로입니다.

## 2. 왜 이렇게 만들었나

| 결정 | 이유 |
|---|---|
| 오픈 상태를 Redis `network:open` 하나로 공유 | main·wild·프록시가 같은 상태를 봐야 하고, 이미 모든 서버가 Redis를 씀. 값은 오픈 시각(ms) |
| 한번 열리면 관리자가 닫기 전까지 열린 상태 유지 | 웹 요청이 한 번 실패했다고 서버가 다시 닫히면 안 됨 |
| 프록시가 "누가 들어갈 수 있나"를 서버에서 받아 씀 (`network:access:main/wild`) | 프록시엔 OP 개념이 없음. 각 서버가 30초마다 OP ∪ 화이트리스트 UUID를 올림. 바닐라 화이트리스트가 OP를 통과시키는 것과 같은 기준이라 CBT 테스터도 그대로 들어감 |
| 오픈 전 유저는 끊지 않고 로비 대기열로 | "접속 시도도 안 되게"를 main 기준으로 해석. 로비에서 대기열에 미리 서 있다가 오픈 순간 순서대로 들어가는 게 오픈 러시에 가장 자연스러움 |
| 오픈 후 10분간은 모든 신규 접속을 대기열로 | 오픈 순간 수십 명이 main에 한 번에 꽂히는 것 방지. 10분 뒤엔 main이 꽉 찼을 때만 대기열 |
| 초기화는 "끄고 → 켜질 때 지움" | 각 매니저(구역·데스박스·가방·도감·주식 등)가 꺼질 때 메모리 내용을 저장함. 켜진 채로 지우면 꺼질 때 옛 데이터가 되살아남 |
| 지우기 전에 전부 백업 | 되돌릴 수 없는 작업이라 실수 대비. 파일은 삭제가 아니라 이동, DB 행은 JSON 줄로, Redis 키는 값까지 텍스트로 |

## 3. 흐름

### 3.1 오픈 전 (지금 상태)
1. main·wild가 켜지면 `network:open`이 없으므로 화이트리스트를 켭니다.
2. 프록시는 켜지고 5초 뒤 `ajqueue pause main on`.
3. 유저 접속 → `InitialServerRouter`가 원래 보낼 서버(마지막 서버 또는 main)를 고르고 `ServerGate.mayEnterDirectly`로 묻습니다.
   - OP·화이트리스트면 그대로 입장
   - 아니면 로비로 보내고, 로비 도착 1초 뒤 `ajqueue send 닉 main` → "서버 오픈 전입니다. 대기열에 등록되었고…" 안내
4. `/server main` 같은 직접 이동도 `ServerPreConnectEvent`에서 막힙니다.

### 3.2 오픈 순간
1. main의 `ServerStateManager`가 5초마다 웹 확인 → `addressRevealed: true`
2. `SET network:open <시각> NX` (여러 번 와도 한 번만) → `xmas:server-state` 채널에 `OPEN`
3. main·wild: 화이트리스트 끔 + "서버가 오픈되었습니다!" 방송
4. 프록시: `ajqueue pause main off` → ajQueue가 1초 간격(`wait-time: 1.0`)으로 대기 순서대로 main에 보냄
5. 이후 10분: 신규 접속자도 로비 → 대기열. 10분 후: main이 가득 찼을 때만 대기열

### 3.3 관리자 명령 (main, OP 또는 콘솔)
- `/서버오픈 상태` — 열림/닫힘, 열린 시각, 화이트리스트, 초기화 대기 서버 수, 웹 주소 공개 여부
- `/서버오픈 열기` — 웹과 무관하게 즉시 오픈
- `/서버오픈 닫기` — 다시 닫힘(화이트리스트 켬, 대기열 멈춤), main이 웹 확인을 재개
  - 주의: 웹이 이미 공개 상태면 5초 안에 다시 열립니다.

### 3.4 서버 초기화
1. `/서버초기화` → 지울 것/남길 것 목록과 4자리 코드. 1분 안에 `/서버초기화 확인 코드`
2. main·wild 데이터 폴더에 `server_reset.pending` 표시 파일 생성
3. Redis: `network:reset:pending = {main, wild}`, `network:open` 삭제, `RESET` 방송
4. main·wild: 전원 강퇴 → 5초 뒤 서버 종료 (강퇴로 각자 퇴장 저장이 끝난 뒤)
5. 프록시: 전원 끊고 대기열 멈춤. `network:reset:pending`이 빌 때까지 **모든 접속 거부** ("서버 초기화가 진행 중입니다")
6. 서버가 다시 켜질 때 `XmasLegacy.onEnable` 맨 앞(`ServerResetter.runIfPending`)에서 지움 → 표시 파일을 `.done`으로 바꾸고 `network:reset:pending`에서 자기를 뺌
7. 실패하면 표시 파일이 남아 다음 시작 때 다시 시도하고, 그동안 접속은 계속 막힘

## 4. 초기화가 지우는 것 / 남기는 것

### 지움
| 구분 | 대상 | 범위 |
|---|---|---|
| DB `xmas_legacy` | users, bags, bag_mailbox, user_catalog, unique_prefix(칭호), Advancements, Players, Teams, Unredeemed(도전과제), alias_requests(별명 신청), inquiry_logs(문의), vote | main이 지움 |
| DB `HuskSync` | husksync_user_data, husksync_users, husksync_map_data, husksync_map_ids, COSMETICDATABASE(코스튬 착용) | main |
| Redis | `user:*`, `uuid:*`(플레이타임·문의), `user_catalog:*`, `bag:owner:*`, `husksync:*`, `rank:*`(랭킹), `party:*`, `tpa:request:*`, `transfer:location:*`, `inquiry:*`, `id:*-inquiry` | main |
| 월드 파일 | 모든 월드의 playerdata, stats, advancements | main·wild 각자, lobby는 main이 대신 |
| 플러그인 파일 | SCore/player_settings, WorldEdit/sessions, AdvancedPortals/playerData, UltraCosmetics/data, SimpleVoice-Geyser/accounts.json(음성채팅 계정), DiscordSRV/accounts.aof(디스코드 연동) — 다른 플러그인이 읽기 전인 onLoad에서 옮김 | main·wild·lobby |
| XmasLegacy 파일 | regions.yml(유저 구역), death_box.yml(데스박스), build_task.yml(짓던 건축물), bags.yml(옛 가방) | main·wild |
| 야생 땅 (2026-12-21 추가) | `wild` 월드의 지형·엔티티·data. level.dat(시드·게임룰·스폰), uid.dat, 월드 경계는 남겨서 같은 시드로 다시 만들어짐. Multiverse가 월드를 열기 전인 onLoad에서 옮기고, 월드리퍼 신호기는 켜질 때 제자리에 다시 놓음 | wild |
| 야생 네더·엔드 (2026-12-24 추가) | `world_nether`는 땅과 같은 방식, `world_the_end`는 폴더째 옮김(level.dat에 드래곤 처치 기록이 있어서). `/서버초기화 야생`에서도 같이 됨 | wild |
| PDC | 플레이어 파일(playerdata)에 들어 있으므로 위 월드 파일 이동으로 함께 사라짐 (가방 PDC·공지 본 기록·약관 등) | |
| 권한 | OP 전원, 화이트리스트 전원, LuckPerms **유저** 권한 노드(보유 치장품 `hmccosmetics.cosmetic.*` 포함) | main·wild 각자 |

### 남김
- `products`, `product_orders`, `donate` — 실제 결제 기록이라 남김
- `catalog_sample`(도감 틀), `vote_reward`(추천 보상), `notices`(공지)
- LuckPerms **그룹**과 그룹 권한, 모든 설정 yml
- Redis `network:*` — 차단 목록(`network:bans`), 오픈/초기화 상태, 접속자 수
- lobby·velocity의 OP와 LuckPerms (lobby는 일부러 옛 jar로 돌리고, 둘 다 게임 데이터가 없음)

## 5. 바뀐 파일

| 파일 | 내용 |
|---|---|
| `common/.../open/ServerState.java` | Redis 키·채널·메시지 이름 |
| `common/.../JedisService.java` | `setIfAbsent`, `scard`, `replaceSet` 추가 |
| `paper/.../open/ServerStateManager.java` | 화이트리스트 토글, 5초 웹 확인, 접근 명단 게시, OPEN/CLOSE/RESET 처리 (main·wild) |
| `paper/.../open/ServerOpenCommand.java` | `/서버오픈 상태·열기·닫기` (main) |
| `paper/.../open/ServerResetCommand.java` | `/서버초기화` 2단계 확인 (main) |
| `paper/.../open/ServerResetter.java` | 시작 직후 백업·삭제 |
| `paper/.../XmasLegacy.java` | `boot` 전에 `ServerResetter.runIfPending(this)` |
| `paper/src/main/resources/plugin.yml` | 두 명령어 등록 |
| `velocity/.../open/ServerGate.java` | 초기화 중 접속 거부, 오픈 전 main/wild 직접 이동 차단, 로비 대기열 등록, ajQueue 멈춤/풀기 |
| `velocity/.../join/InitialServerRouter.java` | 막힌 유저를 로비 대기열로 |

### 서버 설정 (홈서버에서 직접 수정, 백업 `backups/open-feature-20261218-0329/`)
- ajQueue `config.yml`: `wait-time 5.0 → 1.0`, 서버 별칭 `main:크리아`
- ajQueue `messages.yml`: 대기 상태·순번·입장 메시지 한국어화 (paused/whitelisted = "오픈 대기 중")
- wild `whitelist.json`: main과 같은 명단으로 맞춤 (wild도 오픈 전 화이트리스트를 켜므로)

## 6. 배포·확인한 것
- 빌드·테스트 통과. paper jar는 main·wild `plugins/update/`, velocity jar는 `velocity/plugins/`에 교체(옛 jar 백업)
- main을 잠깐 켜서 확인: 새 빈 전부 조립, "Whitelist on (closed)", `network:access:main`에 10명 게시, `notices` 테이블 생성, 공지방 생성 후 지역 파일에서 블록 353개 배치 확인 → 다시 끔
- velocity를 잠깐 켜서 확인: `ServerGate` 등록, 5초 뒤 "The queue for main is now paused" → 다시 끔
- **확인 못 한 것**: 실제 유저 접속 흐름(로비 대기열 → 오픈 → 입장), 웹이 `true`를 돌려줄 때의 자동 오픈, 초기화 실제 실행. 초기화는 되돌릴 수 없어 시험 실행하지 않았습니다.

## 7. 운영 절차

### 오픈 당일
1. 모든 서버가 켜져 있는지 확인 (지금은 4개 모두 꺼져 있음)
2. 오픈 전 테스트 인원은 main `whitelist add 닉` 또는 OP
3. 웹에서 주소가 공개되면 5초 안에 자동 오픈. 급하면 `/서버오픈 열기`
4. `/서버오픈 상태`로 확인

### 정식 오픈 전 초기화 (CBT 끝나고)
1. main 콘솔(MCSManager)에서 `서버초기화` → `서버초기화 확인 코드`
2. main은 MCSManager 자동 재시작이 켜져 있어 알아서 다시 켜지며 지워짐. **wild는 자동 재시작이 꺼져 있어 패널에서 직접 켜야 함** — 켜기 전까지 프록시가 모든 접속을 막음
3. 초기화가 OP를 지우므로 main 콘솔에서 `op Lazberry89` 등 다시 지정
4. 오픈 전 테스터가 필요하면 화이트리스트도 다시 추가

## 8. 주의할 점
1. **main `max-players=20`** — 오픈 후 21번째부터는 대기열에서 기다립니다. 정식 오픈 인원에 맞게 올려야 합니다.
2. **Lazberry89가 main OP가 아님** — 지금 main OP 목록에는 `all`, Bedrock 계정 등 이상한 항목이 있고 정작 Lazberry89는 없습니다. 초기화 후 다시 지정할 때 정리하세요.
3. 초기화는 main·wild의 LuckPerms 유저만 지웁니다. lobby·velocity의 LuckPerms(H2, 서버마다 따로)는 남습니다.
4. Redis를 못 읽으면 프록시 관문은 열어 둡니다(차단 확인과 같은 방식). Redis가 죽은 상태에서는 오픈 전 차단도 풀립니다 — 그 경우 main 화이트리스트가 마지막 방어선입니다.
5. 공지방과 서버 오픈은 독립적입니다. 오픈 후 처음 들어온 유저는 약관 → 리소스팩 → 공지방 순서로 진행합니다.
6. 코드는 아직 커밋하지 않았습니다.
