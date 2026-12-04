# Quests

## Why
New players should learn the content that makes the server comfortable (job, shop, bag, catalog, enchant, stock, wild)
by doing it once. After that, light daily chores in the wild keep them coming back.

## What
- **Starter quests (9, fixed):** every player has them until done, in any order. Daily quests stay locked until all 9 are done.
  1 첫 인사 (talk to an NPC) · 2 직업 선택 · 3 첫 판매 (role shop) · 4 내 가방 (/가방) · 5 첫 기록 (catalog)
  · 6 기를 깃들이다 (first enhance) · 7 주식 투자자 (buy a stock) · 8 설원으로 (join WILD) · 9 한기에 대적 (eat sunflower bread)
- **Daily quests (3 a day):** drawn at random per player from a large pool (≈40 kinds: break, harvest, kill, fish, craft,
  smelt, eat, breed, shear, place, enchant, walk). Each kind has a goal range and step; the goal is rolled when drawn,
  so the same kind differs day to day. New set at 00:00 KST. Counted on every game server.
- **Progress** is shown in item lore in `/퀘스트` (chest GUI, Bedrock works too).
- **Reward on completion:** a little money, an item that fits the quest, and common exp (`ExpManager.addExp`, not job exp).
  Daily rewards scale with the rolled goal.

## How (my calls)
- Progress lives in `User` as `QuestData` (JSON, so it follows the player across servers through the Redis user cache),
  saved to a new `quests TEXT` column and the emergency dump.
- Starter quests listen to `Advancements.grant` (already called by NPC, shop, catalog, enchant, stock, sunflower bread)
  through a new listener hook that works even where the advancement tab is off; role choice, bag and wild join call the
  quest manager directly.
- Daily quests use vanilla events at MONITOR, ignoring cancelled ones. Blocks a player placed on this server are not
  counted when broken (bounded in-memory set), so place-and-break farming does not work.
- Rewards are in code (enum), not config.

## Not doing
Quest chains, NPC quest givers, weekly quests, admin editing of quests in game.
