# SlayerSim — Agent Instructions

## 1. Project Goal
**SlayerSim** (`slayersim`) is a server-side Fabric mod for **Minecraft 26.2** acting as a singleplayer **simulator / sandbox** of selected **Hypixel SkyBlock** mechanics, focused on combat and Slayers:
- **Game mode: Sandbox** — instant access to an item catalog, equipment configuration (reforges, enchantments, upgrades, gemstones, kill counters), Magical Power / Power Stones / Tuning Points, Pets, Skill levels, and Slayer levels (inspired by `/m7loadout` from `strad-dev/m7`), while fully supporting the normal Slayer gameplay loop (quests, Combat XP, minibosses, bosses, drops, RNG Meter) as well as quick testing shortcuts.
- **Enderman Slayer (Voidgloom Seraph)** — Tiers I–IV,
- **Blaze Slayer (Inferno Demonlord)** — Tiers I–IV,
- full combat core (stats, damage formulas, Defense/True Defense, Health, Vitality, Mana, Soulflow, Ferocity, Combat XP, Magical Power, Pets, Equipment),
- selected items (armor, weapons, bows/shortbows, utility items, slayer drops, enchantments, reforges, upgrades),
- server-side UI (Scoreboard, Custom SkyBlock Menu, Custom 4×20 Tab List, Action Bar, Damage Numbers),
- multiple worlds/dimensions mimicking islands (initially **Hub**, **The End**, **Crimson Isle**, extracted from Bobby mod `.mca` files) and a warp system (`/warp <location>` + direct aliases such as `/end`, `/hub`, `/crimson`, `/sepulture`).

The full roadmap, phase breakdown, and module structure are in [`PLAN.md`](PLAN.md).

---

## 2. Technical Environment and Invariants (Minecraft 26.2 / Fabric)
Verified against the current project skeleton (`gradle.properties`, `build.gradle`, `fabric.mod.json`):

- **Minecraft**: `26.2` (**unobfuscated** — official Mojang names directly in code, no remapping and no `mappings` configuration).
- **Fabric Loader**: `0.20.1` | **Fabric API**: `0.161.1+26.2` | **Fabric Loom**: `1.19-SNAPSHOT` (`net.fabricmc.fabric-loom`).
- **Java**: `25` (`JavaVersion.VERSION_25`, `options.release = 25`) | **Gradle**: `9.8.2`.
- **Mod ID / base package**: `slayersim` / `catgirlclaude.slayersim` (main class: `Slayersim`).
- **Gradle dependencies in 26.2**: use standard configurations (`implementation`, `compileOnly`, `include`), **never** deprecated `modImplementation` or `remapJar`.
- **MC 26.2 class naming & API conventions**: official Mojang names (e.g., `net.minecraft.resources.Identifier`, `ServerLevel`, `ServerPlayer`, `DataComponents`, `CompoundTag`). Do not use Yarn names (`ResourceLocation` -> `Identifier`, `ServerWorld` -> `ServerLevel`, `NbtCompound` -> `CompoundTag`). Additionally, in MC 26.2:
  - Vanilla entity type constants live in `EntityTypes` (e.g., `EntityTypes.ENDERMAN`, `EntityTypes.TEXT_DISPLAY`, `EntityTypes.MANNEQUIN`), not `EntityType`.
  - Colored item families on `Items` use `ColorCollection<Item>` (e.g., `Items.DYE.lime()`, `Items.STAINED_GLASS.red()`, `Items.STAINED_GLASS_PANE.black()`).
  - `Slime` and `MagmaCube` live in `net.minecraft.world.entity.monster.cubemob`.
  - Client screen transitions use `minecraft.gui.setScreen(...)` (mixin target `Gui#setScreen`, not `Minecraft#setScreen`), HUD methods such as `extractDeferredSubtitles()` live on `minecraft.gui.hud`, and flat world dimensions use `registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions()`.

### Server-First Architecture, Optional Client Layer & Zero-Dependencies Principle
- **Zero external dependencies**: the mod's only runtime dependency is `fabric-api` (plus JUnit in `testImplementation`). **Do not add** third-party libraries (e.g., SGui, Polymer, Fantasy) — build all UI and dimension mechanics using native Minecraft `26.2` + Fabric API.
- The mod is designed for **singleplayer** (integrated server inside the Minecraft client), and **all core gameplay logic, combat, stats, items, worlds, Slayers, and in-game UI** must remain **strictly server-side** using native MC `26.2` server mechanisms. Client-side code must **never** become a backbone or hard requirement for the mod's gameplay.
- In `fabric.mod.json`, **`"environment": "*"` must be preserved** (setting `"server"` would block loading the mod in singleplayer!).
- **Optional client-side layer (`client/` package)**: non-vital client-side code (`catgirlclaude.slayersim.client`, `client` entrypoint / client mixins) is permitted strictly for launcher/UX polish (e.g., revamped main title screen, `"Play SkyBlock"` entry flow) and future optional enhancements. Server-side packages must **never** import `net.minecraft.client.*`.
- Implement all core in-game UI and visual effects exclusively via native server-side mechanisms:
  - **GUI**: custom lightweight wrapper over `AbstractContainerMenu` / `ChestMenu` / `SimpleContainer`,
  - **Scoreboard**: per-player virtual scoreboard (packets `ClientboundSetDisplayObjectivePacket`, `ClientboundSetObjectivePacket`, `ClientboundSetScorePacket`),
  - **Tab List**: 80-slot (4×20) SkyBlock layout via fake entries using `ClientboundPlayerInfoUpdatePacket` + `ClientboundTabListPacket`,
  - **HUD**: Action Bar (`displayClientMessage(..., true)`), BossBar,
  - **Effects & holograms**: `Display.TextDisplay`, `Display.BlockDisplay`, `Display.ItemDisplay`, `ParticleOptions`, server-side sounds.
- **Textures & font**: assume vanilla textures (vanilla items, dyed leather armor, player heads with `ResolvableProfile`), while **Hypixel font icons are allowed** (from the `Skyblock Font` pack: `assets/minecraft/font/default.json`, PUA codepoints `U+E000`–`U+E02D` for stats, `U+E050`–`U+E05B` for skills, `U+E060`–`U+E068` + `✔`/`✖` for icons, `U+E070`–`U+E087` for mobs, as well as standard Hypixel Unicode symbols). Keep all glyphs centralized in `SkyblockIcons` — never scatter raw glyph literals across the codebase.

---

## 3. Source Verification and Uncertainty Handling
**Mandatory order of operations** whenever you are not 100% certain about any Hypixel SkyBlock mechanic, formula, stat value, boss phase, drop chance, or item behavior:

1. **CHECK THE WIKI FIRST**: the preferred source is **`https://hypixelskyblock.minecraft.wiki/`**. Verify exact numbers, formulas, cooldowns, mana/soulflow costs, HP thresholds, and boss/item behavior there.
2. **EXACT ITEM DATA (full SkyBlock item list)**: use **`./reference/neurepo`** as the reference for exact SkyBlock item IDs, stats, lore, recipes, skull textures, and item metadata.
3. **NEXT CHECK CODE INSPIRATION (for item/damage architecture)**: repository `https://github.com/strad-dev/m7` (architectural reference — see Section 4). Remember that `m7` targets Dungeons (Catacombs scaling), so **do not copy** dungeon multipliers or M7-specific assumptions into outside-Dungeon Slayers!
4. **FINALLY ASK THE USER**: if an issue is ambiguous, missing from the wiki, or involves a mod design decision (e.g., exact item list, progression vs. sandbox mode, warp coordinates on provided maps) — **ask instead of guessing**.
5. **Verify Minecraft 26.2 / Fabric APIs**: before using an uncertain MC/Fabric class signature or adding any external dependency, inspect official docs (`docs.fabricmc.net`) or decompiled Gradle sources (`./gradlew genSources`) / bytecode via `javap`.

### Local GUI Reference Captures (`reference/guis/`)
- The workspace contains a local, untracked **`reference/guis/`** folder (ignored via `.gitignore`) with captured live Hypixel SkyBlock GUI dumps (`*.md` and `*.json`), detailing exact container sizes, titles, slot indices, vanilla item IDs, custom skull Mojang texture hashes, legacy formatting codes, lore wording, and click interactions.
- **Mandatory workflow for any GUI work**: before creating a new GUI or modifying an existing one in `ui/menu/`, inspect the corresponding file(s) in `reference/guis/` first so layout, slot indices, icons, colors, lore phrasing, and sub-menu navigation match live Hypixel SkyBlock 1:1.
- **Never copy player-specific data**: reference dumps come from a live SkyBlock profile; never hardcode its personal storage contents, exact skill/slayer levels, pet lists, accessory counts, coin balances, tuning counts, leaderboard numbers, or profile/loadout names. Always drive dynamic values from `SkyblockProfile`, `StatPipeline`, and player storage (or neutral zero/empty defaults where unimplemented).
- **Never** use `fakeSign.setText(...)` after `setLevel` in `ServerSignInput` (it triggers `ServerLevel.sendBlockUpdated`, overwriting the client's virtual sign and closing `AbstractSignEditScreen` immediately); write sign text into `ClientboundBlockEntityDataPacket` via `SignText.DIRECT_CODEC`.
- **Stats Breakdown GUI (`EquipmentGui#openStatsBreakdown` -> `StatsBreakdownGui` + `StatsBreakdownModel`)**: wired to `StatPipeline.computeDetailed(player)` across all 75 SkyBlock stats and 8 categories, with 4-tier drill-down (`Your Stats Breakdown` -> `Stats ➜ <Stat>` -> `Flat Bonuses` / `Additive Buffs` / `Multiplicative Buffs` / `Cap` -> `Category: <Name>`), `Show All Stats` toggle, `Group By Category` toggle, and `Flatten Stats Menu` per-axis item modifier expansion (`reference/guis/all stats breakdown/`).
- **Tab List player heads (`TabListManager`)**: uses `ClientboundPlayerInfoUpdatePacket.Action.UPDATE_HAT` and `buildPlayerSlotProfile` on Column 0 rows `1..19` so live player skin heads display beside Tab List player names.
- **Developer diagnostics (`/dev`)**: `DevCommands` provides `/dev printstats [stat]`, `/dev printvitals`, `/dev printeffects`, `/dev printstash`, and `/dev printregion`.
- **Never commit or track `reference/`** in git (`reference/` must remain in `.gitignore`).

### Centauri Sandbox GUI Guidelines (`docs/CENTAURI_GUI_GUIDELINES.md`)
- Before creating or modifying any Centauri GUI in `ui/menu/`, read **[`docs/CENTAURI_GUI_GUIDELINES.md`](docs/CENTAURI_GUI_GUIDELINES.md)**.
- Key invariants enforced across all Centauri menus:
  - **No `➜` arrows** in Centauri GUI titles (use `" - "`) and keep titles stable for in-place `ServerGui` updates.
  - **Minimalist zero-redundancy lore**: never include redundant hints, `"TIP!"`, `"This item can be reforged!"`, or `"Right-click to view recipes!"` in catalog previews; always preserve item requirements.
  - **Standard toolbar & Sign input**: use `ServerSignInput` (`ui/ServerSignInput.java`) for Search (slot 50) and exact numeric prompts, `Rarity Filter` (slot 51), `Sort` (`A to Z`, `Z to A`, `Rarity` in slot 52), and restrained click/error sounds (`MenuIcons.playClickSound` / `playErrorSound`).
  - **Armor set parity**: 1 entry per set (variants separate), display piece priority `Helmet > Chestplate > Leggings > Boots`, set rarity = highest piece rarity, exact NEU-REPO leather dye colors, combined base stats (`min-max` from `1%` min obtainable floor to `50%` max obtainable floor for Dungeon Mob Armor), Full Set/Tiered bonuses only (no piece-only leaks on multi-piece sets), obtainable floors only (`M1–M4` omitted), and color-highlighted floor codes without brackets.

---

## 4. Architectural Conventions (Inspired by `strad-dev/m7`, Adapted to Fabric 26.2)

### 4.1 Item System (`items/`)
- **One file = one base item**: each custom item implements `SkyblockItem` and (optionally) capability interfaces:
  - `AbilityItem` (right/left click, mana/soulflow cost, cooldown, chat/action-bar messages),
  - `WeaponItem` / `BowItem` (including Shortbows — instant fire without drawing, attack speed),
  - `WearableItem` (armor and equipment, set bonuses, passives),
  - `AttunableItem` (Blaze Slayer daggers switching Ashen/Auric/Spirit/Crystal attunements),
  - `DeployableItem` (Power Orbs, Flares),
  - `ProjectileItem` (projectile tagging and on-hit handling).
- **Central registry**: `ItemRegistry` indexes all items by stable `skyblockId` (e.g., `ATOMSPLIT_KATANA`, `FINAL_DESTINATION_CHESTPLATE`).
- **Identity in `DataComponents.CUSTOM_DATA`** (improvement over lore parsing in `m7`):
  - Store structured NBT (`CompoundTag`) inside `DataComponents.CUSTOM_DATA` under the `slayersim` key: `id`, `reforge`, `recombobulated`, `enchants`, `hpb` (Hot/Fuming Potato Books), `art_of_war`, `gemstones`, `kills` (e.g., Final Destination), `attunement`, `stars`, `uuid` (for non-stackable items).
  - **Never parse stats from lore text** — lore is always generated unidirectionally from the item definition + `DataComponents.CUSTOM_DATA` via `ItemLoreBuilder`.
- **Independent definition axes (`ItemDef`)**:
  1. `baseStats` (item's base stats),
  2. `reforge` (reforge ID -> `(ReforgeId, ItemCategory, Rarity)` lookup table),
  3. `enchants` (ID + level),
  4. `upgrades` (HPB, FPB, Recombobulator, Art of War, kill-counter tier, etc.),
  5. `gemstones` (list of slots with type and quality).
  - Effective rarity (`effectiveRarity`) is always computed (`recombobulated ? baseRarity.next() : baseRarity`), never manually duplicated.

### 4.2 Stats and Damage System (`stats/`, `combat/`)
- **Single stat pipeline (`StatPipeline`)**:
  ```text
  statTotal = (sum of all flat base sources: profile + skills + slayers + armor + weapon + equipment + Accessory Power + Tunings + active Pet + temporary buffs)
            × (1 + sum of additive % modifiers / 100)
            × product of multiplicative modifiers
  ```
  - Do not confuse stat multipliers with hit-level damage multipliers.
  - Cache the computed `StatBlock` per player (for a few ticks) and invalidate on equipment, pet, buff, or held-slot changes.
- **Single damage gate (`DamageEngine`)**:
  - All combat math operates in **true SkyBlock units** (e.g., 210,000,000 HP for T4 Voidgloom, 150,000,000 HP for T4 Inferno Demonlord).
  - Do not rely on vanilla health (`maxHealth` is capped at 1024) or vanilla armor reduction — SkyBlock mobs maintain their own HP/Defense/TrueDefense/Immunity state, while the vanilla `LivingEntity` only mirrors proportional visual health and hurt animations (`ClientboundHurtAnimationPacket`). For player damage hurt feedback and client invulnerability ticks (`invulnerableTime`), emit `ServerLevel#broadcastDamageEvent(target, source)` (`ClientboundDamageEventPacket`) and enforce 10-tick SkyBlock damage i-frames (`PlayerVitals.HURT_INVULNERABILITY_TICKS`).
  - Intercept vanilla damage dealing (player -> mob and mob -> player) and route it through `DamageEngine`, including environmental True Damage (`DamageEngine#isEnvironmentalTrueDamage`: fire, lava, wither/wither rose, drowning, suffocation, cactus, freezing, etc.) and SkyBlock Fall Damage (`MaxHealth * 0.05 * excessBlocks * (1 - 0.05 * featherFallingLevel)`).
  - Remember: modern Hypixel SkyBlock does **not** use the legacy `Strength / 5` flat term in the base melee formula (`(5 + WeaponDamage) × (1 + Strength/100) × ...`). Verify every formula on the wiki.
  - **Integer Mana**: run Intelligence & multiplier math in `double`/`float`, but always `Math.floor` down to `int` in `PlayerVitals#computeMaxMana`, `computeNaturalManaRegen`, stored `currentMana`/`overflowMana`, and ability `Mana Cost`.
  - **Vitality**: scales all incoming healing and health regeneration for the player (`base = 100`, multiplier `Vitality / 100`).
  - **Potion / Pet Buffs**: `GOD_POTION_2` (`ui/menu/MenuIcons`, `PlayerBuffManager#contributeGodPotionStats`, `SkyblockProfile#godPotionRemainingTicks`) grants wiki combat/gathering/misc buffs + Fire Resistance + ambient Night Vision/Water Breathing, scaling duration with Alchemy level and highest-level Legendary `PARROT` pet (`Parrot Feather Infusion`, even from Pets storage; Legendary Parrot also grants active `Bird Discourse` Strength and upgrades Epic -> Legendary at Kat).

### 4.3 Slayer Bosses (`slayer/`)
- Model every boss as an **explicit state machine / phase controller** driven by server ticks (do not mix all boss logic into one giant monolith):
  - **Voidgloom Seraph**: `HITSHIELD` (99%/66%/33%), `NORMAL`, `LASER` (Broken Heart Radiation), plus parallel abilities (`YangGlyph`, `NukekubiFixation`, `Dissonance`).
  - **Inferno Demonlord**: `NORMAL`, `DEMONSPLIT` (Quazii + Typhoeus), passive `HellionShield` (Ashen → Spirit → Auric → Crystal rotation every 8 hits, 99% reduction on mismatched attunement), `FirePillar` (8 hits in 7s), `Immolate` (True Damage aura).
- Separate tabular tier data (HP, DPS, required XP, drop tables, RNG weights) from behavior logic.

### 4.4 Worlds and Warps (`world/`)
- Initial islands: **Hub** (`slayersim:hub`), **The End** (`slayersim:the_end`), **Crimson Isle** (`slayersim:crimson_isle`). The architecture must make adding more islands straightforward.
- Island maps come from Anvil region files (`r.X.Z.mca`) extracted by the author from the **Bobby** mod (MC `26.1+`). When importing, copy only `*.mca` files (ignore `.meta` and `last_access`) and never modify the source directory.
- Every island dimension **must use a void generator** with the matching `dimension_type` (Overworld for Hub, End for The End, Nether for Crimson Isle) so vanilla terrain never generates outside the `.mca` chunks.
- Manage worlds as separate dimensions (`ServerLevel`) with a configurable registry of islands, sub-areas (bounding boxes for scoreboard location names and mob spawners), and warps.
- **WorldGuard-like Protection (`WorldGuardManager`, `RegionFlag`, `ProtectionRegion`) & Breakable Blocks (`BreakableBlockManager`)**:
  - Global island regions (`HUB`, `THE_END`, `CRIMSON_ISLE`) deny block placement (`BLOCK_PLACE`), containers (`CONTAINER_ACCESS`), block/entity interactions (`INTERACT_BLOCK`, `INTERACT_ENTITY`, `ITEM_FRAME_INTERACT`, `ARMOR_STAND_INTERACT` — chests, barrels, furnaces, gates, doors, trapdoors, buttons, levers, benches, item frames, armor stands), and `PVP`, while explicitly preserving `BreakableBlockManager` regeneration zones (Hub Coal Mine ores regenerate in `200` ticks / 10s, with a 5-tick `OPTIMISTIC_MINING` continuation window so holding Destroy breaks regenerated cobblestone seamlessly), `NpcManager`, and `AbilityItem` right-click abilities.
- Every warp must work both via `/warp <name>` and via registered prefixless aliases (e.g., `/end`, `/hub`, `/crimson`, `/sepulture`).

### 4.5 Player Data Persistence (`data/`)
- Serialize player profiles (Combat XP, Slayer XP/levels, active quest, RNG Meter, Magical Power / Accessory Bag / selected Power / Tunings, Pets, Equipment, Wardrobe, Purse, Sacks, Stash, God Potion remaining ticks, settings) using **Codecs** (Fabric Data Attachment API or `SavedData` on the Overworld `ServerLevel`) so saving works reliably in singleplayer world saves.

### 4.6 Inventory-Full Policy & Stash System (`StashStorage` + `StashManager`)
- **NEVER** drop items onto the ground (`player.drop(...)` or `DropDelivery.giveOrDrop(...)`) when taking items out of a GUI or storage menu (e.g., `/pets`, Kat, Item Catalog, Hex, Equipment, Wardrobe, Crafting, Sandbox commands) and the player's inventory is full.
- Check inventory capacity via `InventoryHelper` (skipping locked SkyBlock Menu hotbar slot `8`). Overflow from Auto-Pickup world/mob drops (`DropDelivery`) and supported GUI returns (`EquipmentGui` unequip, `HexGui` item/gemstone returns via `StashManager#giveOrStash`) routes directly into persistent **Stash** (`StashStorage`, `StashManager`, `/viewstash`, `/pickupstash`, `/clearstash`, `/dev printstash`); strict extraction menus abort cleanly without dropping.
- `DropDelivery` is strictly for world drops (mob kills / broken blocks with Auto-Pickup).

### 4.7 Unified Sack-Aware Material System (`SackStorage` + `PlayerMaterials`)
- Every system that checks or consumes crafting, upgrade, or NPC materials (Kat, Crafting/Supercraft, NPCs, Forge, etc.) **MUST** go through `catgirlclaude.slayersim.items.PlayerMaterials` rather than scanning `player.getInventory()` directly.
- `PlayerMaterials` aggregates both the player's main inventory and persistent `SkyblockProfile#getSackStorage()` (`SackStorage`), validates `hasAll` atomically before mutation, and consumes from **Sacks first, then Inventory** (matching Hypixel SkyBlock behavior).

---

## 5. Code, Build, Test, and Git Standards
- **Project language**: **English across the entire project** — class/method/field names, Javadoc, inline comments, project notes (`AGENTS.md`, `PLAN.md`, `README.md`), git commit messages, and agent-to-user communication.
- **Build & verification**: after meaningful code changes, always run `./gradlew build` (or `./gradlew compileJava test`) to confirm zero compilation errors and no regressions.
- **Unit tests (JUnit 5)**: write deterministic unit tests without booting a full Minecraft server for pure math/state logic (damage formulas, `StatPipeline`, Magical Power scaling, Hellion Shield rotation, drop tables / Magic Find).
- **Commit & push policy**:
  - Commit and push to `origin/main` **multiple times per phase automatically without asking for user approval**.
  - Group changes into clean, logical, atomic commits (e.g., foundations, stats/data, combat engine, unit tests) using English Conventional Commits messages (`docs: ...`, `feat(stats): ...`, `feat(combat): ...`, `test: ...`, `fix: ...`).
  - Always ensure `./gradlew build` passes (compilation + all unit tests) before creating and pushing a commit.
  - Never force-push or rewrite published history.
- **Code hygiene**:
  - Do not leave dead template code behind (`ExampleMixin` must be removed once real mixins are added).
  - Keep mixins minimal and surgical (prefer Fabric API events when sufficient; use mixins only where Fabric API lacks a hook, such as intercepting the full damage pipeline or ticking/equipment hooks).
  - Do not add external dependencies without checking Minecraft `26.2` compatibility and getting user approval.
