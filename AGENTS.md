# SlayerSim — Instrukcje dla agentów

## 1. Cel projektu
**SlayerSim** (`slayersim`) to serwerowy mod Fabric dla **Minecraft 26.1** będący singleplayerowym **symulatorem / sandboxem** wybranych mechanik z **Hypixel SkyBlock**, skoncentrowanym na walce i Slayerach:
- **Tryb gry: Sandbox** — natychmiastowy dostęp do katalogu itemów, konfiguracji ekwipunku (reforge, enchanty, upgrade'y, gemstones, kills), Magical Power / Power Stone / Tuning Points, Petów, poziomów Skilli i Slayerów (w stylu `/m7loadout` z `strad-dev/m7`), przy pełnym wsparciu normalnej pętli Slayerów (questy, Combat XP, minibossy, bossy, dropy, RNG Meter) oraz skrótów testowych.
- **Enderman Slayer (Voidgloom Seraph)** — Tiery I–IV,
- **Blaze Slayer (Inferno Demonlord)** — Tiery I–IV,
- pełnym rdzeniu walki (statystyki, formuły obrażeń, Defense/True Defense, Health, Vitality, Mana, Soulflow, Ferocity, Combat XP, Magical Power, Pety, Equipment),
- wybranych przedmiotach (zbroje, bronie, łuki/shortbowy, utility, dropy ze slayerów, enchanty, reforge, upgrade'y),
- serwerowym UI (Scoreboard, Custom SkyBlock Menu, Custom Tab List 4×20, Action Bar, Damage Numbers),
- wielu światach/wymiarach imitujących wyspy (początkowo **Hub**, **The End**, **Crimson Isle**, wyciągane z plików `.mca` moda Bobby) oraz systemie warpów (`/warp <lokacja>` + bezpośrednie aliasy np. `/end`, `/hub`, `/crimson`, `/sepulture`).

Pełna mapa drogowa, podział na fazy i moduły znajduje się w [`PLAN.md`](PLAN.md).

---

## 2. Środowisko techniczne i niezmienniki (Minecraft 26.1 / Fabric)
Zweryfikowane na podstawie aktualnego szkieletu projektu (`gradle.properties`, `build.gradle`, `fabric.mod.json`):

- **Minecraft**: `26.1` (**unobfuscated** — oficjalne nazwy Mojang bezpośrednio w kodzie, brak remappingu i brak konfiguracji `mappings`).
- **Fabric Loader**: `0.20.1` | **Fabric API**: `0.145.1+26.1` | **Fabric Loom**: `1.19-SNAPSHOT` (`net.fabricmc.fabric-loom`).
- **Java**: `25` (`JavaVersion.VERSION_25`, `options.release = 25`) | **Gradle**: `9.8.2`.
- **Mod ID / pakiet bazowy**: `slayersim` / `catgirlclaude.slayersim` (główna klasa: `Slayersim`).
- **Zależności Gradle w 26.1**: używaj standardowych konfiguracji (`implementation`, `compileOnly`, `include`), **nie** przestarzałych `modImplementation` ani `remapJar`.
- **Nazewnictwo klas MC 26.1**: oficjalne nazwy Mojang (np. `net.minecraft.resources.Identifier`, `ServerLevel`, `ServerPlayer`, `DataComponents`, `CompoundTag`). Nie używaj nazw Yarn (`ResourceLocation` -> `Identifier`, `ServerWorld` -> `ServerLevel`, `NbtCompound` -> `CompoundTag`).

### Zasada „Server-Side Only w Singleplayer” i Zero Zależności
- **Zero zewnętrznych zależności**: jedyną zależnością moda jest `fabric-api` (oraz JUnit w `testImplementation`). **Nie dodawaj** bibliotek trzecich (np. SGui, Polymer, Fantasy) — wszystkie mechanizmy UI i wymiarów buduj na natywnym API Minecraft `26.1` + Fabric API.
- Mod jest projektowany pod **singleplayer** (zintegrowany serwer w kliencie Minecraft), ale **cała logika musi być wyłącznie po stronie serwera**.
- W `fabric.mod.json` **musi pozostać `"environment": "*"`** (ustawienie `"server"` zablokowałoby ładowanie moda w singleplayerze!).
- **ZAKAZ** importowania `net.minecraft.client.*`, tworzenia client-side mixinów, customowych ekranów (`Screen`), customowych rendererów lub własnych pakietów wymagających kodu klienta.
- Całe UI i efekty wizualne realizuj wyłącznie natywnymi mechanizmami serwerowymi:
  - **GUI**: własny lekki wrapper nad `AbstractContainerMenu` / `ChestMenu` / `SimpleContainer`,
  - **Scoreboard**: wirtualny scoreboard na gracza (pakiety `ClientboundSetDisplayObjectivePacket`, `ClientboundSetObjectivePacket`, `ClientboundSetScorePacket`),
  - **Tab List**: 80-slotowy (4×20) układ SkyBlock przez fałszywe wpisy `ClientboundPlayerInfoUpdatePacket` + `ClientboundTabListPacket`,
  - **HUD**: Action Bar (`displayClientMessage(..., true)`), BossBar,
  - **Efekty i hologramy**: `Display.TextDisplay`, `Display.BlockDisplay`, `Display.ItemDisplay`, `ParticleOptions`, dźwięki serwerowe.
- **Tekstury i font**: zakładamy tekstury vanilla (przedmioty vanilla, barwione zbroje skórzane, głowy z `ResolvableProfile`), ale **dopuszczalne są ikony z fonta Hypixela** (z paczki `Skyblock Font`: `assets/minecraft/font/default.json`, znaki PUA `U+E000`–`U+E02D` dla statystyk, `U+E050`–`U+E05B` dla skilli, `U+E060`–`U+E068` + `✔`/`✖` dla ikon, `U+E070`–`U+E087` dla mobów, a także standardowe znaki Unicode Hypixela). Wszystkie glify trzymaj centralnie w klasie `SkyblockIcons` — nigdy nie rozrzucaj surowych znaków po całym kodzie.

---

## 3. Weryfikacja źródeł i postępowanie przy niepewności
**Obowiązkowa kolejność działania**, gdy nie masz 100% pewności co do jakiejkolwiek mechaniki, wzoru, wartości statystyki, fazy bossa, szansy dropu lub działania przedmiotu z Hypixel SkyBlock:

1. **NAJPIERW sprawdź wiki**: preferowanym źródłem jest **`https://hypixelskyblock.minecraft.wiki/`**. Zweryfikuj tam dokładne liczby, wzory, cooldowny, koszty many/soulflow, progi HP i zachowanie bossów/itemów.
2. **NASTĘPNIE sprawdź inspirację kodową (dla architektury itemów/obrażeń)**: repozytorium `https://github.com/strad-dev/m7` (wzór architektury — patrz sekcja 4). Pamiętaj, że `m7` dotyczy Dungeonów (Catacombs scaling), więc **nie kopiuj** mnożników dungeonowych ani założeń specyficznych dla M7 do Slayerów poza Dungeonami!
3. **NA KOŃCU zapytaj użytkowniczkę**: jeśli dana kwestia jest niejednoznaczna, brakuje jej na wiki lub dotyczy decyzji projektowej moda (np. lista konkretnych itemów, tryb progresji vs sandbox, współrzędne warpów na dostarczonych mapach) — **zapytaj zamiast zgadywać**.
4. **Weryfikuj API Minecraft 26.1 / Fabric**: przed użyciem niepewnej sygnatury klasy MC/Fabric lub dodaniem zewnętrznej biblioteki sprawdź dokumentację (`docs.fabricmc.net`) lub zdekompilowane źródła Gradle (`./gradlew genSources`).

---

## 4. Konwencje architektoniczne (inspirowane `strad-dev/m7`, zaadaptowane do Fabric 26.1)

### 4.1 System przedmiotów (`items/`)
- **Jeden plik = jeden bazowy przedmiot**: każdy customowy przedmiot implementuje interfejs `SkyblockItem` i (opcjonalnie) interfejsy zdolności:
  - `AbilityItem` (kliknięcie PPM/LPM, koszt many/soulflow, cooldown, komunikaty),
  - `WeaponItem` / `BowItem` (w tym Shortbow — natychmiastowy strzał bez naciągania, attack speed),
  - `WearableItem` (zbroje i equipment, bonusy setowe, pasywki),
  - `AttunableItem` (sztylety Blaze Slayer z przełączaniem attunementu Ashen/Auric/Spirit/Crystal),
  - `DeployableItem` (Power Orby, Flary),
  - `ProjectileItem` (tagowanie pocisków i obsługa trafienia).
- **Centralny rejestr**: `ItemRegistry` indeksuje wszystkie przedmioty po stabilnym `skyblockId` (np. `ATOMSPLIT_KATANA`, `FINAL_DESTINATION_CHESTPLATE`).
- **Tożsamość w `DataComponents.CUSTOM_DATA`** (ulepszenie względem lore-parsing z `m7`):
  - Przechowuj ustrukturyzowany NBT (`CompoundTag`) w `DataComponents.CUSTOM_DATA` pod kluczem `slayersim`: `id`, `reforge`, `recombobulated`, `enchants`, `hpb` (Hot/Fuming Potato Books), `art_of_war`, `gemstones`, `kills` (np. Final Destination), `attunement`, `stars`, `uuid` (dla nie-stackowalnych itemów).
  - **Nigdy nie parsuj statystyk z tekstu lore** — lore jest zawsze jednokierunkowo generowane z definicji itemu + `DataComponents.CUSTOM_DATA` przez `ItemLoreBuilder`.
- **Niezależne osie definicji (`ItemDef`)**:
  1. `baseStats` (bazowe statystyki itemu),
  2. `reforge` (ID reforge -> tabela `(ReforgeId, ItemCategory, Rarity)`),
  3. `enchants` (ID + poziom),
  4. `upgrades` (HPB, FPB, Recombobulator, Art of War, kill-counter tier itp.),
  5. `gemstones` (lista slotów z typem i jakością).
  - Efektywna rzadkość (`effectiveRarity`) jest zawsze wyliczana (`recombobulated ? baseRarity.next() : baseRarity`), nigdy ręcznie duplikowana.

### 4.2 System statystyk i obrażeń (`stats/`, `combat/`)
- **Jeden pipeline statystyk (`StatPipeline`)**:
  ```
  statTotal = (suma wszystkich źródeł bazowych: profil + skille + slayery + zbroja + broń + equipment + Accessory Power + Tunings + aktywny Pet + tymczasowe buffy)
            × (1 + suma modyfikatorów addytywnych %)
            × iloczyn modyfikatorów multiplikatywnych
  ```
  - Nie myl mnożników statystyk z mnożnikami obrażeń (hit-level multipliers).
  - Cache'uj obliczony `StatBlock` na gracza (kilka ticków) i unieważniaj przy zmianie ekwipunku, peta, buffu lub trzymanego slotu.
- **Jedna brama zadawania obrażeń (`DamageEngine`)**:
  - Cała matematyka walki odbywa się w **prawdziwych jednostkach SkyBlock** (np. 210 000 000 HP dla T4 Voidgloom, 150 000 000 HP dla T4 Inferno Demonlord).
  - Nie polegaj na vanilla zdrowiu (`maxHealth` ma limit 1024) ani na vanilla redukcji pancerza — moby SkyBlock mają własny stan HP/Defense/TrueDefense/Immunity, a vanilla `LivingEntity` dostaje tylko wizualne odzwierciedlenie proporcji HP i animację trafienia (`ClientboundHurtAnimationPacket`).
  - Przechwytuj vanilla zadawanie obrażeń (gracz -> mob oraz mob -> gracz) i przekierowuj do `DamageEngine`.
  - Pamiętaj: w aktualnym SkyBlocku **nie ma** starego składnika `Strength / 5` w bazowym wzorze melee (`(5 + WeaponDamage) × (1 + Strength/100) × ...`). Każdy wzór weryfikuj na wiki.
  - **Vitality**: skaluje wszystkie źródła leczenia i regeneracji gracza (`base = 100`, mnożnik `Vitality / 100`).

### 4.3 Bossy Slayerowe (`slayer/`)
- Każdy boss modeluj jako **jawną maszynę stanów / faz** sterowaną tickiem serwera (nie mieszaj całej logiki bossa w jednym gigancie):
  - **Voidgloom Seraph**: `HITSHIELD` (99%/66%/33%), `NORMAL`, `LASER` (Broken Heart Radiation), plus równoległe zdolności (`YangGlyph`, `NukekubiFixation`, `Dissonance`).
  - **Inferno Demonlord**: `NORMAL`, `DEMONSPLIT` (Quazii + Typhoeus), pasywny `HellionShield` (rotacja Ashen → Spirit → Auric → Crystal co 8 trafień, redukcja 99% przy złym attunemencie), `FirePillar` (8 uderzeń w 7s), `Immolate` (True Damage aura).
- Oddziel dane tabelaryczne tierów (HP, DPS, wymagane XP, tabela dropów, wagi RNG) od logiki zachowań.

### 4.4 Światy i Warpy (`world/`)
- Początkowe wyspy: **Hub** (`slayersim:hub`), **The End** (`slayersim:the_end`), **Crimson Isle** (`slayersim:crimson_isle`). Architektura musi łatwo przyjmować kolejne wyspy.
- Mapy wysp pochodzą z plików regionów Anvil (`r.X.Z.mca`) wyciąganych przez autorkę z moda **Bobby** (MC `26.1`). Przy imporcie kopiuj wyłącznie pliki `*.mca` (ignoruj `.meta` i `last_access`) i nigdy nie modyfikuj katalogu źródłowego.
- Każdy wymiar wyspy **musi korzystać z pustego generatora (void)** z odpowiednim `dimension_type` (Overworld dla Hub, End dla The End, Nether dla Crimson Isle), aby poza chunkami z `.mca` nie generował się vanilla teren.
- Obsługuj światy jako osobne wymiary (`ServerLevel`) z konfigurowalnym rejestrem wysp, podstref (bounding boxy dla nazwy lokacji na scoreboardzie i spawnerów mobów) oraz warpów.
- Każdy warp musi działać zarówno przez `/warp <nazwa>`, jak i przez zarejestrowane skróty bez prefiksu (np. `/end`, `/hub`, `/crimson`, `/sepulture`).

### 4.5 Trwałość danych gracza (`data/`)
- Profil gracza (Combat XP, Slayer XP/poziomy, aktywny quest, RNG Meter, Magical Power / Accessory Bag / wybrany Power / Tunings, Pety, Equipment, Wardrobe, Purse, ustawienia) serializuj za pomocą **Codeców** (Fabric Data Attachment API lub `SavedData` na `ServerLevel` Overworlda), aby zapis działał niezawodnie w singleplayerowych zapisach świata.

---

## 5. Standardy kodu, kompilacji i testów
- **Język kodu i komentarzy**: angielski dla nazw klas, metod, identyfikatorów i Javadoc (zgodnie z ekosystemem Minecraft/Fabric); komunikacja z użytkowniczką po polsku.
- **Kompilacja i weryfikacja**: po istotnych zmianach w kodzie zawsze uruchamiaj `./gradlew build` (lub `./gradlew compileJava test`), aby potwierdzić brak błędów kompilacji i regresji.
- **Testy jednostkowe (JUnit)**: dla czystej logiki matematycznej (wzory obrażeń, `StatPipeline`, skalowanie Magical Power, rotacja Hellion Shield, tabele dropów / Magic Find) pisz deterministyczne testy jednostkowe bez uruchamiania pełnego serwera Minecraft.
- **Higiena zmian**:
  - Nie zostawiaj martwego kodu szablonowego (`ExampleMixin` usuń, gdy pojawią się docelowe mixiny).
  - Mixiny utrzymuj minimalne i precyzyjne (preferuj eventy Fabric API, gdy wystarczają; mixin stosuj tam, gdzie Fabric API nie daje punktu zaczepienia, np. intercept pełnego pipeline'u obrażeń lub modyfikacja ticku/ekwipunku).
  - Nie dodawaj zależności zewnętrznych bez sprawdzenia ich kompatybilności z Minecraft `26.1` i zgody użytkowniczki.
