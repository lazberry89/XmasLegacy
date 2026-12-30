---
name: boss-making
description: Use when making a new boss or mob for XmasLegacy, or changing one - 보스 만들기, 몹 추가, 컨셉아트, 보스 모델, 애니메이션 다듬기, 사망 모션, 보스 전투 로직, 패턴 추가, BetterModel, bbmodel
---

# 보스 만들기

모델과 동작을 파이썬으로 만들고, 렌더링한 그림을 직접 보며 고친 뒤, 가짜 유저가 있는 임시 서버에서 싸움을 돌린다.
본보기는 서리 검객이다: `design/mobs/frost_swordsman/`, 코드 `paper/.../wild/frozen/Swordsman*.java`, 설계 `docs/superpowers/specs/2026-12-29-frost-swordsman-design.md`.

## 순서

사용자 확인을 받는 곳은 1, 2, 4번이다. 나머지는 이어서 한다.

1. **컨셉아트.** `design/mobs/bellkeeper/concept.py`의 `sheet`로 그림을 뽑고 핵심 규칙 하나, 공격 표, 이야기, 제작 부담을 함께 낸다. 이때부터 게임 모델과 같은 단위로 그리면 모양을 그대로 옮길 수 있다.
2. **모델과 동작.** `<보스>_model.py`(뼈대, 큐브, 재질)와 `<보스>_motion.py`(자세, 굽기, 장면)를 만든다. 서리 검객 것을 복사해서 시작한다.
3. **다듬기.** 아래 "보면서 고치기"를 더 고칠 것이 없을 때까지 반복한다.
4. **전투 설계 문서.** 사용자가 정한 규칙은 그대로 쓰고, 내가 정한 것은 `제안`으로 표시해 그것만 확인받는다. 피해는 강화 단계별 표로 보여 준다.
5. **전투 코드.** `SwordsmanFight`(진행), `SwordsmanListener`(피해, 죽음, 보상), `FrozenModel`(모델 재생)의 구조를 따른다. 모델이 없어도 오류 없이 돌아가야 한다.
6. **검사.** 아래 표를 전부 통과시킨다.
7. **보고.** `preview.mp4`를 보내고, 실제 마크 화면에서 본 것이 아님을 밝힌다. 커밋과 서버 배포는 시킬 때만 한다.

## 보면서 고치기

```bash
L=.claude/skills/boss-making/look.py; B=design/mobs/<보스>; OUT=<스크래치패드>
python $L $B -o $OUT bake:death death/-35=1.6-7.4-0.25          # 굽고 연속 장면
python $L $B -o $OUT still:-35,40,180:death@5.0:7:32            # 한 순간을 세 방향에서 크게
python $L $B reel:death                                         # gif 하나, 이름을 빼면 전부와 preview.mp4
```

- 한 동작을 고칠 때마다 그 동작만 굽고 `strip`과 `still`을 **둘 다** 본다. 연속 장면에서는 흐름이, 큰 그림에서는 뭉친 모양과 어긋난 손이 보인다.
- 반드시 두 방향 이상에서 본다. 앞에서 멀쩡한 자세가 옆에서는 검이나 몸에 가려 안 읽힌다.
- 화면을 볼 때 묻는 것: 실루엣만으로 무슨 동작인지 아는가? 가장 중요한 부분이 가려지지 않는가? 천이 뿔처럼 서거나 몸을 뚫지 않는가? 무기가 지나간 자리와 잔상이 맞는가? 유저 눈높이(가슴 약 1.4블록)에 닿는가?
- 큰 동작은 예비 동작, 빠른 타격, 지나침, 되돌아옴 순서로 만든다. 여러 개가 움직이면 시작 시각을 서로 어긋나게 한다.

## 이미 있는 것 (새로 만들지 않는다)

| 필요한 것 | 어디에 |
|---|---|
| 재질: 뼈, 얼음, 강철, 천, 모피, 나무 | `frozen/build.py`, `frozen/boss.py`, `bellkeeper/concept.py`의 `paint` |
| 마법진 무늬 `sigil:<rim/runes/star>:y`, 바닥 구멍 `abyss` | `boss.py`의 `glyph`, `swordsman_model.py` |
| 검기, 잔상, 불꽃, 모이는 빛 | `swordsman_model.py`의 `light`, 동작의 `lights` |
| 두 뼈 팔다리를 목표 지점에 맞추기 | `swordsman_motion.py`의 `reach`, `dig` |
| 천과 머리카락 흔들림 | `swordsman_motion.py`의 `cloth` |
| 다른 모델이 보스의 몸을 붙잡고 따라가기 | `swordsman_motion.py`의 `dig` (구운 프레임을 읽어 좌표를 얻는다) |
| 봉인, 파티 4인, 한기, 출혈 | `FrozenSeal`, `FrozenBoss`, `BleedingManager` |

## 놓치기 쉬운 것

- **한 장면에만 쓰는 것은 별도 모델로 만든다** (`swordsman_grave`). 본체에 넣으면 싸우는 내내 부품 수가 늘어 끊긴다. 두 모델은 같은 위치에서 같은 틱에 시작한다.
- **모델을 추가하면 네 곳을 함께 고친다:** `FrozenModel`의 이름, `XmasResourcePack/bedrock/mobs.py`의 `MODELS`(폴더 고르는 줄도 확인), 보스 시험(`SwordsmanTest`)의 길이 표, `check.py`. 모바일은 프록시의 Geyser 확장도 새로 빌드해야 보인다.
- **템포만 바꿀 때**는 자세를 다시 그리지 않는다. `swordsman_motion.py`의 `TEMPO`에 (그린 틱, 게임 틱)을 적고 다시 굽는다. 예고는 조금, 타격 뒤의 멈춤은 크게 줄인다.
- **길이를 바꾸면** 전투 코드의 틱 상수, 그 동작에 맞춘 소리와 입자 시각, 시험의 길이 표, 임시 서버 시험의 확인 시점을 함께 바꾼다. 20틱이 1초다.
- `build.py`는 이름이 `foot`으로 시작하는 큐브를 바닥에 맞춘다. 발이 없는 모델은 `foot_none` 큐브를 넣고 저장 뒤 `effects.strip`으로 뺀다.
- **부모 뼈의 크기는 자식에게 곱해진다** (BetterModel, 모바일 모두). 손부터 나타나게 하려면 부모를 0으로 두지 말고 아주 작게 하고 자식을 그만큼 키운다: `swordsman_motion.py`의 `emerge`.
- BetterModel은 틱이 아니라 실제 시간으로 재생한다. 임시 서버는 150배속이라, 뼈 위치를 재는 동안만 `setTickRate(20)`으로 돌린다. 뼈 위치는 `worldPosition()`이 아니라 시험의 `sent()`로 읽는다.
- 바닥에 까는 판은 높이를 조금씩 다르게 한다. 같은 높이면 깜빡인다.
- 죽은 몹은 곧 사라지므로 사망 동작은 `FrozenModel.once`로 몹 없는 모델이 재생한다. 끝나면 모델이 통째로 없어지니, 남길 물건은 동작 끝에 여유 시간을 둔다.
- `setCollidable(false)`는 화살과 삼지창도 통과시킨다.
- 돌진은 몸 중심이 아니라 앞면이 벽에 닿는지 본다.
- **큐브는 자기 중심으로 돌린다.** 먼 회전축으로 돌리면 `look.py`에서는 멀쩡하지만 마크가 그 모델을 통째로 못 불러와 깨져 보인다(-16~32 제한). 날아가는 검기가 이렇게 깨졌다. `pack.py`로 확인한다.
- 모바일은 겹쳐 재생하는 아우라를 못 본다. 필요한 정보는 보스바에도 쓴다.
- 난이도를 설정이나 코드에 박지 않는다 (CLAUDE.md).

## 검사

서로 기다릴 필요가 없는 것은 동시에 돌린다. 임시 서버는 컴파일된 코드를 쓰므로 gradle 다음이다.

| 무엇 | 명령 | 통과 |
|---|---|---|
| 모델: 연결 자세, 길이, 붙잡은 손 | `python check.py` (보스 폴더에서) | 오류 없음 |
| 자동 시험 | `./gradlew --offline :paper:test` | 실패 0 |
| 모바일 변환 | `XmasResourcePack/bedrock`의 `mobs.mob(이름, put)` | 모델마다 파일 6개 |
| 싸움 | `bash .claude/skills/boss-making/serve.sh <작업 폴더> <Probe.java> design/mobs/<보스>` | `PROBE DONE fails 0`, 약 1분 |
| 마크가 불러올 수 있는 모델인지 | 임시 서버를 한 번 켠 뒤 `python .claude/skills/boss-making/pack.py <작업 폴더>/srv/plugins/BetterModel/build.zip` | `too far out: none` |
| 사람이 직접 싸워 보기 | `PLAY=1 bash .claude/skills/boss-making/serve.sh <작업 폴더> .claude/skills/boss-making/probe/SwordsmanPlay.java.txt design/mobs/<보스>` | `PLAY READY`, 127.0.0.1:25565 |

싸움 시험은 `probe/SwordsmanProbe.java.txt`를 복사해 새 보스에 맞춘다. 가짜 유저 셋이 봉인, 모든 공격, 벽, 2페이즈, 처치, 전멸을 차례로 겪는다.

작업 폴더에 `srv/`가 없으면 한 번 준비한다: 홈 서버 `~/XmasLegacy/main`에서 `server.jar`, `libraries`, `versions`, `cache`, `eula.txt`와 `plugins`의 BetterModel jar를 **읽기만** 해서 가져온다. 가져오기 전에 사용자에게 묻는다. 임시 서버는 127.0.0.1에서만 열린다.
