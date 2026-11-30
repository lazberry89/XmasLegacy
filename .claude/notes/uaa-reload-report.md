# 리포트: 플러그인 리로드 때 도전과제 고장 (2026-12-01)

대상: UltimateAdvancementAPI(UAA) 2.8.2, PlugManX 3.2.1, `paper/.../advancement/`
근거: UAA 2.8.2 공식 소스와 PlugManX 3.2.1 jar의 메서드 목록. **서버 로그와 게임 안에서는 확인하지 못했다**(조사할 때 서버 SSH 접속 불가).

## 증상

서버를 끄지 않고 XmasLegacy만 리로드하면(`/plugman reload XmasLegacy`) 도전과제가 정상 작동하지 않는다.

## 원인

### 1. 접속 중인 사람에게 탭을 다시 보여주지 않음 (주원인)

- 언로드: UAA는 `PluginDisableEvent`에서 그 플러그인의 탭을 지우고 플레이어 화면에서도 없앤다 (`AdvancementMain.unregisterAdvancementTabs`, `AdvancementTab.dispose`).
- 로드: `automaticallyShowToPlayers()`와 `automaticallyGrantRootAdvancement()`는 `PlayerLoadingCompletedEvent`에만 반응한다. 이 이벤트는 **접속할 때 한 번**만 나온다.
- 그래서 리로드 뒤 온라인 플레이어에게는 탭이 없고, 다시 접속해야 생긴다. 서버 재시작 때는 모두 다시 접속하므로 문제가 안 보였다.

### 2. 이미 폐기된 탭을 사용

- UAA는 우리 `onDisable`보다 **먼저** 탭을 폐기한다. 그 사이에 `Advancements.grant`가 불리면 `globalTab.getAdvancement`가 `DisposedException`을 던진다.
- 이 호출은 `try` 밖에 있어서, 도전과제를 주던 기능(카지노, 상점, 강화 등)의 나머지 코드까지 중단됐다.

### 3. UAA 준비 실패가 다른 기능까지 무너뜨림

- `UltimateAdvancementAPI.getInstance`를 **생성자**에서 불렀다. UAA가 꺼져 있으면 예외가 나고, 이 빈을 주입받는 `AdvancementGrantListener`, `GrantCommand`까지 만들어지지 않았다.

### 4. 탭이 남아 있으면 다시 만들지 못함

- `createAdvancementTab`은 같은 이름이 있으면 `DuplicatedException`을 던진다. 이전 언로드가 중간에 실패해 탭이 남으면 리로드해도 복구되지 않는다.

### 5. UAA 자체를 리로드한 경우

- UAA를 리로드하면 새 클래스로더로 올라오지만, XmasLegacy는 **옛 UAA 클래스에 연결된 채**다. 이후 호출은 전부 "UltimateAdvancementAPI is not enabled" 예외가 된다. 자바 구조상 XmasLegacy를 다시 로드하지 않으면 새 클래스에 연결할 수 없다.

## 수정

| 원인 | 수정 (`XmasLegacyAdvancements`, `AdvancementGrantListener`) |
| --- | --- |
| 1 | 탭을 만든 뒤 데이터가 로드된 온라인 플레이어에게 `showTab`과 루트 지급을 직접 실행. 접속 중인 사람은 기존 이벤트가 처리 |
| 2 | 지급 전에 탭이 살아 있는지(`isActive`) 확인 |
| 3 | API를 `init()`에서 얻고, 실패하면 로그만 남기고 도전과제만 끔 |
| 4 | 만들기 전에 남은 탭을 제거, 종료할 때도 직접 제거 |
| 5 | UAA가 꺼지면 도전과제를 멈추고 "XmasLegacy도 리로드하라"는 경고를 남김 |

## 리로드 방법

- XmasLegacy만: `/plugman reload XmasLegacy`
- UAA를 리로드했다면: 이어서 XmasLegacy도 리로드. UAA는 NMS와 DB 연결을 다루므로 **UAA는 서버 재시작을 권장**한다.

## 확인할 것

1. 접속한 상태에서 `/plugman reload XmasLegacy` → L 키에 "얼어붙은 세계" 탭이 바로 보이는지
2. 이미 받은 도전과제가 그대로인지, `/grant <id>`가 되는지
3. 콘솔에 `Advancement tab is unavailable` 또는 `Failed to show the advancement tab`이 없는지
