# SlayerSim — Architecture & Implementation Plan

> **Goal**: A singleplayer, strictly server-side Fabric mod for **Minecraft 26.1** (Fabric Loader `0.20.1`, Java `25`, official Mojang mappings, **zero external dependencies beyond `fabric-api`**), serving as a **sandbox / simulator** of selected **Hypixel SkyBlock** mechanics with a focus on **Enderman Slayer (Voidgloom Seraph)** and **Blaze Slayer (Inferno Demonlord)**.

### Approved Design Decisions
- **Game mode**: **1:1 SkyBlock + Centauri Sandbox** — the main game and SkyBlock menus look and function **1:1 like Hypixel SkyBlock** (preserving the full gameplay loop: quests, Combat XP, minibosses, bosses, drops, RNG Meter, Accessory Bag, Pets, Skill/Slayer levels), while sandbox controls (item catalog, presets, XP/coin grants, toggles) live in a dedicated **Centauri** NPC/GUI modeled after Alpha SkyBlock, paired with **The Hex** (`/hex`) for upgrading items (with a command toggle to bypass needing the upgrade items in inventory).
- **1:1 SkyBlock visual fidelity (strict default)**: Everything must look **1:1 like Hypixel SkyBlock by default** — including tooltips/lore, GUIs, slot layouts, scoreboards, tab list, action bar, chat messages, nametags, and icons. Anything that does not look 1:1 like Hypixel SkyBlock **must not be added unless explicitly asked for by the user**. Live captured GUI dumps for 1:1 parity live in local untracked `reference/guis/` (never committed to git, and never copying personal player-specific values).
- **Phase 5 gear priority**: prioritize **T4 Voidgloom Melee** first (Atomsplit Katana, Final Destination Armor, Summoning Ring / Reaper Scythe, Ender Dragon & Enderman Pets, healing/utility essentials), followed by Blaze Slayer gear for Phase 7.
- **Initial worlds**: **Hub** (`slayersim:hub`), **The End** (`slayersim:the_end`), **Crimson Isle** (`slayersim:crimson_isle`) — loaded from Anvil region files (`r.X.Z.mca`) extracted from the **Bobby** mod (with datapack **void** dimensions so vanilla terrain never generates outside Bobby chunks).
- **Dependencies**: **Zero external libraries** (only `fabric-api` + JUnit for tests). Custom lightweight server-side GUI framework (`AbstractContainerMenu` / `ChestMenu`), virtual Scoreboard, and 80-slot Tab List built on native MC `26.1` packets.
- **Server-first + optional client layer**: All core gameplay, combat, items, worlds, Slayers, and in-game UI remain strictly server-side; an optional, non-vital `client/` layer handles UX polish (revamped title screen, `"Play SkyBlock"` persistent world entry) without ever acting as a gameplay backbone.
- **Textures & icons**: vanilla textures (vanilla items, dyed leather armor, custom player heads), using **`Skyblock Font` PUA glyphs by default** (`assets/minecraft/font/default.json`: `stats.png` `U+E000`–`U+E02D`, `skills.png` `U+E050`–`U+E05B`, `icons.png` `U+E060`–`U+E068` + `✔`/`✖`, `mobs.png` `U+E070`–`U+E087`) centralized in `ui/SkyblockIcons.java`.

---

## 1. Architecture & Package Layout

Base package: `catgirlclaude.slayersim`

```text
catgirlclaude.slayersim/
├── Slayersim.java                  # Mod entrypoint, registry and event initialization
├── config/                         # Island, warp, spawner, and general configuration
├── data/                           # Player profile persistence (SavedData / Data Attachments + Codecs)
│   ├── SkyblockProfile.java        # Combat XP, Slayer XP/Levels, Purse, RNG Meter, unlocks
│   ├── PetStorage.java             # Owned pets, active pet, XP, held items
│   ├── AccessoryBag.java           # Accessories, Magical Power, selected Power Stone, Tunings
│   └── EquipmentStorage.java       # 4 Equipment slots (Necklace, Cloak, Belt, Gloves) + Wardrobe
├── stats/                          # Stats engine (inspired by strad-dev/m7)
│   ├── Stat.java                   # Enum of all SkyBlock stats
│   ├── StatBlock.java              # Immutable stat map with arithmetic operations
│   ├── StatPipeline.java           # Source aggregation + additive% + multiplicative% + cache
│   ├── MagicalPower.java           # MP scaling -> Power Stones + Tuning Points
│   └── PlayerVitals.java           # Current HP, Mana, Overflow Mana, Soulflow, regen, Vitality
├── combat/                         # Single combat gate (inspired by strad-dev/m7)
│   ├── DamageEngine.java           # Melee, Bow/Shortbow, Ability, True Damage, Ferocity
│   ├── DamageNumbers.java          # Floating damage numbers (TextDisplay)
│   ├── MobHealthManager.java       # True SkyBlock HP/Defense/Type for mobs
│   ├── PlayerDeathHandler.java     # SkyBlock death (keep inventory, respawn on island, fail slayer)
│   └── CombatXpManager.java        # Combat XP, Combat Wisdom, Combat Skill levels
├── items/                          # Item system (1 file = 1 item, DataComponents.CUSTOM_DATA)
│   ├── SkyblockItem.java           # Base item interface + ItemStack builder
│   ├── AbilityItem.java            # Right/left-click abilities, cooldowns, Mana/Soulflow cost
│   ├── WeaponItem.java             # Melee weapons, stats, passives
│   ├── BowItem.java                # Bows and Shortbows (Juju, Terminator)
│   ├── WearableItem.java           # Armor and Equipment (Full Set Bonus, tiered bonus)
│   ├── AttunableItem.java          # Blaze daggers (switching Ashen/Spirit/Auric/Crystal)
│   ├── DeployableItem.java         # Power Orbs, Flares
│   ├── ItemRegistry.java           # Central registry keyed by skyblockId
│   ├── ItemData.java               # Read/write DataComponents.CUSTOM_DATA (id, reforge, enchants...)
│   ├── ItemDef.java                # Separated axes: base, reforge, enchants, upgrades, gems
│   ├── ItemLoreBuilder.java        # Hypixel SkyBlock style lore generator
│   ├── Reforge.java                # Reforge table per (ReforgeId, Category, Rarity)
│   ├── Enchant.java                # Enchantment definitions & effects + Ultimate Enchants
│   ├── Upgrade.java                # HPB, FPB, Recombobulator, Art of War, Gemstones
│   ├── weapons/                    # Katanas, Blaze Daggers, Hyperion, Juju, Terminator, Ragnarock...
│   ├── armor/                      # Final Destination, Crimson, Warden Helmet, Necron, Reaper Mask...
│   ├── utility/                    # AOTE/AOTV, Wand of Atonement, Florid, Overflux/Plasmaflux, Summoning...
│   └── materials/                  # Slayer drops and crafting materials
├── pets/                           # Pet system
│   ├── PetType.java                # Enderman, Ender Dragon, Golden Dragon, Blaze, Wisp, Black Cat...
│   ├── PetInstance.java            # Rarity, Level, XP, HeldPetItem
│   ├── PetPerk.java                # Passive and active pet perks
│   └── PetManager.java             # Visual floating pet (Display/ArmorStand) and stat hooks
├── slayer/                         # Slayer core
│   ├── SlayerType.java             # ENDERMAN, BLAZE
│   ├── SlayerQuestManager.java     # Active quest, Combat XP tracking, minibosses, RNG Meter, drops
│   ├── SlayerDropTable.java        # Drop weights, Magic Find, RNG Meter, RARE DROP messages
│   ├── voidgloom/                  # Voidgloom Seraph (T1–T4)
│   │   ├── VoidgloomBoss.java      # Boss state machine, Dissonance, DPS scaling
│   │   ├── HitshieldPhase.java     # Malevolent Hitshield (99%/66%/33%)
│   │   ├── LaserPhase.java         # Broken Heart Radiation (rotating beams, -healing debuff)
│   │   ├── YangGlyph.java          # Beacon throw, neutralized by standing near it
│   │   └── NukekubiFixation.java   # Floating heads, destroyed by looking at them
│   └── inferno/                    # Inferno Demonlord (T1–T4)
│       ├── InfernoBoss.java        # Boss state machine, Immolate (True Damage aura)
│       ├── HellionShield.java      # Attunements (Ashen/Spirit/Auric/Crystal), rotates every 8 hits
│       ├── DemonsplitPhase.java    # Split into Quazii (beam) and Typhoeus
│       └── FirePillar.java         # 4-block pillar, 8 hits in 7s (Wisp Pet synergy)
├── mobs/                           # Custom island mobs and Slayer minibosses
│   ├── SkyblockMob.java            # Mob definition (name, HP, damage, combat XP, drops, type)
│   ├── MobSpawnerManager.java      # Region spawners for provided worlds
│   └── ...                         # Endermen/Zealots/Voidling Fanatics/Extremists, Blazes/Smoldering Blazes...
├── world/                          # Multi-world (islands) and warps
│   ├── IslandRegistry.java         # Dimension definitions (Hub, The End, Crimson Isle...) + sub-areas
│   ├── WorldImportManager.java     # Loading user-provided worlds as dimensions
│   └── WarpManager.java            # /warp <location> and direct alias commands (/end, /hub, /crimson...)
├── ui/                             # 100% server-side UI (zero external dependencies)
│   ├── SkyblockIcons.java          # Central map of Skyblock Font icons (U+E000–U+E087) + Unicode
│   ├── ServerGui.java              # Custom lightweight wrapper over ChestMenu / AbstractContainerMenu
│   ├── ScoreboardManager.java      # SkyBlock sidebar (date, sub-area, Purse, active Slayer)
│   ├── TabListManager.java         # 80-slot (4x20) SkyBlock player list
│   ├── ActionBarManager.java       # HP / Defense / Mana / Soulflow / ability usage messages
│   └── menu/                       # Server-side chest GUIs
│       ├── SkyblockMenuGui.java    # Main SkyBlock Menu (9th hotbar slot)
│       ├── MaddoxGui.java          # Slayer & tier selection, RNG Meter, quick sandbox spawn
│       ├── PetsGui.java            # Pet selector, level, rarity, and held item config
│       ├── EquipmentGui.java       # 4 Equipment slots + Wardrobe
│       ├── AccessoryBagGui.java    # Magical Power + Maxwell Power Stone + Tunings config
│       ├── WarpGui.java            # Fast Travel across islands and locations
│       └── SandboxCatalogGui.java  # Item catalog + reforge/enchant/upgrade/gemstone editor
├── commands/                       # Player and developer commands (/warp, /end, /sb, /item, /slayer...)
└── mixin/                          # Minimal server-side mixins (only where Fabric API is insufficient)
```

---

## 2. Implementation Plan (Phases / Milestones)

### Phase 0: Skeleton Polish & Technical Foundations
- [x] Verify `./gradlew build` succeeds on the initial skeleton (`MC 26.1`, `Fabric 0.20.1`, `Java 25`).
- [x] Build the zero-dependency `ServerGui` wrapper (over `ChestMenu` / `SimpleContainer`, item theft protection, left/right/shift click handling) and `SkyblockIcons` with `Skyblock Font` glyph mappings.
- [x] Configure JUnit 5 unit testing infrastructure in `testImplementation` for the `stats` and `combat` modules.
- [x] Fill out metadata in `fabric.mod.json` (description, author, preserve `"environment": "*"`), and remove `ExampleMixin` once real mixins are introduced.

### Phase 1: Player Profile, Stats, and Combat Core
- [x] **Profile persistence (`data/`)**: save and load `SkyblockProfile` per world (Combat XP/Level, Slayer XP/Levels, Purse, Accessory Bag, Equipment, Pets, active settings) using Codecs.
- [x] **Stats system (`stats/`)**:
  - `Stat` enum: `HEALTH`, `DEFENSE`, `TRUE_DEFENSE`, `STRENGTH`, `CRIT_CHANCE`, `CRIT_DAMAGE`, `BONUS_ATTACK_SPEED`, `FEROCITY`, `INTELLIGENCE`, `ABILITY_DAMAGE`, `SPEED`, `HEALTH_REGEN`, `VITALITY`, `MENDING`, `MAGIC_FIND`, `COMBAT_WISDOM`, `DAMAGE`, `SOULFLOW`.
  - `StatBlock` + `StatPipeline` separating: flat base sources -> additive % -> multiplicative %.
  - `PlayerVitals`: ticking regeneration loop for HP (scaled by **Vitality**), Mana, Overflow Mana, and Soulflow; syncing vanilla heart display (visually stepped 20–40 HP) and movement speed (`Speed`).
- [x] **Damage engine (`combat/`)**:
  - Formulas verified against `hypixelskyblock.minecraft.wiki` for: Melee, Bow/Shortbow, Magic Ability, True Damage, Ferocity (multi-strike), Crit roll (Crit Chance -> Crit Damage), Defense reduction (`Def / (Def + 100)`), and True Defense reduction (`TrueDef / (TrueDef + 100)`).
  - `MobHealthManager`: tracks true SkyBlock HP, Defense, overhead nameplate (`[LvXX] Mob Name 12.5k/15k❤`).
  - `DamageNumbers`: colored `TextDisplay` floating damage numbers and crit formatting.
  - `CombatXpManager`: Combat XP award on kills (with Combat Wisdom) and Combat level stat bonuses.
  - `PlayerDeathHandler`: intercept lethal damage -> SkyBlock death keeping inventory, respawn at island spawn point, cancel active boss.
- [x] **Unit tests**: verify damage formulas, Defense/Vitality scaling, and stat pipeline aggregation.

### Phase 2: Item System, Enchantments, Reforges, and Upgrades
- [x] **Item framework (`items/`)** inspired by `strad-dev/m7`:
  - `SkyblockItem` + capability interfaces (`AbilityItem`, `WeaponItem`, `BowItem`, `WearableItem`, `AttunableItem`, `DeployableItem`).
  - `ItemData` backed by `DataComponents.CUSTOM_DATA` + `ItemDef` + `ItemLoreBuilder` (name colored by effective rarity, formatted stats, ability descriptions, rarity footer).
  - Right/left-click ability dispatcher with cooldowns, Mana/Soulflow consumption, and anti-double-click guards.
- [x] **Reforges, Enchantments, and Upgrades**:
  - Reforge tables for melee weapons, bows, armor, and equipment (e.g., Withered, Fabled, Ancient, Renowned, Necrotic, Spiritual, Precise, Waxed, Strengthened).
  - Key combat enchantments (Sharpness, Smite, Ender Slayer, Giant Killer, Prosecute/Execute, First/Triple-Strike, Syphon, Critical, Lethality, Thunderlord, Venomous, Smoldering, Mana Steal, Vicious, Champion) and Ultimate Enchants (Swarm, Soul Eater, Ultimate Wise, Chimera, Inferno, Fatal Tempo, Legion, Last Stand, Habanero Tactics).
  - Upgrades: Hot Potato Books, Fuming Potato Books, Recombobulator 3000, Art of War, Gemstones (Jasper, Ruby, Sapphire, Onyx, Opal, Amethyst).
- [x] **Developer command `/item` / `/sb give`**: fast item & upgrade testing before adding full sandbox catalog UI.

### Phase 3: Worlds (Bobby Islands), Sub-Areas, and Warp System
- [x] **Void dimensions and Bobby import (`world/`)**:
  - Register 3 datapack dimensions with a **void** generator (`minecraft:flat`, `layers: []`): **Hub** (`slayersim:hub`), **The End** (`slayersim:the_end`), **Crimson Isle** (`slayersim:crimson_isle`), with matching `dimension_type` (Overworld / End / Nether).
  - Implement `WorldImportManager`: on world startup, detect source folders (e.g., `config/slayersim/worlds/{hub,the_end,crimson_isle}/`) containing `r.X.Z.mca` files extracted from `.bobby/hypixel.net/...`, copy only `*.mca` (skipping `.meta` and `last_access`) into `<save>/dimensions/slayersim/<island>/region/` (when empty), and apply world rules (no natural vanilla mob spawns, no fire spread/weather griefing, block protection).
  - Configure placeholder sub-areas (`[TBD]`) in `IslandRegistry` (e.g., *Village*, *Dragon's Nest*, *Void Sepulture*, *Smoldering Tomb*, *Scarleton*, *Stronghold*).
- [x] **Warp system (`WarpManager`)**:
  - `/warp <location>` (plus `/warp set <location>` and `/warps`) and automatic registration of direct prefixless aliases (`/hub`, `/end`, `/sepulture`, `/drag`, `/crimson`, `/isle`, `/smoldering`, `/tomb` — currently using `[TBD]` placeholder coordinates with automatic safety spawn platforms).
  - Safe cross-dimension teleportation preserving player state, refreshing stats, and exposing island-change hooks for UI & Slayer cancellation.
- [x] **Mob spawner system (`mobs/`)**:
  - Configurable `MobSpawnerZone`s and `SkyblockMobType` definitions for The End mobs (Enderman, Zealot, Zealot Bruiser, Voidling Fanatic, Voidling Extremist) and Crimson Isle mobs (Blaze, Smoldering Blaze, Millennia-Aged Blaze, Wither Spectre) with `[TBD]` placeholder zones and `/mob` commands.
- [x] **Finalized 4-island setup (`Stillmap` auto-import)**: added **Private Island** (`slayersim:private_island`, `/is`) alongside **Hub**, **The End**, and **Crimson Isle**, calibrated warp coordinates, sub-area bounds, and mob spawner zones to the Stillmap worlds, and enabled automatic read-only `region/*.mca` discovery from the instance's `saves/Stillmap - *` folders.

### Phase 4: Server-Side UI — Scoreboard, Tab List, Action Bar, SkyBlock Menu
- [x] **Action Bar (`ActionBarManager`)**: persistent `❤ HP/MaxHP   ❈ Defense   ✎ Mana/MaxMana` (+ Soulflow / Overflow Mana / ability cast feedback).
- [x] **Scoreboard (`ScoreboardManager`)**: per-player virtual sidebar in Hypixel SkyBlock style (SkyBlock date/time, current sub-area, Purse, Soulflow, active Slayer Quest progress slot).
- [x] **Custom Tab List (`TabListManager`)**: 80-slot (4 columns × 20 rows) layout modeled on SkyBlock (Header/Footer, Island info, Profile, Combat stats, Skills, Active Pet, Active Slayer, Loadout).
- [x] **SkyBlock Menu (`SkyblockMenuGui`)**:
  - Locked 9th hotbar slot (Nether Star — *SkyBlock Menu*), clicking or `/sb` opens the main GUI.
  - Submenus: Profile & Stats, Skills, Slayers (Maddox), Pets, Equipment & Wardrobe, Accessory Bag & Maxwell (Magical Power + Tuning Points), Fast Travel (Warps), Sandbox Catalog & Upgrade Editor.

### Phase 5: Magical Power, Pets, Equipment, and Featured Gear
- [x] **Magical Power & Thaumaturgy**:
  - Accessory Bag MP math (`3/5/8/12/16/22` by rarity + upgrade-family deduplication) and sandbox Magical Power controls.
  - Power Stone selection (`PowerStone`: Hurtful, Silky, Bloody, Scorching, Sighted, Itchy, Slender, Fortuitous, Shaded, Sweet, Warrior) + `29.97 * (ln(0.0019 * MP + 1))^1.2` scaling formula + `StatsTuningGui` (1 pt / 10 MP across 8 stats).
- [x] **Equipment GUI, 18-Slot Wardrobe & Sandbox Loadouts**:
  - Real `ItemStack` persistence for 4 Equipment slots (Necklace, Cloak, Belt, Gloves) wired into `StatPipeline` and interactive `EquipmentGui`.
  - Authentic 2-page, 18-slot `WardrobeGui` (`/wardrobe` / `/wd`) with 1-click set swapping and deposit-from-inventory.
  - Complete `LoadoutStorage` / `LoadoutPreset` (`/loadout`, `LoadoutGui`) snapshots for gear, MP, Power Stone, Tunings, Combat XP, and active Pet.
- [ ] **Pet System (`pets/`)**: *(held per user request)*
  - Core Voidgloom and Blaze pets: **Enderman**, **Ender Dragon**, **Golden Dragon**, **Blaze**, **Wisp** (all tiers / Fire Pillar breaking & True Defense mechanics), **Black Cat** (Magic Find / Speed).
  - Levels 1–100 (1–200 for Golden Dragon), XP gained from Combat XP, Held Pet Items (Dwarf Turtle Shelmet, Crochet Tiger Plushie, Antique Remedies, Minos Relic), floating visual pet alongside the player.
- [ ] **Combat Gear & Utility Sets**: *(held per user request)*
  - *Voidgloom*: Final Destination Armor (Enderman kill counter + Soulflow crouch ability), Voidedge / Vorpal / Atomsplit Katana (Soulcry — +Ferocity and bonus Enderman damage), Summoning Ring / Reaper Scythe (summoning souls for hitshield), Terminator / Juju Shortbow.
  - *Blaze*: Crimson Armor (Dominus stacks + swipe), Warden Helmet, Firedust / Kindlebane / Pyrochaos Dagger and Twilight / Mawdredge / Deathripper Dagger (right-click attunement swap + passives + Burning Vengeance), SOS / Alert Flare, Wisp's Ice-Flavored Water / Gabagool/Chili buffs (optional).
  - *Shared / Utility*: Hyperion (Wither Impact: teleport + explosion + shield + heal), Aspect of the End / Aspect of the Void (Instant Transmission + Etherwarp), Wand of Atonement, Florid Zombie Sword, Mana Flux / Overflux / Plasmaflux Power Orb, Ragnarock Axe, Gyrokinetic Wand, Ice Spray Wand, Wither Cloak Sword, Maddox Batphone, Equipment (Molten, Implosion Belt, Rift Necklace, Vanquished Ghast Cloak, David's Cloak / Glowstone Gauntlet).

### Phase 6: Balance, Integration, End-to-End Testing, and Polish
- [ ] Verify full singleplayer gameplay on provided worlds (tick performance, effect smoothness, no memory/entity leaks on dimension switches).
- [ ] Debug/verbose mode (modeled after `/verbose` from `strad-dev/m7`): breakdown of stat and damage calculations to verify accuracy against Hypixel SkyBlock Wiki.
- [ ] Test all warp commands, world save/load, Slayers, and UI menus.

---

## Side Tracks (Optional / Parallel Slayer Modules)

> Slayers are treated as modular side tracks that can be developed alongside or independently of the core simulator roadmap rather than blocking the main phases.

### Side Track A: Enderman Slayer — Voidgloom Seraph (Tiers I–IV)
- [ ] **Slayer loop (`SlayerQuestManager`)**: start quest via Maddox / Batphone -> collect Combat XP from Endermen -> miniboss spawn chance (Voidling Devotee, Voidling Radical, Voidcrazed Maniac) -> boss spawn with animation and sound -> 3-minute timer -> drops with Magic Find & RNG Meter -> Slayer XP and level 1–9 unlocks.
- [ ] **Voidgloom Seraph mechanics** (every figure verified against `hypixelskyblock.minecraft.wiki`):
  - **Malevolent Hitshield** (99%, 66%, 33% HP): tier-dependent hit counter, blocks normal damage, escalating boss DPS while active; accounts for souls / shortbows / ferocity per wiki.
  - **Dissonance**: boss teleportation and AoE damage.
  - **Broken Heart Radiation** (T2–T4, laser phase): boss turns invulnerable, rotates laser beams (Display/Particles/Guardians), hits deal % Max HP as True Damage and stack a healing-reduction debuff.
  - **Yang Glyphs** (T3–T4): beacon throw onto the ground; player must stand near it before timeout or suffer lethal True Damage explosion.
  - **Nukekubi Fixations** (T3–T4): floating heads dealing escalating DPS; destroyed by looking directly at each head briefly.
- [ ] **Voidgloom Drops**: Null Sphere, Twilight Arrow Poison, Endersnake Rune / Hazmat Enderman / Pocket Espresso Machine, Handy Blood Chalice, Exceedingly Rare Ender Artifact Upgrader, Void Conqueror Enderman Skin, Enchanted Book (Ender Slayer VII / Mana Steal), **Judgement Core**, **Null Atom / Null Ovoid** (crafting).

### Side Track B: Blaze Slayer — Inferno Demonlord (Tiers I–IV)
- [ ] **Slayer loop**: start quest -> Combat XP from Blazes / Crimson Isle mobs -> minibosses (Flare Demon, Kindleheart Demon, Burningsoul Demon) -> boss spawn -> drops with Magic Find & RNG Meter -> Slayer XP (levels 1–9).
- [ ] **Inferno Demonlord mechanics** (every figure verified against `hypixelskyblock.minecraft.wiki`):
  - **Immolate**: passive True Damage aura (scaled by boss HP phase and tier).
  - **Hellion Shield** (T2–T4): active attunement (**Ashen**, **Spirit**, **Auric**, **Crystal**) rotating sequentially every 8 hits; mismatched attunement reduces damage by 99% (and blocks Ferocity).
  - **Demonsplit** (T2–T4, at HP thresholds e.g. 66%/33% per wiki): splits into **Quazii** (Spirit/Crystal, rotating "ROFLcopter" beam dealing True Damage and healing Quazii) and **Typhoeus** (Ashen/Auric).
  - **Fire Pillar** (T3–T4): fires an orb forming a 4-block pillar; requires 8 left-click hits within 7 seconds (Wisp Pet synergy), otherwise causes an instant lethal explosion.
- [ ] **Inferno Demonlord Drops**: Derelict Ashe, Lavatears Rune, Mana Disintegrator, Scorched Books, Archfiend Dice, High Class Archfiend Dice, Wilson's Engineering Plans, Subzero Inverter, Duplex/Fire Aspect/Smoldering/Inferno/Habanero Tactics, etc.

### User Todo Backlog (Non-Prioritized — After Core Phases)
- [x] **In-place GUI updates**: Refactor `ServerGui` and menu click handlers so changing a single item/value (e.g., updating Sandbox Combat XP) updates slots in-place via `SimpleContainer` / `AbstractContainerMenu` sync instead of opening a new `ChestMenu` (preserving mouse cursor position).
- [x] **Stat icons & colors alignment (Screenshots 1–3)**: Match `SkyblockIcons` (and stat display colors) to Hypixel SkyBlock's Combat Stats (Health, Defense, True Defense, Strength, Crit Chance, Crit Damage, Attack Speed, Ferocity, Swing Range, Intelligence, Ability Damage, Health Regen, Vitality, Mending) and Miscellaneous Stats (Speed, Magic Find, Pet Luck, Heat Resistance, Cold Resistance, Respiration, Pressure Resistance, Fear, Tracking).
- [x] **1.8-style combat feel**: Implement 1.8 combat mechanics — remove/neutralize 1.9+ attack cooldown delay (respecting SkyBlock Bonus Attack Speed / invulnerability ticks) and add Hypixel-like mob knockback.
- [x] **Authentic 6×9 SkyBlock Menu layout (Screenshot 4)**: Match the 54-slot SkyBlock Menu layout from top to bottom (leaving unimplemented systems as non-functional placeholder icons; verify sub-GUI layouts on `hypixelskyblock.minecraft.wiki` when implementing):
  - Row 1: Slot 13 Player Head (Stats / Your SkyBlock Profile), Slot 16 Chocolate Rabbit Head (Chocolate Factory)
  - Row 2: Slot 19 Diamond Sword (Skills), Slot 20 Painting (Collections), Slot 21 Book (Recipe Book), Slot 22 SkyBlock Level Head with stack count = level (SkyBlock Level), Slot 23 Book & Quill (Quest Log), Slot 24 Clock (Calendar & Events), Slot 25 Chest (Storage)
  - Row 3: Slot 29 Bag Head (Bags — Accessory Bag, etc.), Slot 30 Bone (Pets), Slot 31 Crafting Table (Crafting Table), Slot 32 Barrel (Loadouts), Slot 33 Bank Bag Head (Bank)
  - Row 5: Slot 47 Globe Head (Private Island), Slot 48 Name Tag (Profile Switching), Slot 49 Barrier (Close), Slot 50 Redstone Torch (Settings), Slot 51 Cookie (Booster Cookie)
  - All remaining slots filled with black stained glass panes.
- [x] **`/help` command**: Add `/help` displaying the full list of SlayerSim commands with brief descriptions.
- [x] **Correct Hub spawn location**: Move the Hub spawn point in `IslandRegistry` / `WarpManager` to the authentic location in front of the Community Center, facing the Private Island portal.
- [x] **Easy NPC system**: Add a lightweight server-side NPC framework (entity/display + skin/nametag + right-click interaction callbacks) for placing interactive SkyBlock NPCs across islands.
- [x] **Classic Armor Stand nametag style for damage splashes**: Keep using `Display.TextDisplay` in `DamageNumbers`, but configure its rendering properties (background, shadow/see-through, billboarding, scale) so damage splashes look like classic Minecraft armor stand nametags.
- [x] **Optional client-side layer, revamped title screen & dedicated SkyBlock world**:
  - Add a non-vital `client/` module (`catgirlclaude.slayersim.client`, `client` entrypoint in `fabric.mod.json`) that is never a backbone for core gameplay.
  - Revamp the main game title screen to look less vanilla and add a **"Play SkyBlock"** button.
  - Scope SlayerSim to **one persistent dedicated SkyBlock world** rather than injecting SkyBlock into every singleplayer world.
  - On first entry into SkyBlock, spawn the player on **Private Island** (`slayersim:private_island`) with a welcome message; on subsequent entries, spawn the player at the **spawn point of whichever island they last left on**.
- [x] **Detailed console logging system**: Add structured, configurable console logging for player and server actions (warps, GUI/menu actions, item equips/abilities, combat events, profile saves/loads, Slayer/mob lifecycle) with clean category prefixes and verbosity controls.
- [x] **The Hex (`/hex`)**: Implement Hypixel SkyBlock's Hex upgrade GUI (reforges, enchantments, HPB/FPB, Recombobulator, Art of War, gemstones, etc.) as a core upgrading interface, plus a command toggle (e.g., free-Hex / sandbox-Hex mode) that lets players apply upgrades without needing to own the upgrade items.
- [x] **Centauri Sandbox NPC/GUI (1:1 main game separation)**: Consolidate sandbox controls (item spawning, Combat/Slayer XP, Magical Power presets, coins, toggles) into a dedicated **Centauri** NPC & GUI modeled after Alpha Hypixel Network so the main SkyBlock menus and gameplay remain 1:1 with live Hypixel SkyBlock.
- [x] **Static website wiki**: Build a detailed static HTML/CSS/JS documentation wiki (no PHP/backend server required — opens directly in a browser or deploys cleanly to GitHub Pages) covering SlayerSim's mechanics, items, commands, stats/formulas, islands, NPCs, and Slayers.

---

## 3. Details to Clarify During Development
1. **Warp & spawner coordinates**: once the extracted `.mca` folders for **Hub**, **The End**, and **Crimson Isle** are supplied, we will finalize exact coordinates for warps (`/hub`, `/end`, `/sepulture`, `/crimson`, `/smoldering`, etc.) and zone bounding boxes.
2. **Exact MVP item list**: an initial roster is listed in Phase 5 and can be expanded or narrowed anytime for specific meta builds (e.g., T4 Voidgloom Melee vs RCM, T4 Blaze Dagger swap).
3. **Exact `Skyblock Font` icon mapping**: when creating `SkyblockIcons.java`, verify 1:1 cell indices in `stats.png`, `skills.png`, `icons.png`, and `mobs.png` so each stat maps to its exact glyph.
