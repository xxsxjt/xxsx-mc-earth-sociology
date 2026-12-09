# Changelog

## [0.5.0] - 2026-12-09
### Visual & 3D Model Overhaul
- Replaced all flat `cube_all` blocks with sculpted multi-part 3D JSON models (`town_charter_board` + gilded Tier 3-4 Metropolis crest variant, `guild_counter` with emerald velvet banner/scales/lectern, `market_stall` with sloped striped awning) with `HORIZONTAL_FACING`, `noOcclusion()`, and custom `VoxelShape`s.
- Hand-redrew all 4 item sprites (`charter_seal`, `civic_ledger`, `diplomatic_token`, `guild_contract`) in Vanilla+ JAPPA 16x16 pixel art.
### Gameplay Depth
- Living `town_charter_board` Tier 1-4 Civic Decree Auras grant Haste, Speed, Regeneration, Hero of the Village, and Militia Watch defense against nearby hostiles, with celebratory bell resonance on tier upgrade.
- `diplomatic_token` enacts a Trade Envoy Decree (Hero of the Village + villager heal) and Truce Shockwave weakening nearby hostiles.


All notable changes to `xxsx-mc-earth-sociology` are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

### Added
- Standardized bilingual documentation (`README.md` + `README.zh-CN.md`) and repository governance files (`NOTICE.md`, `CONTRIBUTING.md`, `SECURITY.md`, `CHANGELOG.md`).
- Baseline summary: Earth: Sociology (地球：社会学) — NeoForge 26.1.2 Settlement Charters, Civic Guilds & Decrees Mod.
