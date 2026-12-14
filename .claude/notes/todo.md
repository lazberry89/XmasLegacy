# TODO

- [2026-12-13] 유의 `catalog/` — 도감 내용은 `CatalogDefaults.java`가 기본값(크리스마스는 내용 미정이라 비움, 서버에 `catalog_xmas` 글리프도 아직 없음). DB(`catalog_sample`)에 행이 있으면 그쪽이 우선하고, `/도감 샘플 <종류> 기본`으로 기본값을 덮어씀. 순서를 바꾸면 `design/catalog/catalog_art.py`의 `THEMES`도 맞춰 그림을 다시 뽑아야 함. 유저가 등록을 시작한 뒤에는 칸 순서를 바꾸면 안 됨. 완성 보상은 `CatalogManager.payRewards`.
- [2026-11-29] TODO 서버 설정 — wild의 UltimateAdvancementAPI가 SQLite(main은 MySQL `xmas_legacy`). 같은 MySQL로 맞춰야 도전과제가 서버 간 공유됨.
- [2026-11-29] TODO 전체 — 코드 점검에서 결정이 필요한 항목은 `audit-2026-11-29.md`의 "남겨둔 것". 주가 식은 수정됨.
