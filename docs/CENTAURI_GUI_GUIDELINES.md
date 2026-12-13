# Centauri GUI Design & Implementation Guidelines

This document defines the mandatory conventions for all **Centauri** sandbox menus (`CentauriGui`, `CentauriSkillsGui`, `SandboxCatalogGui`, `CatalogModel`, and any future Centauri submenus). Every agent implementing or modifying a Centauri GUI must follow these rules strictly.

---

## 1. General Centauri GUI Standards

### 1.1 Titles & In-Place Updates
- **No Unicode arrow (`➜`) in Centauri GUI titles.** Use plain ASCII `" - "` separators (e.g., `"Centauri - Skills"`, `"Catalog - Armor"`, `"Armor - Shadow Assassin Armor"`).
- **Keep titles stable across page/filter/sort/boost updates** on the same screen so `ServerGui#canUpdateInPlace` updates slot contents smoothly without flickering or resetting the cursor. Put page numbers (`(1/3)`) on the header icon (slot 4) rather than changing the chest title.

### 1.2 Minimalist, Zero-Redundancy Lore
- **Never include unnecessary, repeated, or self-evident filler text.**
  - Do not write multi-line explanations of how clicking works in the header icon when every grid item already lists its click actions.
  - Do not append `"Click to give full set!"` or `"Click to give piece (stays open)!"` when the action is obvious; use concise hints (`"Click to give"`, `"Shift-Click to fill inventory"`, `"Grants all 4 pieces."`).
  - Strip flavor/tutorial/reforge/recipe hints (`"This item can be reforged!"`, `"TIP!"`, `"Right-click to view recipes!"`) from catalog overview previews.

### 1.3 Restrained Sound Feedback
- **Add sound feedback sparingly** — only on meaningful actions, never on passive header/filler slots:
  - Navigation, opening submenus, page turns, sort/filter toggles, search open/clear, and stat-boost/floor adjustments: `MenuIcons.playClickSound(player)` (`SoundEvents.UI_BUTTON_CLICK`, volume `0.4f`, pitch `1.0f`).
  - Item/set grants: `EXPERIENCE_ORB_PICKUP` (handled by `CatalogModel`).
  - Invalid sign input or full inventory: `MenuIcons.playErrorSound(player)` (`SoundEvents.NOTE_BLOCK_BASS`, volume `0.5f`, pitch `0.8f`).

### 1.4 Standard Bottom Toolbar (Row 5, 6×9 Chests)
All paginated or browsable Centauri catalog/list menus use the standard Hypixel bottom-row layout:
- **Slot 45 (`5,0`)**: `Previous Page` (`Items.ARROW`, shown only when `page > 0`)
- **Slot 48 (`5,3`)**: `Go Back` (`Items.ARROW` via `MenuIcons.addNavigationRow`)
- **Slot 49 (`5,4`)**: `Close` (`Items.BARRIER` via `MenuIcons.addNavigationRow`)
- **Slot 50 (`5,5`)**: `Search` (`Items.OAK_SIGN` opening `ServerSignInput`; Right-Click clears active search)
- **Slot 51 (`5,6`)**: `Rarity Filter` (`Items.ENDER_EYE` cycling `No Filter` + `Rarity.values()`; Shift-Click resets)
- **Slot 52 (`5,7`)**: `Sort` (`Items.HOPPER` cycling `A to Z`, `Z to A`, `Rarity` with `▶` highlight)
- **Slot 53 (`5,8`)**: `Next Page` (`Items.ARROW`, shown only when `page + 1 < totalPages`)

### 1.5 Sign GUI Prompts (`ServerSignInput`)
- Use `ServerSignInput.open(player, line0, line1, line2, line3, onSubmit)` for free-text search queries and exact numeric inputs (e.g., Dungeon Stat Boost `1–50`).
- Always follow Hypixel's 4-line sign prompt convention (line 0 blank for input, line 1 `"^^^^^^^^^^^^^^^"`, lines 2–3 concise prompt + expected range/context).
- Never modify real world blocks; `ServerSignInput` uses client-only block/entity packets and restores the real block automatically on submit.
- Validate numeric inputs gracefully: strip `%`/whitespace, clamp to valid bounds, play `MenuIcons.playErrorSound(player)` + chat warning on invalid non-blank input, and reopen the parent GUI.

---

## 2. Armor Catalog & Armor Submenu Rules

### 2.1 Item Data Integrity (`collection_items.json` & `WearableItem`)
- **Accurate Leather Colors**: Every dyed leather armor piece must carry its exact `color` integer from `reference/neurepo/items/<ID>.json` (`"leatherColor"` in `collection_items.json`, `getLeatherColor()` on Java `SkyblockItem`s). Uncolored leather (`LEATHER_*`, `FARM_SUIT_BOOTS`) remains undyed.
- **Human-Readable Names**: Never display raw internal IDs (e.g., `ABYSSAL`, `SHIMMERING_LIGHT`, `TANK_MINER`) as GUI item or set names. Every set must have an explicit human-readable `setDisplayName` (or clean suffix-stripped fallback) and standalone pieces must display their own `getDisplayName()`.
- **Clean Category Subtitles**: `categorySubtitle` must not repeat the rarity prefix (e.g., `"CHESTPLATE"`, not `"LEGENDARY CHESTPLATE"`), because `ItemLoreBuilder` prepends `effectiveRarity().getDisplayName()`.

### 2.2 Set Grouping, Display Piece & Rarity
- **One Entry per Set**: Group armor pieces by `setId` so each set occupies a single slot in `Catalog - Armor`. Upgraded or fragged variants (e.g., `Shadow Assassin Armor` vs. `⚚ Shadow Assassin Armor`, or future Wither -> Storm/Necron/Goldor/Maxor variants) must be listed as separate entries.
- **Representative Piece Priority**: Always use the **Helmet** as the display icon; if a set has no helmet, fall back in order: **Chestplate -> Leggings -> Boots**.
- **Set Rarity**: Display the set name and footer using the **highest `Rarity`** among the pieces in the set (evaluated in `Helmet -> Chestplate -> Leggings -> Boots` order).

### 2.3 Armor Set Overview Lore (Grid Preview)
Follow this exact section order with zero redundant text:
1. **Combined Base Stats**: Sum all base stats across every piece in the set (including non-combat stats like `Farming Fortune`, `Sea Creature Chance`, `Mining Speed`, `Sweep`).
   - For Dungeon Mob Armor with Stat Boost scaling, display each stat as `+<min>-<max>` spanning **`1%` on the lowest obtainable floor** up to **`50%` on the highest obtainable floor**.
2. **Set & Tiered Bonuses Only**:
   - For multi-piece sets, list **only** `Full Set Bonus`, `Tiered Bonus`, and full-set abilities (plus their direct stat/cap sub-blocks). **Never** display single-piece bonuses (`Piece Bonus`, per-piece `Ability`, or per-piece arrow/passive text) in the set preview.
   - For standalone single-piece armors, show that piece's own ability/bonus.
   - Strip `"This item can be reforged!"`, `"TIP!"`, and `"Right-click to view recipes!"`.
3. **Requirements**: Always preserve item/set requirements (e.g., `Requires Enderman Slayer 3.`, `Requires Combat Skill 22.`).
4. **Rarity Footer**: Bold `<RARITY> ARMOR SET` / `<RARITY> DUNGEON ARMOR SET` for multi-piece sets, or `<RARITY> <SUBTITLE>` for single-piece entries.
5. **Minimal Click Hints**: `Left-Click: Give full set` / `Right-Click: Pieces & options` (or `Left-Click: Give item` for single pieces).

### 2.4 Dungeon Mob Armor Submenu (`openArmorSet`)
- **Obtainable Floors Only**: Each Dungeon Mob Armor exposes only the floors on which it can actually drop (`WearableItem#getObtainableDungeonFloors()` — e.g., `F2–F7, M5–M7` for Skeleton Master).
- **Omit Redundant Master Floors**: `M1–M4` do not appear in `DungeonFloor` or the floor selector because they are statistically identical to `F4–F7`.
- **Color-Highlighted Floor Selector**: Highlight the selected floor by color (`GREEN` for normal floors, `RED` for Master Mode floors, `GRAY` for unselected) — **never** wrap the selected code in brackets like `[F1]`.
- **Stat Boost Range & Sign Prompt**: Clamp Stat Boost to `1%–50%`. The central anvil (`Stat Boost: <N>%`) opens `ServerSignInput` on Left-Click to type an exact percentage (`1–50`), and toggles `1% / 50%` on Right-Click.

---

## 3. Checklist for Future Centauri GUIs
- [ ] Title uses `" - "` (no `➜`) and stays constant during in-place refreshes.
- [ ] Bottom row uses `MenuIcons.addNavigationRow` plus standard slots `50` (Search), `51` (Rarity Filter), `52` (Sort), `45`/`53` (Pagination) where applicable.
- [ ] `MenuIcons.playClickSound` / `playErrorSound` used only on meaningful interactions.
- [ ] No raw SkyBlock IDs, no duplicate rarity words in footers, no `"TIP!"` or `"This item can be reforged!"` clutter in catalog previews.
- [ ] Unit tests in `src/test/java/.../ui/` verify sorting, filtering, preview lore, and edge cases.

### 3.1 Progression Maxing & Diagnostic Notes
- **Centauri Progression Maxing (`CentauriSkillsGui`, `CentauriGui`)**: Maxing or raising Skills, Collections, or Slayers grants positive XP/collection deltas through `SkillLevelUpNotifier#onSkillLevelUp`, `CollectionManager#addCollection`, and Slayer level-up handlers so unlock and level-up banners fire in chat rather than mutating levels silently.
- **Stats Breakdown GUI (`EquipmentGui#openStatsBreakdown`)**: Renders `Flat`, `Additive`, and `Multiplicative` modifier summaries via `StatPipeline.computeDetailed(player)` matching `reference/guis/006_your_stats_breakdown.md`, with clickable chat source summaries. **TODO**: Implement the dedicated per-stat source breakdown sub-GUI once a `reference/guis/` capture for clicking individual stat cards is provided.
- **Sign Inputs (`ServerSignInput`)**: Opens a virtual oak sign above the player (`y + 4`) and populates prompt text directly via `ClientboundBlockEntityDataPacket` without calling `fakeSign.setText(...)` on the server level (preventing tick-end block-entity syncs from closing `AbstractSignEditScreen`).
