# NeroCreatures

> Part of the Neroland sci-fi Minecraft mod ecosystem, built on **Neroland Core**.

NeroCreatures is the creature layer: hostile fauna for the planets other mods build, neutral
resource creatures, humanoid raiders, tameable companions and planet bosses. Its drops are raw
materials the rest of the ecosystem spends.

**Status:** feature-complete for 0.1.0 — version `0.0.1-alpha.1` until the release bump.

- **Twelve creatures.** Four hostile fauna (Void Crawler, Lunar Stalker, Asteroid Worm, Plasma
  Slime), a neutral Crystal Golem, a Space Pirate with equipment-driven kits, two Rogue Androids,
  two tameable alien pets, the deployable Terraforming Drone, and the first planet boss — the
  **Cinder Tyrant**.
- **Entity framework and AI goal library** — tier-driven attributes, config scaling, population-cap
  accounting, and eleven reusable goals with documented cost profiles.
- **Spawn engine** — a code-declared spawn table against Core's `neroland:space/*` biome tags,
  placed by a vanilla-shaped server-tick sweep with per-chunk and per-dimension caps.
- **Boss framework** — a multi-phase controller with boss bar, arena leash and config scaling; two
  entry modes (natural and summoned) that pay differently; contribution-split rewards; and the
  `nerocreatures:boss_pressure` threshold channel for other mods.
- **Ownership, erasure and retention** — two player-keyed stores, both wired into Core's shared
  data-erasure hook, both exportable, neither holding names or coordinates.
- **Companion-app link module** — `bestiary`, `pets` and `bosses` snapshot sections, a `pet_recall`
  action, three live events and two alerts, all scoped to the asking player.
- **`/nerocreatures` command tree** — `list`, `caps`, `summon-boss`, `export`, `telemetry-test`.
- **`InvasionBudget`** — the public seam a future NeroEvents raid uses to place a wave inside the
  population caps and clean it up again afterwards.
- **PII-free crash reporting, on by default and opt-out** — this mod's own crashes only; set
  `telemetryEnabled=false` in `config/nerocreatures.properties` to switch it off.

Use NeoForge 20.3.8-beta for Minecraft 1.20.3 and NeoForge 20.5.21-beta for Minecraft 1.20.5.

## Requirements

- **Neroland Core 1.30.0 or newer** (below 2.0).
- **NeroQuests** is optional. NeroCreatures ships a quest chapter, `nerocreatures:bestiary` "Bestiary",
  inside its own jar; it appears in the quest book when NeroQuests is installed and is inert data
  otherwise. There is no dependency in either direction.
- Every other Nero mod is optional. With no planet mod installed, Core's `neroland:space/*` biome
  tags are empty, so NeroCreatures spawns nothing at all and vanilla Earth is left alone by design.

## Build targets

- **Minecraft:** 1.21.1, 1.21.3, 1.21.4, 1.21.5, 1.21.8 (also runs on 1.21.7), 1.21.10 (also runs on 1.21.9),
  1.21.11, 26.1, 26.1.1, 26.1.2, 26.2, 26.3 and 26.4 (26.4 on NeoForge and Fabric only: Forge has not released 26.4 yet)
- Minecraft 1.20 through 1.20.6 on Fabric, 1.20 through 1.20.4 and 1.20.6 on Forge, and 1.20.2 through 1.20.6 on NeoForge. The Forge 1.20.1 jar also supports legacy NeoForge 1.20.1.
- **Java:** 17 through 1.20.4, 21 for 1.20.5 through 1.21.x, and 25 for 26.x.
- Mod id: `nerocreatures` · package `za.co.neroland.nerocreatures`

## Layout

The build is the repo root, with a flattened cross-loader structure driven by Stonecutter:

- `common/` — shared, loader-agnostic source spliced into every loader node
- `fabric/` — Fabric Loom
- `forge/` — ForgeGradle
- `neoforge/` — ModDevGradle
- `stonecutter.gradle.kts` — the real root build script (Kotlin DSL, like every Gradle script here); the root `build.gradle.kts` is a comment-only file kept for Dependabot

## Building

```sh
./gradlew :fabric:26.2:build          # one cell
./gradlew :neoforge:26.1.2:build :neoforge:26.2:build :neoforge:26.3:build \
          :forge:26.1.2:build :forge:26.2:build :forge:26.3:build \
          :fabric:26.1.2:build :fabric:26.2:build :fabric:26.3:build   # all nine
```

## Privacy

NeroCreatures stores no personal data beyond world-save gameplay state (pet ownership, boss
contribution), all erasable through Neroland Core's shared erasure hook. Anonymous,
NeroCreatures-only crash reporting via Sentry (EU servers) is **on by default** and **opt-out**:
set `telemetryEnabled=false` in `config/nerocreatures.properties` to switch it off. Full
disclosure: [`PRIVACY.md`](PRIVACY.md).

## Documentation

- [`wiki/`](wiki/Home.md) — player- and contributor-facing docs, including the
  [Drop Map](wiki/Drop-Map.md) (the cross-mod contract for creature drops),
  [Spawning](wiki/Spawning.md) (the weight table, caps and the `InvasionBudget` seam),
  [Pets & Drones](wiki/Pets-and-Drones.md) (taming, ownership caps, stored data and erasure),
  [Commands](wiki/Commands.md), [Link module](wiki/Link-Module.md),
  [Data storage](wiki/Data-Storage.md) and [Telemetry](wiki/Telemetry.md)
- [`CHANGELOG.md`](CHANGELOG.md) — release notes
- [`PRIVACY.md`](PRIVACY.md) — what is stored, erasure, retention, telemetry
- [`AGENTS.md`](AGENTS.md) / [`CLAUDE.md`](CLAUDE.md) — agent and contributor context
