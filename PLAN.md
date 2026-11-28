# SlayerSim — Plan architektury i implementacji

> **Cel**: Singleplayerowy, wyłącznie serwerowy mod Fabric dla **Minecraft 26.1** (Fabric Loader `0.20.1`, Java `25`, natywne nazwy Mojang, **zero zewnętrznych zależności poza `fabric-api`**), będący **sandboxem / symulatorem** wybranych mechanik **Hypixel SkyBlock** ze szczególnym naciskiem na **Enderman Slayer (Voidgloom Seraph)** i **Blaze Slayer (Inferno Demonlord)**.

### Ustalenia projektowe (zatwierdzone)
- **Tryb gry**: **Sandbox** — pełny katalog przedmiotów, edytor loadoutu/ulepszeń (reforge, enchanty, HPB/FPB, recombobulator, gemstones, kill counter), konfiguracja poziomów Skilli/Slayerów, Magical Power, Power Stone, Tuning Points i Petów, przy zachowaniu pełnej rozgrywki Slayerów (questy, Combat XP, minibossy, bossy, dropy, RNG Meter) oraz opcjonalnych skrótów do szybkiego testowania.
- **Światy początkowe**: **Hub** (`slayersim:hub`), **The End** (`slayersim:the_end`), **Crimson Isle** (`slayersim:crimson_isle`) — wczytywane z plików regionów Anvil (`r.X.Z.mca`) wyciąganych z moda **Bobby** (z datapackowymi wymiarami typu **void**, żeby poza chunkami Bobby nie generował się vanilla teren).
- **Zależności**: **Zero zewnętrznych bibliotek** (wyłącznie `fabric-api` + JUnit w testach). Własny lekki framework serwerowego GUI (`AbstractContainerMenu` / `ChestMenu`), wirtualny Scoreboard i 80-slotowy Tab List na natywnych pakietach MC `26.1`.
- **Tekstury i ikony**: tekstury vanilla (itemy, barwione zbroje skórzane, custom player heads), przy **dopuszczalnym użyciu ikon z paczki `Skyblock Font`** (`assets/minecraft/font/default.json`: `stats.png` `U+E000`–`U+E02D`, `skills.png` `U+E050`–`U+E05B`, `icons.png` `U+E060`–`U+E068` + `✔`/`✖`, `mobs.png` `U+E070`–`U+E087`) scentralizowanych w `ui/SkyblockIcons.java`.

---

## 1. Założenia architektoniczne i struktura pakietów

Pakiet bazowy: `catgirlclaude.slayersim`

```text
catgirlclaude.slayersim/
├── Slayersim.java                  # Entrypoint moda, inicjalizacja rejestrów i eventów
├── config/                         # Konfiguracja wysp, warpów, spawnerów, ustawień
├── data/                           # Trwałość profilu gracza (SavedData / Data Attachments + Codecs)
│   ├── SkyblockProfile.java        # Combat XP, Slayer XP/Levels, Purse, RNG Meter, odblokowania
│   ├── PetStorage.java             # Posiadane pety, aktywny pet, XP, held itemy
│   ├── AccessoryBag.java           # Akcesoria, Magical Power, wybrany Power Stone, Tunings
│   └── EquipmentStorage.java       # 4 sloty Equipment (Necklace, Cloak, Belt, Gloves) + Wardrobe
├── stats/                          # Silnik statystyk (inspirowany strad-dev/m7)
│   ├── Stat.java                   # Enum wszystkich statystyk SkyBlock
│   ├── StatBlock.java              # Niemutowalna mapa statystyk z operacjami arytmetycznymi
│   ├── StatPipeline.java           # Agregacja źródeł + additive% + multiplicative% + cache
│   ├── MagicalPower.java           # Skalowanie MP -> Power Stones + Tuning Points
│   └── PlayerVitals.java           # Bieżące HP, Mana, Overflow Mana, Soulflow, regeneracja, Vitality
├── combat/                         # Jedna brama walki (inspirowana strad-dev/m7)
│   ├── DamageEngine.java           # Melee, Bow/Shortbow, Ability, True Damage, Ferocity
│   ├── DamageNumbers.java          # Latające liczby obrażeń (TextDisplay)
│   ├── MobHealthManager.java       # Prawdziwe SkyBlock HP/Defense/Type dla mobów
│   ├── PlayerDeathHandler.java     # SkyBlockowa śmierć (brak dropu, respawn na wyspie, fail slayera)
│   └── CombatXpManager.java        # Combat XP, Combat Wisdom, poziomy Combat Skill
├── items/                          # System przedmiotów (1 plik = 1 item, DataComponents.CUSTOM_DATA)
│   ├── SkyblockItem.java           # Bazowy interfejs itemu + budowa ItemStacka
│   ├── AbilityItem.java            # Zdolności PPM/LPM, cooldowny, koszt Many/Soulflow
│   ├── WeaponItem.java             # Bronie białe, statystyki, pasywki
│   ├── BowItem.java                # Łuki i Shortbowy (Juju, Terminator)
│   ├── WearableItem.java           # Zbroje i Equipment (Full Set Bonus, tiered bonus)
│   ├── AttunableItem.java          # Sztylety Blaze (przełączanie Ashen/Spirit/Auric/Crystal)
│   ├── DeployableItem.java         # Power Orby, Flary
│   ├── ItemRegistry.java           # Centralny rejestr po skyblockId
│   ├── ItemData.java               # Odczyt/zapis DataComponents.CUSTOM_DATA (id, reforge, enchants...)
│   ├── ItemDef.java                # Rozdzielone osie: base, reforge, enchants, upgrades, gems
│   ├── ItemLoreBuilder.java        # Generator lore w stylu Hypixel SkyBlock
│   ├── Reforge.java                # Tabela reforge'y per (ReforgeId, Category, Rarity)
│   ├── Enchant.java                # Definicje i efekty enchantów + Ultimate Enchants
│   ├── Upgrade.java                # HPB, FPB, Recombobulator, Art of War, Gemstones
│   ├── weapons/                    # Katany, Sztylety Blaze, Hyperion, Juju, Terminator, Ragnarock...
│   ├── armor/                      # Final Destination, Crimson, Warden Helmet, Necron, Reaper Mask...
│   ├── utility/                    # AOTE/AOTV, Wand of Atonement, Florid, Overflux/Plasmaflux, Summoning...
│   └── materials/                  # Dropy ze slayerów i materiały craftingu
├── pets/                           # System petów
│   ├── PetType.java                # Enderman, Ender Dragon, Golden Dragon, Blaze, Wisp, Black Cat...
│   ├── PetInstance.java            # Rarity, Level, XP, HeldPetItem
│   ├── PetPerk.java                # Pasywne i aktywne perki petów
│   └── PetManager.java             # Przywoływanie wizualnego peta (Display/ArmorStand) i podpinanie statystyk
├── slayer/                         # Rdzeń Slayerów
│   ├── SlayerType.java             # ENDERMAN, BLAZE
│   ├── SlayerQuestManager.java     # Aktywny quest, zliczanie Combat XP, minibossy, RNG Meter, dropy
│   ├── SlayerDropTable.java        # Szanse dropu, Magic Find, RNG Meter, komunikaty RARE DROP
│   ├── voidgloom/                  # Voidgloom Seraph (T1–T4)
│   │   ├── VoidgloomBoss.java      # Maszyna stanów bossa, Dissonance, skalowanie DPS
│   │   ├── HitshieldPhase.java     # Malevolent Hitshield (99%/66%/33%)
│   │   ├── LaserPhase.java         # Broken Heart Radiation (obrotowe wiązki, -healing debuff)
│   │   ├── YangGlyph.java          # Rzut beaconem, neutralizacja przez podejście
│   │   └── NukekubiFixation.java   # Lewitujące głowy, niszczenie patrzeniem
│   └── inferno/                    # Inferno Demonlord (T1–T4)
│       ├── InfernoBoss.java        # Maszyna stanów bossa, Immolate (True Damage aura)
│       ├── HellionShield.java      # Attunementy (Ashen/Spirit/Auric/Crystal), rotacja co 8 hitów
│       ├── DemonsplitPhase.java    # Podział na Quazii (beam) i Typhoeus
│       └── FirePillar.java         # 4-blokowy filar, 8 uderzeń w 7s (Wisp Pet)
├── mobs/                           # Customowe moby wysp i minibossy slayerowe
│   ├── SkyblockMob.java            # Definicja moba (nazwa, HP, damage, combat XP, dropy, typ)
│   ├── MobSpawnerManager.java      # Spawner dla stref na dostarczonych światach
│   └── ...                         # Endermany/Zealoty/Voidling Fanatics/Extremists, Blaze'y/Smoldering Blazes...
├── world/                          # Wiele światów (wysp) i warpy
│   ├── IslandRegistry.java         # Definicje wymiarów (Hub, The End, Crimson Isle...) + strefy (sub-areas)
│   ├── WorldImportManager.java     # Ładowanie dostarczonych przez autorkę światów jako wymiarów
│   └── WarpManager.java            # /warp <lokacja> oraz bezpośrednie komendy (/end, /hub, /crimson...)
├── ui/                             # 100% serwerowe UI (zero zewnętrznych zależności)
│   ├── SkyblockIcons.java          # Centralna mapa ikon Skyblock Font (U+E000–U+E087) + Unicode
│   ├── ServerGui.java              # Własny lekki wrapper na ChestMenu / AbstractContainerMenu
│   ├── ScoreboardManager.java      # Sidebar SkyBlock (data, strefa, Purse, aktywny Slayer)
│   ├── TabListManager.java         # 80-slotowa (4x20) lista graczy SkyBlock
│   ├── ActionBarManager.java       # HP / Defense / Mana / Soulflow / komunikaty zdolności
│   └── menu/                       # Serwerowe GUI skrzynkowe
│       ├── SkyblockMenuGui.java    # Główne SkyBlock Menu (9. slot hotbara)
│       ├── MaddoxGui.java          # Wybór Slayera i tieru, RNG Meter, szybki spawn sandbox
│       ├── PetsGui.java            # Wybór, poziom, rarity i held item petów
│       ├── EquipmentGui.java       # 4 sloty Equipment + Wardrobe
│       ├── AccessoryBagGui.java    # Konfiguracja Magical Power + Maxwell Power Stone + Tunings
│       ├── WarpGui.java            # Fast Travel po wyspach i lokacjach
│       └── SandboxCatalogGui.java  # Katalog itemów + edytor reforge/enchantów/upgrade'ów/gemów
├── commands/                       # Komendy gracza i deweloperskie (/warp, /end, /sb, /item, /slayer...)
└── mixin/                          # Minimalne, serwerowe mixiny (tylko tam, gdzie Fabric API nie wystarcza)
```

---

## 2. Plan implementacji (Fazy / Kamienie milowe)

### Faza 0: Dopracowanie szkieletu i fundamentów technicznych
- [ ] Potwierdzić działanie `./gradlew build` w obecnym szkielecie (`MC 26.1`, `Fabric 0.20.1`, `Java 25`).
- [ ] Zbudować bazowy, bez-zależnościowy wrapper `ServerGui` (nad `ChestMenu` / `SimpleContainer`, blokada podnoszenia itemów, obsługa kliknięć lewy/prawy/shift) oraz klasę `SkyblockIcons` z mapowaniem glifów `Skyblock Font`.
- [ ] Skonfigurować bazową infrastrukturę testów jednostkowych (JUnit 5) w `testImplementation` dla modułów `stats` i `combat`.
- [ ] Uzupełnić metadane w `fabric.mod.json` (opis, autor, zachować `"environment": "*"`), usunąć `ExampleMixin` po dodaniu właściwych mixinów.

### Faza 1: Profil gracza, Statystyki i Rdzeń Walki
- [ ] **Trwałość profilu (`data/`)**: zapis i odczyt `SkyblockProfile` per świat (Combat XP/Level, Slayer XP/Levels, Purse, Accessory Bag, Equipment, Pets, aktywne ustawienia) z użyciem Codeców.
- [ ] **System statystyk (`stats/`)**:
  - `Stat` enum: `HEALTH`, `DEFENSE`, `TRUE_DEFENSE`, `STRENGTH`, `CRIT_CHANCE`, `CRIT_DAMAGE`, `BONUS_ATTACK_SPEED`, `FEROCITY`, `INTELLIGENCE`, `ABILITY_DAMAGE`, `SPEED`, `VITALITY`, `MENDING`, `MAGIC_FIND`, `COMBAT_WISDOM`, `DAMAGE`, `SOULFLOW`.
  - `StatBlock` + `StatPipeline` z separacją: źródła bazowe -> addytywne % -> multiplikatywne %.
  - `PlayerVitals`: tickująca pętla regeneracji HP (skalowanej przez **Vitality**), Many, Overflow Many i Soulflow; synchronizacja vanilla paska serc (skalowanego wizualnie do 20–40 HP) i prędkości poruszania (`Speed`).
- [ ] **Silnik obrażeń (`combat/`)**:
  - Zweryfikowane na `hypixelskyblock.minecraft.wiki` wzory dla: Melee, Bow/Shortbow, Magic Ability, True Damage, Ferocity (wielokrotne uderzenia), Crit roll (Crit Chance -> Crit Damage), redukcji obrażeń przez Defense (`Def / (Def + 100)`) i True Defense (`TrueDef / (TrueDef + 100)`).
  - `MobHealthManager`: przechowywanie prawdziwego SkyBlock HP, Defense, nazwy z paskiem HP nad głową (`[LvXX] Mob Name 12.5k/15k❤`).
  - `DamageNumbers`: kolorowe `TextDisplay` z liczbami obrażeń i krytów.
  - `CombatXpManager`: naliczanie Combat XP za zabójstwa (z Combat Wisdom) i bonusy poziomów Combat.
  - `PlayerDeathHandler`: przechwycenie śmiertelnych obrażeń -> SkyBlockowa śmierć bez tracenia eq, powrót na punkt spawnu wyspy, anulowanie aktywnego bossa.
- [ ] **Testy jednostkowe**: weryfikacja wzorów obrażeń, skalowania Defense/Vitality i agregacji statystyk.

### Faza 2: System przedmiotów, Enchantów, Reforge'y i Upgrade'ów
- [ ] **Framework przedmiotów (`items/`)** wzorowany na `strad-dev/m7`:
  - `SkyblockItem` + interfejsy zdolności (`AbilityItem`, `WeaponItem`, `BowItem`, `WearableItem`, `AttunableItem`, `DeployableItem`).
  - `ItemData` oparte o `DataComponents.CUSTOM_DATA` + `ItemDef` + `ItemLoreBuilder` (kolor nazwy z efektywnej rzadkości, sformatowane statystyki, opis zdolności, rzadkość na dole).
  - Dispatcher kliknięć PPM/LPM z cooldownami, konsumpcją Many/Soulflow i blokadą podwójnych kliknięć.
- [ ] **Reforge, Enchanty i Upgrade'y**:
  - Tabele reforge'y dla broni, łuków, zbroi i equipmentu (np. Withered, Fabled, Ancient, Renowned, Necrotic, Spiritual, Precise, Waxed, Strengthened).
  - Kluczowe enchanty bojowe (Sharpness, Smite, Ender Slayer, Giant Killer, Prosecute/Execute, First/Triple-Strike, Syphon, Critical, Lethality, Thunderlord, Venomous, Smoldering, Mana Steal, Vicious, Champion) oraz Ultimate Enchants (Swarm, Soul Eater, Ultimate Wise, Chimera, Inferno, Fatal Tempo, Legion, Last Stand, Habanero Tactics).
  - Upgrade'y: Hot Potato Books, Fuming Potato Books, Recombobulator 3000, Art of War, Gemstones (Jasper, Ruby, Sapphire, Onyx, Opal, Amethyst).
- [ ] **Komenda developerska `/item` / `/sb give`**: szybkie testowanie itemów i konfiguracji przed dodaniem pełnego craftingu/progresji.

### Faza 3: Światy (Wyspy z Bobby), Strefy i System Warpów
- [ ] **Wymiary void i import z Bobby (`world/`)**:
  - Zarejestrować 3 wymiary datapackowe z generatorem **void** (`minecraft:flat`, `layers: []`): **Hub** (`slayersim:hub`), **The End** (`slayersim:the_end`), **Crimson Isle** (`slayersim:crimson_isle`), z dobranymi `dimension_type` (Overworld / End / Nether).
  - Zaimplementować `WorldImportManager`: przy starcie świata automatycznie wykrywa foldery źródłowe (np. `config/slayersim/worlds/{hub,the_end,crimson_isle}/`) z plikami `r.X.Z.mca` wyciągniętymi z `.bobby/hypixel.net/...`, kopiuje wyłącznie `*.mca` (pomijając `.meta` i `last_access`) do `<save>/dimensions/slayersim/<island>/region/` (jeśli puste) i ustawia reguły świata (brak naturalnego spawnu vanilla mobów, brak niszczenia ognia/pogody, ochrona bloków).
  - Skonfigurować podstrefy (bounding boxes -> nazwa strefy na scoreboardzie, np. *Village*, *Dragon's Nest*, *Void Sepulture*, *Smoldering Tomb*, *Scarleton*, *Stronghold*).
- [ ] **System warpów (`WarpManager`)**:
  - `/warp <lokacja>` oraz automatyczne rejestrowanie bezpośrednich skrótów bez prefiksu (np. `/hub`, `/end`, `/sepulture`, `/drag`, `/crimson`, `/isle`, `/smoldering`, `/tomb` — dokładne współrzędne dopisane po dostarczeniu gotowych folderów `.mca`).
  - Bezpieczna teleportacja między wymiarami z zachowaniem stanu gracza, odświeżeniem scoreboardu/tab listy i anulowaniem bossa przy zmianie wyspy.
- [ ] **System spawnerów mobów (`mobs/`)**:
  - Konfigurowalne punkty/strefy spawnowania dla mobów z The End (Enderman, Zealot, Voidling Fanatic, Voidling Extremist) i Crimson Isle (Blaze, Smoldering Blaze, Millenia-Aged Blaze, Wither Spectre itp.).

### Faza 4: Serwerowe UI — Scoreboard, Tab List, Action Bar, SkyBlock Menu
- [ ] **Action Bar (`ActionBarManager`)**: stały pasek `❤ HP/MaxHP   ❈ Defense   ✎ Mana/MaxMana` (+ Soulflow / info o użyciu zdolności).
- [ ] **Scoreboard (`ScoreboardManager`)**: per-player wirtualny sidebar w stylu Hypixel SkyBlock (data/czas SkyBlock, aktualna strefa, Purse, aktywny Slayer Quest z paskiem postępu XP / `Slay the boss!`).
- [ ] **Custom Tab List (`TabListManager`)**: 80-slotowa (4 kolumny × 20 wierszy) tabela wzorowana na SkyBlock (Nagłówek/Stopka, Info o wyspie, Profil, Statystyki bojowe, Skille, Aktywny Pet, Aktywny Slayer, Buffy/Efekty).
- [ ] **SkyBlock Menu (`SkyblockMenuGui`)**:
  - Zablokowany 9. slot hotbara (Nether Star — *SkyBlock Menu*), kliknięcie otwiera główne GUI.
  - Podmenu: Profil i Statystyki, Skille, Slayery (Maddox), Pety, Equipment & Wardrobe, Accessory Bag & Maxwell (Magical Power + Tuning Points), Fast Travel (Warpy), Crafting / Upgrade / Sandbox Menu.

### Faza 5: Magical Power, Pety, Equipment i Wybrany Ekwipunek
- [ ] **Magical Power & Thaumaturgy**:
  - Accessory Bag z obliczaniem MP na podstawie rzadkości akcesoriów (z obsługą duplikatów / linii ulepszeń i rekombinacji).
  - Wybór Power Stone (Hurtful, Silky, Bloody, Scorching, Sighted, Itchy, Slender, Fortuitous...) + formuła skalowania MP z wiki + alokacja Tuning Points (1 pkt / 10 MP).
- [ ] **System Petów (`pets/`)**:
  - Pety kluczowe pod Voidglooma i Blaze'a: **Enderman**, **Ender Dragon**, **Golden Dragon**, **Blaze**, **Wisp** (wszystkie tiery / mechanika niszczenia Fire Pillar i True Defense), **Black Cat** (Magic Find / Speed).
  - Poziomy 1–100 (1–200 dla Golden Dragon), XP za Combat XP, Held Pet Items (Dwarf Turtle Shelmet, Crochet Tiger Plushie, Antique Remedies, Minos Relic), wizualny unoszący się pet obok gracza.
- [ ] **Zestawy przedmiotów bojowych i utility**:
  - *Voidgloom*: Final Destination Armor (z licznikiem zabitych Endermanów i zdolnością kucania za Soulflow), Voidedge / Vorpal / Atomsplit Katana (Soulcry — +Ferocity i obrażenia w Endermany), Summoning Ring / Reaper Scythe (przywoływanie dusz na hitshield), Terminator / Juju Shortbow.
  - *Blaze*: Crimson Armor (Dominus stacks + swipe), Warden Helmet, Firedust / Kindlebane / Pyrochaos Dagger oraz Twilight / Mawdredge / Deathripper Dagger (przełączanie attunementu PPM + pasywki + Burning Vengeance), SOS / Alert Flare, Wisp's Ice-Flavored Water / Gabagool/Chili buffy (opcjonalnie).
  - *Wspólne / Utility*: Hyperion (Wither Impact: teleport + wybuch + tarcza + leczenie), Aspect of the End / Aspect of the Void (Instant Transmission + Etherwarp), Wand of Atonement, Florid Zombie Sword, Mana Flux / Overflux / Plasmaflux Power Orb, Ragnarock Axe, Gyrokinetic Wand, Ice Spray Wand, Wither Cloak Sword, Maddox Batphone, Equipment (Molten, Implosion Belt, Rift Necklace, Vanquished Ghast Cloak, David's Cloak / Glowstone Gauntlet).

### Faza 6: Enderman Slayer — Voidgloom Seraph (Tiery I–IV)
- [ ] **Pętla Slayera (`SlayerQuestManager`)**: start zadania u Maddoxa / Batphone -> zbieranie Combat XP z Endermanów -> szansa na minibossy (Voidling Devotee, Voidling Radical, Voidcrazed Maniac) -> spawn bossa z animacją i dźwiękiem -> 3-minutowy timer -> dropy z Magic Find i RNG Meterem -> Slayer XP i odblokowania poziomów 1–9.
- [ ] **Mechaniki Voidgloom Seraph** (każda liczba zweryfikowana na `hypixelskyblock.minecraft.wiki`):
  - **Malevolent Hitshield** (99%, 66%, 33% HP): licznik trafień zależny od tieru, brak normalnych obrażeń, rosnący DPS bossa w czasie trwania tarczy; uwzględnienie dusz / shortbowów / ferocity (zgodnie z wiki).
  - **Dissonance**: teleportacja bossa i AoE obrażenia.
  - **Broken Heart Radiation** (T2–T4, faza laserów): boss staje się niewrażliwy, obraca wiązkami laserów (Display/Particles/Guardians), trafienie zadaje % Max HP jako True Damage i nakłada stackujący debuff redukcji leczenia.
  - **Yang Glyphs** (T3–T4): rzut beaconem na ziemię, gracz musi podejść i zneutralizować w limicie czasu, inaczej śmiertelny wybuch True Damage.
  - **Nukekubi Fixations** (T3–T4): lewitujące głowy zadające rosnący DPS; niszczenie poprzez patrzenie na głowę przez krótki ułamek sekundy.
- [ ] **Dropy Voidgloom**: Null Sphere, Twilight Arrow Poison, Endersnake Rune / Hazmat Enderman / Pocket Espresso Machine, Handy Blood Chalice, Exceedingly Rare Ender Artifact Upgrader, Void Conqueror Enderman Skin, Enchanted Book (Ender Slayer VII / Mana Steal), **Judgement Core**, **Null Atom / Null Ovoid** (crafting).

### Faza 7: Blaze Slayer — Inferno Demonlord (Tiery I–IV)
- [ ] **Pętla Slayera**: start zadania -> Combat XP z Blaze'ów / mobów Crimson Isle -> minibossy (Flare Demon, Kindleheart Demon, Burningsoul Demon) -> spawn bossa -> dropy z Magic Find i RNG Meterem -> Slayer XP (poziomy 1–9).
- [ ] **Mechaniki Inferno Demonlord** (każda liczba zweryfikowana na `hypixelskyblock.minecraft.wiki`):
  - **Immolate**: pasywna aura True Damage (skalowana z poziomem HP bossa i tierem).
  - **Hellion Shield** (T2–T4): aktywny attunement (**Ashen**, **Spirit**, **Auric**, **Crystal**), rotujący sekwencyjnie co 8 trafień; niewłaściwy attunement redukuje obrażenia o 99% (i blokuje Ferocity).
  - **Demonsplit** (T2–T4, przy progach HP np. 66%/33% wg wiki): podział na **Quazii** (Spirit/Crystal, obrotowy beam „ROFLcopter” zadający True Damage i leczący Quazii) oraz **Typhoeus** (Ashen/Auric).
  - **Fire Pillar** (T3–T4): wystrzelenie kuli tworzącej 4-blokowy filar; wymaga 8 uderzeń LPM w 7 sekund (synergia z Wisp Petem), inaczej natychmiastowa śmiertelna eksplozja.
- [ ] **Dropy Inferno Demonlord**: Derelict Ashe, Lavatears Rune, Mana Disintegrator, Scorched Books, Archfiend Dice, High Class Archfiend Dice, Wilson's Engineering Plans, Subzero Inverter, Duplex/Fire Aspect/Smoldering/Inferno/Habanero Tactics itp.

### Faza 8: Balans, Integracja, Testy End-to-End i Polerowanie
- [ ] Weryfikacja pełnej rozgrywki w singleplayerze na dostarczonych światach (wydajność ticków, płynność efektów, brak wycieków pamięci/encji przy zmianie wymiarów).
- [ ] Tryb debug/verbose (na wzór `/verbose` z `strad-dev/m7`): podgląd rozbicia obliczeń statystyk i obrażeń, by łatwo weryfikować zgodność z Hypixel SkyBlock Wiki.
- [ ] Testy wszystkich komend warpów, zapisu/wczytu świata, wszystkich tierów obu Slayerów i menu UI.

---

## 3. Szczegóły do doprecyzowania w trakcie prac
1. **Współrzędne warpów i stref spawnowania**: gdy dostarczysz wyodrębnione foldery `.mca` dla **Hub**, **The End** i **Crimson Isle**, ustalimy dokładne współrzędne warpów (`/hub`, `/end`, `/sepulture`, `/crimson`, `/smoldering` itd.) oraz bounding boxy stref na mapach.
2. **Dokładna lista przedmiotów na MVP**: wstępny zestaw znajduje się w Fazie 5 — można go w każdej chwili rozszerzyć lub zawęzić pod konkretne meta-buildy (np. T4 Voidgloom Melee vs RCM, T4 Blaze Dagger swap).
3. **Mapowanie konkretnych ikon `Skyblock Font`**: przy tworzeniu `SkyblockIcons.java` zweryfikujemy 1:1 indeksy komórek w `stats.png`, `skills.png`, `icons.png` i `mobs.png`, aby każda statystyka miała dokładnie swoją ikonę z paczki.
