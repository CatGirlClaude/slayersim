# SlayerSim — Architecture & Implementation Plan

> **Goal**: A singleplayer, strictly server-side Fabric mod for **Minecraft 26.2** (Fabric Loader `0.20.1`, Java `25`, official Mojang mappings, **zero external dependencies beyond `fabric-api`**), serving as a **simulator / sandbox** of selected **Hypixel SkyBlock** mechanics with a focus on **Enderman Slayer (Voidgloom Seraph)** and **Blaze Slayer (Inferno Demonlord)**.

---

## Core Rules & Approved Design Decisions

- **1:1 Hypixel SkyBlock parity (strict default)**: Everything — mechanics, formulas, stats, items, tooltips/lore, GUIs, slot layouts, scoreboards, tab list, action bar, chat messages, nametags, and icons — must match **1:1 Hypixel SkyBlock** unless explicitly asked otherwise by the user. Do not invent or add non-SkyBlock elements unprompted.
- **Source verification (never work from memory)**: When adding or modifying items, GUIs, or mechanics, **do not work from memory**. Always double-check exact values, lore, formulas, models, and behavior against [`https://hypixelskyblock.minecraft.wiki/`](https://hypixelskyblock.minecraft.wiki/), [`NotEnoughUpdates-REPO`](./reference/neurepo), or other available sources. For GUIs, always refer to local untracked dumps in `reference/guis/` first (never commit `reference/` or copy personal player-specific values). If anything is not 100% clear or cannot be verified, **ask the user before implementing**.
- **Custom item models & icons**: When adding items, use the custom models provided by the Hypixel SkyBlock resource pack (`DataComponents.ITEM_MODEL`, e.g., `hypixel_skyblock:...`, verified from `reference/guis/` or resource pack sources, with appropriate vanilla base items / dyed leather / player heads as fallback). The Hypixel SkyBlock resource pack is used by the player themselves and must **not** be bundled with the mod. Keep all `Skyblock Font` PUA glyphs (`U+E000`–`U+E087` + Unicode symbols) centralized in `ui/SkyblockIcons.java`.
- **Game mode (1:1 SkyBlock + Centauri Sandbox & The Hex)**: Main SkyBlock gameplay and menus match live Hypixel SkyBlock 1:1 (full Slayer loop, Combat XP, minibosses, bosses, drops, RNG Meter, Accessory Bag, Pets, Skill/Slayer levels), while sandbox controls live in the dedicated **Centauri** NPC/GUI (modeled after Alpha SkyBlock) and item upgrading uses **The Hex** (`/hex`, with an optional free-upgrade command toggle).
- **Server-first architecture & zero external dependencies**: All core gameplay, combat, items, worlds, Slayers, and in-game UI remain strictly server-side using native MC `26.2` (`AbstractContainerMenu` / `ChestMenu`, virtual Scoreboard, 80-slot Tab List, Action Bar, `Display` entities) + `fabric-api` only (plus JUnit 5 for tests). The optional, non-vital `client/` layer handles launcher/UX polish (revamped title screen, `"Play SkyBlock"` persistent world entry) and must never act as a gameplay backbone.
- **Worlds**: 4 void dimensions — **Private Island** (`slayersim:private_island`), **Hub** (`slayersim:hub`), **The End** (`slayersim:the_end`), and **Crimson Isle** (`slayersim:crimson_isle`) — auto-imported read-only from Stillmap/Bobby `region/*.mca` files so vanilla terrain never generates outside imported chunks.

---

## 1. Architecture & Package Layout

Base package: `catgirlclaude.slayersim`

```text
catgirlclaude.slayersim/
├── Slayersim.java      # Mod entrypoint, registries, and event initialization
├── client/             # Optional, non-vital client UX layer (revamped title screen, Play SkyBlock)
├── combat/             # Single DamageEngine gate, DamageNumbers, MobHealthManager, CombatXp, DeathHandler
├── commands/           # Player & sandbox commands (/warp, /sb, /hex, /sbitem, /slayer, /mob, /help...)
├── data/               # Codec-backed profile persistence (SkyblockProfile, Pet/Accessory/Equipment/Loadout)
├── items/              # 1-file-per-item registry, ItemData (CUSTOM_DATA), ItemDef, ItemLoreBuilder, Reforge/Enchant/Upgrade
├── logging/            # Structured, configurable console logging with category prefixes
├── mixin/              # Minimal surgical mixins where Fabric API lacks hooks
├── mobs/               # Custom island mobs, SkyblockMob definitions, and MobSpawnerManager zones
├── npc/                # Lightweight server-side NPC entity/display and interaction framework
├── pets/               # (Planned) Pet types, rarities, leveling, held pet items, and floating visual pets
├── slayer/             # SlayerType, quest/RNG Meter loop, Voidgloom Seraph (T1–T4), Inferno Demonlord (T1–T4)
├── stats/              # Stat enum, StatBlock, StatPipeline, MagicalPower, PlayerVitals
├── ui/                 # SkyblockIcons, ServerGui, ScoreboardManager, TabListManager, ActionBarManager, menu/*
└── world/              # IslandRegistry (void dimensions & sub-areas), WorldImportManager, WarpManager
```

---

## 2. Implementation Plan (Phases / Milestones)

### Phase 0: Technical Foundations
- [x] Verify `./gradlew build` succeeds on `MC 26.1` (`Fabric Loader 0.20.1`, `Java 25`), configure JUnit 5 unit tests, set `fabric.mod.json` (`"environment": "*"`), and remove template `ExampleMixin`.
- [x] Build the zero-dependency `ServerGui` wrapper (`ChestMenu` / `SimpleContainer`) and `SkyblockIcons` (`Skyblock Font` PUA glyph mappings).

### Phase 1: Player Profile, Stats, and Combat Core
- [x] **Profile persistence (`data/`)**: Save and load `SkyblockProfile` per world using Codecs.
- [x] **Stats system (`stats/`)**: `Stat` enum, `StatBlock` + `StatPipeline` (flat base -> additive % -> multiplicative %), and `PlayerVitals` (HP/Vitality regen, Mana, Overflow Mana, Soulflow, Speed, vanilla heart display).
- [x] **Combat engine (`combat/`)**: Wiki-verified `DamageEngine` (Melee, Bow/Shortbow, Magic Ability, True Damage, Ferocity, Crit roll, Defense/True Defense) with 1.8-style attack feel and knockback, `MobHealthManager`, classic Armor Stand-style `DamageNumbers`, `CombatXpManager`, and `PlayerDeathHandler`.
- [x] **Unit tests**: Verify damage formulas, Defense/Vitality scaling, and `StatPipeline` aggregation.

### Phase 2: Item System, Enchantments, Reforges, and Upgrades
- [x] **Item framework (`items/`)**: `SkyblockItem` + capability interfaces (`AbilityItem`, `WeaponItem`, `BowItem`, `WearableItem`, `AttunableItem`, `DeployableItem`), `ItemData` (`DataComponents.CUSTOM_DATA`), `ItemDef`, `ItemLoreBuilder`, and ability dispatcher.
- [x] **Modifiers & command**: Combat/utility Reforges, Enchantments & Ultimate Enchants, Upgrades (HPB/FPB, Recombobulator 3000, Art of War, Gemstones), and `/sbitem` testing command.

### Phase 3: Worlds, Sub-Areas, Mob Spawners, and Warps
- [x] **4-island void dimensions (`world/`)**: **Private Island**, **Hub**, **The End**, and **Crimson Isle** with read-only Stillmap/Bobby `region/*.mca` auto-import via `WorldImportManager` and world protection rules.
- [x] **Warps & spawners (`WarpManager`, `mobs/`)**: Calibrated island/sub-area bounds, authentic Hub spawn (in front of Community Center facing Private Island portal), `/warp` + prefixless aliases (`/is`, `/hub`, `/end`, `/sepulture`, `/drag`, `/crimson`, `/smoldering`, etc.), and calibrated `MobSpawnerManager` zones.

### Phase 4: Server-Side UI, NPCs, Client Polish, and Documentation
- [x] **HUD & lists (`ui/`)**: `ActionBarManager`, per-player virtual `ScoreboardManager`, and 80-slot (4×20) `TabListManager`.
- [x] **1:1 Menus & in-place updates (`ui/menu/`)**: Locked 9th-slot `SkyblockMenuGui` matching the 6×9 layout, in-place `ServerGui` slot updates, and submenus (Profile/Stats, Skills, Maddox, Fast Travel, Settings, Bags, etc.).
- [x] **The Hex & Centauri**: `/hex` upgrading interface (with optional free-upgrade toggle) and **Centauri** Alpha-style sandbox NPC/GUI keeping main SkyBlock menus 1:1.
- [x] **NPCs, UX, logging & docs**: Lightweight server-side `npc/` framework, `/help`, structured console `logging/`, static HTML/CSS/JS wiki, and optional `client/` revamped title screen + `"Play SkyBlock"` persistent world entry (Private Island on first join, last island spawn on subsequent joins).

### Phase 5: Magical Power, Pets, Equipment, and Featured Gear
- [x] **Magical Power & Thaumaturgy**: Accessory Bag MP math (`3/5/8/12/16/22` by rarity + deduplication), `PowerStone` selection + scaling formula, and `StatsTuningGui`.
- [x] **Equipment, 18-Slot Wardrobe & Loadouts**: Persistent 4-slot `EquipmentGui` wired into `StatPipeline`, 2-page 18-slot `WardrobeGui` (`/wardrobe` / `/wd`), and `LoadoutGui` (`/loadout`) snapshots.
- [ ] **Pet System (`pets/`)**: *(held per user request)* Core Voidgloom and Blaze pets (**Enderman**, **Ender Dragon**, **Golden Dragon**, **Blaze**, **Wisp**, **Black Cat**), levels 1–100 (1–200 for Golden Dragon), Combat XP leveling, Held Pet Items, and floating visual pet.
- [ ] **Combat Gear & Utility Sets**: *(held per user request; every item verified against wiki / NEU / `reference/guis/` and configured with Hypixel SkyBlock resource pack custom models via `DataComponents.ITEM_MODEL`)*
  - *Voidgloom*: Final Destination Armor, Voidedge / Vorpal / Atomsplit Katana, Summoning Ring / Reaper Scythe, Terminator / Juju Shortbow.
  - *Blaze*: Crimson Armor, Warden Helmet, Firedust / Kindlebane / Pyrochaos & Twilight / Mawdredge / Deathripper Daggers, SOS / Alert Flare, Wisp's Ice-Flavored Water / Gabagool/Chili buffs.
  - *Shared / Utility*: Hyperion, Aspect of the End / Void, Wand of Atonement, Florid Zombie Sword, Mana Flux / Overflux / Plasmaflux Power Orb, Ragnarock Axe, Gyrokinetic Wand, Ice Spray Wand, Wither Cloak Sword, Maddox Batphone, Equipment (Molten, Implosion Belt, Rift Necklace, Vanquished Ghast Cloak, David's Cloak / Glowstone Gauntlet).

### Phase 6: Balance, Integration, End-to-End Testing, and Polish
- [ ] Verify full singleplayer gameplay across all islands (tick performance, effect smoothness, world save/load, warps, Slayers, UI, no memory/entity leaks on dimension switches).
- [x] Diagnostic & debug tooling (`/dev printstats [stat]`, `/dev printvitals`, `/dev printeffects`, `/dev printstash`, `/dev printregion`) and Stats Breakdown GUI wired to `StatPipeline.computeDetailed(...)` (`Flat`, `Additive`, `Multiplicative`).
- [ ] **TODO (`EquipmentGui#openStatsBreakdown`)**: Implement the per-stat source breakdown sub-GUI once a `reference/guis/` capture for clicking individual stat cards is provided.

---

## 3. Recently Added Core Systems & Mechanics (Reference for Agents)
- **Stash (`data/StashStorage`, `data/StashManager`, `ui/menu/StashGui`, `/pickupstash`, `/viewstash`, `/clearstash`)**: Auto-Pickup overflow (when inventory is full) and GUI/Hex extraction overflow (`StashManager#giveOrStash`) route plain stackable materials to `materialStash` and customized/unstackable stacks to `itemStash` instead of dropping items on the ground. Supports chat reminders, sack transfers, and `/dev printstash`.
- **Integer Mana**: Intelligence and multiplier math runs in `double`/`float`, while `PlayerVitals#computeMaxMana`, `computeNaturalManaRegen`, stored `currentMana`/`overflowMana`, and ability `Mana Cost` are always floored to `int`.
- **Breakable Blocks & Mining (`world/BreakableBlockManager`)**: Hub Coal Mine replenish delay is `200` ticks (10 seconds); completing a non-terminal stone->cobblestone stage seeds a 5-tick `OPTIMISTIC_MINING` continuation window so holding the Destroy key mines the regenerated cobblestone seamlessly.
- **Environmental True Damage, Hurts & Fall Damage (`combat/DamageEngine`)**: Environmental sources (fire, lava, wither/wither rose, drowning, suffocation, cactus, freezing, etc.) bypass armor/vanilla damage and apply SkyBlock True Damage + 10-tick damage i-frames + `ServerLevel#broadcastDamageEvent` (`ClientboundDamageEventPacket` so client `invulnerableTime` mirrors hurt ticks cleanly). Fall damage uses `MaxHealth * 0.05 * excessBlocks * (1 - 0.05 * featherFallingLevel)` where Feather Falling (max Lv 10) reduces effective fall distance by 1 block per level.
- **Sign Inputs (`ui/ServerSignInput`)**: Places virtual sign above the player and writes text via `ClientboundBlockEntityDataPacket` without mutating the server chunk.
- **Tab List Player Heads (`ui/TabListManager`)**: Uses `UPDATE_HAT` and `buildPlayerSlotProfile` on Column 0 player rows so live player heads render beside `[Level+Emblem] Name` entries.
- **God Potion & Parrot Pet (`GOD_POTION_2`, `PARROT`)**: Consumable God Potion (`ui/menu/MenuIcons`, `stats/PlayerBuffManager`, `SkyblockProfile#godPotionRemainingTicks`) grants full wiki combat/gathering/misc buffs, Fire Resistance, and ambient Night Vision / Water Breathing; duration scales with Alchemy level and highest Legendary `PARROT` (`Parrot Feather Infusion`, even from Pets storage). Parrot's Legendary `Bird Discourse` grants active Strength, and Kat upgrades `PARROT` Epic -> Legendary (`15M` coins, `10d`, `16x ENCHANTED_FEATHER`).
- **WorldGuard-Like Region Protection (`world/RegionFlag`, `ProtectionRegion`, `WorldGuardManager`)**: Priority-based island/box regions deny `BLOCK_PLACE`, `CONTAINER_ACCESS`, `INTERACT_BLOCK`, `INTERACT_ENTITY`, `ITEM_FRAME_INTERACT`, `ARMOR_STAND_INTERACT`, and `PVP` on public islands (`Hub`, `The End`, `Crimson Isle`), while explicitly exempting `BreakableBlockManager` zones, `NpcManager` interactions, and SkyBlock `AbilityItem` right-click abilities. Use `/dev printregion` to inspect active regions & evaluated flags.
