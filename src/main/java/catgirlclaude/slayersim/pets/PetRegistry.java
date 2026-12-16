package catgirlclaude.slayersim.pets;

import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Central registry of all SkyBlock {@link PetType} definitions (0.27.3 Magic Find Rework &amp; 0.28 Pet Growth).
 */
public final class PetRegistry {

    private static final Map<String, PetType> PETS = new LinkedHashMap<>();

    static {
        registerAll();
    }

    private PetRegistry() {
    }

    private static void register(PetType type) {
        PETS.put(type.id().toUpperCase(Locale.ROOT), type);
    }

    public static PetType get(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        return PETS.get(PetStorage.PetRecord.normalizeTypeId(id));
    }

    public static PetType getOrDefault(String id) {
        PetType found = get(id);
        return found != null ? found : PETS.get("ENDERMAN");
    }

    public static Collection<PetType> all() {
        return Collections.unmodifiableCollection(PETS.values());
    }

    private static String fmt(double val) {
        return MenuIcons.formatStatNumber(val);
    }

    private static List<Component> perk(String title, Component... lines) {
        java.util.ArrayList<Component> out = new java.util.ArrayList<>(1 + lines.length);
        out.add(MenuIcons.plain(title, ChatFormatting.GOLD));
        Collections.addAll(out, lines);
        return out;
    }

    private static void registerAll() {
        // 1. Golden Dragon (Combat, 1-200; hatched at Lvl 101+, post-0.27.3 no base Magic Find)
        register(new PetType(
                "GOLDEN_DRAGON",
                "Golden Dragon",
                SkillType.COMBAT,
                "Combat Pet",
                200,
                List.of(Rarity.LEGENDARY),
                MenuIcons.TEX_PET_GOLDEN_DRAGON,
                (rarity, level) -> {
                    if (level <= 100) {
                        return StatBlock.empty();
                    }
                    int t = level - 100;
                    return StatBlock.builder()
                            .add(Stat.STRENGTH, 25.0 + 0.25 * t)
                            .add(Stat.BONUS_ATTACK_SPEED, 25.0 + 0.25 * t)
                            .build();
                },
                List.of(
                        (r, lvl) -> {
                            if (lvl <= 100) {
                                return perk("Golden Dragon Egg",
                                        MenuIcons.plain("Hatches at Level 100 into a mighty", ChatFormatting.GRAY),
                                        MenuIcons.plain("Golden Dragon!", ChatFormatting.GRAY));
                            }
                            int t = lvl - 100;
                            return perk("Gold's Power",
                                    MenuIcons.line(MenuIcons.text("Increase the potency of ", ChatFormatting.GRAY), MenuIcons.text("Midas'", ChatFormatting.GOLD)),
                                    MenuIcons.line(MenuIcons.text("Sword", ChatFormatting.GOLD), MenuIcons.text(" and ", ChatFormatting.GRAY), MenuIcons.text("Midas Staff's ", ChatFormatting.GOLD), MenuIcons.text("Greed Ability", ChatFormatting.DARK_PURPLE)),
                                    MenuIcons.line(MenuIcons.text("by ", ChatFormatting.GRAY), MenuIcons.text(fmt(5.0 + 0.05 * t) + "%", ChatFormatting.GREEN), MenuIcons.text(".", ChatFormatting.GRAY)));
                        },
                        (r, lvl) -> lvl <= 100 ? List.of() : perk("Shining Scales",
                                MenuIcons.line(MenuIcons.text("Grants ", ChatFormatting.GRAY), MenuIcons.text("+15" + SkyblockIcons.STRENGTH + " Strength", ChatFormatting.RED), MenuIcons.text(" to your pet", ChatFormatting.GRAY)),
                                MenuIcons.line(MenuIcons.text("for each digit in your ", ChatFormatting.GRAY), MenuIcons.text("Gold Collection", ChatFormatting.GOLD), MenuIcons.text(".", ChatFormatting.GRAY)),
                                MenuIcons.plain("(Max 100M collection)", ChatFormatting.DARK_GRAY)),
                        (r, lvl) -> {
                            if (lvl <= 100) return List.of();
                            int t = lvl - 100;
                            double perFive = 0.25 + 0.0025 * t;
                            double cap = 2.5 + 0.025 * t;
                            return perk("Dragon's Greed",
                                    MenuIcons.line(MenuIcons.text("Grants ", ChatFormatting.GRAY), MenuIcons.text("+" + fmt(perFive) + "%" + SkyblockIcons.STRENGTH + " Strength", ChatFormatting.RED), MenuIcons.text(" per ", ChatFormatting.GRAY), MenuIcons.text("5" + SkyblockIcons.MAGIC_FIND, ChatFormatting.AQUA)),
                                    MenuIcons.line(MenuIcons.text("Magic Find", ChatFormatting.AQUA), MenuIcons.text(". ", ChatFormatting.GRAY), MenuIcons.text("(Max +" + fmt(cap) + "%)", ChatFormatting.DARK_GRAY)));
                        },
                        (r, lvl) -> {
                            if (lvl <= 100) return List.of();
                            int t = lvl - 100;
                            double perM = 0.125 + 0.00125 * t;
                            double cap = 125.0 + 1.25 * t;
                            return perk("Legendary Treasure",
                                    MenuIcons.line(MenuIcons.text("Gain ", ChatFormatting.GRAY), MenuIcons.text(fmt(perM) + "%", ChatFormatting.RED), MenuIcons.text(" damage for every million", ChatFormatting.GRAY)),
                                    MenuIcons.line(MenuIcons.text("coins in your bank. ", ChatFormatting.GRAY), MenuIcons.text("(Max " + fmt(cap) + "%)", ChatFormatting.DARK_GRAY)));
                        },
                        (r, lvl) -> lvl <= 100 ? List.of() : perk("Symbiosis",
                                MenuIcons.line(MenuIcons.text("If you own a level ", ChatFormatting.GRAY), MenuIcons.text("200 Golden", ChatFormatting.GREEN)),
                                MenuIcons.line(MenuIcons.text("Dragon", ChatFormatting.GREEN), MenuIcons.text(", gain ", ChatFormatting.GRAY), MenuIcons.text("+5 coins", ChatFormatting.GOLD), MenuIcons.text(" per monster", ChatFormatting.GRAY)),
                                MenuIcons.plain("kill for every other unique maxed", ChatFormatting.GRAY),
                                MenuIcons.plain("Combat Pet that you own.", ChatFormatting.GRAY))
                )
        ));

        // 2. Ender Dragon (Combat, Epic / Legendary)
        register(new PetType(
                "ENDER_DRAGON",
                "Ender Dragon",
                SkillType.COMBAT,
                "Combat Pet",
                100,
                List.of(Rarity.EPIC, Rarity.LEGENDARY),
                MenuIcons.TEX_PET_ENDER_DRAGON,
                (rarity, level) -> StatBlock.builder()
                        .add(Stat.STRENGTH, 0.5 * level)
                        .add(Stat.CRIT_DAMAGE, 0.5 * level)
                        .add(Stat.CRIT_CHANCE, 0.1 * level)
                        .build(),
                List.of(
                        (r, lvl) -> perk("End Strike",
                                MenuIcons.line(MenuIcons.text("Deal ", ChatFormatting.GRAY), MenuIcons.text(fmt(2.0 * lvl) + "%", ChatFormatting.GREEN), MenuIcons.text(" more damage to ", ChatFormatting.GRAY), MenuIcons.text(SkyblockIcons.ENDER + " Ender", ChatFormatting.DARK_PURPLE)),
                                MenuIcons.plain("mobs.", ChatFormatting.GRAY)),
                        (r, lvl) -> perk("One With The Dragon",
                                MenuIcons.line(MenuIcons.text("Buffs the ", ChatFormatting.GRAY), MenuIcons.text("Aspect of the Dragons", ChatFormatting.GOLD)),
                                MenuIcons.line(MenuIcons.text("sword by ", ChatFormatting.GRAY), MenuIcons.text(fmt(0.5 * lvl) + " ", ChatFormatting.GREEN), MenuIcons.text(SkyblockIcons.DAMAGE + " Damage", ChatFormatting.RED), MenuIcons.text(" and ", ChatFormatting.GRAY), MenuIcons.text(fmt(0.3 * lvl), ChatFormatting.GREEN), MenuIcons.text(" " + SkyblockIcons.STRENGTH, ChatFormatting.RED)),
                                MenuIcons.text("Strength.", ChatFormatting.RED)),
                        (r, lvl) -> r.ordinal() < Rarity.LEGENDARY.ordinal() ? List.of() : perk("Superior",
                                MenuIcons.line(MenuIcons.text("Increases all ", ChatFormatting.GRAY), MenuIcons.text("Combat", ChatFormatting.RED), MenuIcons.text(" Stats by ", ChatFormatting.GRAY), MenuIcons.text(fmt(0.1 * lvl) + "%", ChatFormatting.GREEN), MenuIcons.text(".", ChatFormatting.GRAY)))
                )
        ));

        // 3. Phoenix (Combat, Special / Very Special)
        register(new PetType(
                "PHOENIX",
                "Phoenix",
                SkillType.COMBAT,
                "Combat Pet",
                100,
                List.of(Rarity.SPECIAL, Rarity.VERY_SPECIAL),
                MenuIcons.TEX_PET_PHOENIX,
                (rarity, level) -> StatBlock.builder()
                        .add(Stat.STRENGTH, 10.0 + 0.5 * level)
                        .add(Stat.INTELLIGENCE, 50.0 + 1.0 * level)
                        .build(),
                List.of(
                        (r, lvl) -> perk("Rekindle",
                                MenuIcons.line(MenuIcons.text("Before death, become ", ChatFormatting.GRAY), MenuIcons.text("immune", ChatFormatting.YELLOW), MenuIcons.text(" and", ChatFormatting.GRAY)),
                                MenuIcons.line(MenuIcons.text("gain ", ChatFormatting.GRAY), MenuIcons.text(fmt(10.0 + 0.1 * lvl) + " " + SkyblockIcons.STRENGTH + " Strength", ChatFormatting.RED), MenuIcons.text(" for ", ChatFormatting.GRAY), MenuIcons.text(fmt(2.0 + 0.02 * lvl), ChatFormatting.GREEN), MenuIcons.text(" seconds", ChatFormatting.GRAY)),
                                MenuIcons.plain("60s cooldown", ChatFormatting.DARK_GRAY)),
                        (r, lvl) -> perk("Fourth Flare",
                                MenuIcons.line(MenuIcons.text("On 4th melee strike, ", ChatFormatting.GRAY), MenuIcons.text("ignite", ChatFormatting.GOLD), MenuIcons.text(" mobs,", ChatFormatting.GRAY)),
                                MenuIcons.line(MenuIcons.text("dealing ", ChatFormatting.GRAY), MenuIcons.text(fmt(1.0 + 0.12 * lvl) + "x", ChatFormatting.RED), MenuIcons.text(" your ", ChatFormatting.GRAY), MenuIcons.text(SkyblockIcons.CRIT_DAMAGE + " Crit Damage", ChatFormatting.BLUE), MenuIcons.text(" each", ChatFormatting.GRAY)),
                                MenuIcons.line(MenuIcons.text("second for ", ChatFormatting.GRAY), MenuIcons.text(fmt(2.0 + 0.02 * lvl), ChatFormatting.GREEN), MenuIcons.text(" seconds", ChatFormatting.GRAY))),
                        (r, lvl) -> r.ordinal() < Rarity.VERY_SPECIAL.ordinal() ? List.of() : perk("Magic Bird",
                                MenuIcons.plain("You may always fly on your private", ChatFormatting.GRAY),
                                MenuIcons.plain("island and garden.", ChatFormatting.GRAY)),
                        (r, lvl) -> r.ordinal() < Rarity.VERY_SPECIAL.ordinal() ? List.of() : perk("Eternal Coins",
                                MenuIcons.plain("Don't lose coins from death.", ChatFormatting.GRAY))
                )
        ));

        // 4. Black Cat (Combat, Legendary / Mythic, post-0.27.3 Magic Find Rework)
        register(new PetType(
                "BLACK_CAT",
                "Black Cat",
                SkillType.COMBAT,
                "Combat Pet",
                100,
                List.of(Rarity.LEGENDARY, Rarity.MYTHIC),
                MenuIcons.TEX_PET_BLACK_CAT,
                (rarity, level) -> StatBlock.builder()
                        .add(Stat.BONUS_ATTACK_SPEED, 0.4 * level)
                        .add(Stat.SPEED, 0.75 * level)
                        .build(),
                List.of(
                        (r, lvl) -> perk("Candy Lover",
                                MenuIcons.line(MenuIcons.text("Mobs drop Candy ", ChatFormatting.GRAY), MenuIcons.text(fmt(0.2 * lvl) + "%", ChatFormatting.GREEN), MenuIcons.text(" more often", ChatFormatting.GRAY)),
                                MenuIcons.line(MenuIcons.text("during ", ChatFormatting.GRAY), MenuIcons.text("Spooky Festivals", ChatFormatting.GOLD), MenuIcons.text(".", ChatFormatting.GRAY))),
                        (r, lvl) -> perk("Long Claws",
                                MenuIcons.line(MenuIcons.text("Grants a ", ChatFormatting.GRAY), MenuIcons.text(fmt(lvl) + "%", ChatFormatting.GREEN), MenuIcons.text(" chance to deal ", ChatFormatting.GRAY), MenuIcons.text("+1" + SkyblockIcons.DAMAGE, ChatFormatting.RED)),
                                MenuIcons.line(MenuIcons.text("Damage", ChatFormatting.RED), MenuIcons.text(" to ", ChatFormatting.GRAY), MenuIcons.text("Spooky", ChatFormatting.GOLD), MenuIcons.text(" mobs.", ChatFormatting.GRAY))),
                        (r, lvl) -> perk("Hunter",
                                MenuIcons.line(MenuIcons.text("Grants ", ChatFormatting.GRAY), MenuIcons.text("+" + fmt(lvl) + SkyblockIcons.SPEED + " Speed Cap", ChatFormatting.WHITE), MenuIcons.text(".", ChatFormatting.GRAY))),
                        (r, lvl) -> r.ordinal() < Rarity.MYTHIC.ordinal() ? List.of() : perk("Looting",
                                MenuIcons.line(MenuIcons.text("Mobs drop ", ChatFormatting.GRAY), MenuIcons.text(fmt(0.15 * lvl) + "%", ChatFormatting.GREEN), MenuIcons.text(" more collection items.", ChatFormatting.GRAY)))
                )
        ));

        // 5. Bal (Mining, Common - Legendary)
        register(new PetType(
                "BAL",
                "Bal",
                SkillType.MINING,
                "Mining Pet",
                100,
                List.of(Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE, Rarity.EPIC, Rarity.LEGENDARY),
                MenuIcons.TEX_PET_BAL,
                (rarity, level) -> StatBlock.builder()
                        .add(Stat.HEAT_RESISTANCE, 1.5 * level)
                        .add(Stat.MINING_FORTUNE, 1.0 * level)
                        .build(),
                List.of(
                        (r, lvl) -> {
                            double maxPristine = switch (r) {
                                case COMMON -> 0.5;
                                case UNCOMMON -> 1.0;
                                case RARE -> 1.5;
                                case EPIC -> 2.0;
                                default -> 3.0;
                            };
                            return perk("Furnace",
                                    MenuIcons.line(MenuIcons.text("Grants ", ChatFormatting.GRAY), MenuIcons.text("+" + fmt(maxPristine * (lvl / 100.0)) + SkyblockIcons.PRISTINE + " Pristine", ChatFormatting.DARK_PURPLE), MenuIcons.text(" while in the", ChatFormatting.GRAY)),
                                    MenuIcons.line(MenuIcons.text("Magma Fields", ChatFormatting.RED), MenuIcons.text(".", ChatFormatting.GRAY)));
                        },
                        (r, lvl) -> {
                            if (r.ordinal() < Rarity.RARE.ordinal()) return List.of();
                            double maxHeat = switch (r) {
                                case RARE -> 1.0;
                                case EPIC -> 2.0;
                                default -> 4.0;
                            };
                            return perk("Dispersion",
                                    MenuIcons.line(MenuIcons.text("While in the ", ChatFormatting.GRAY), MenuIcons.text("Crystal Hollows", ChatFormatting.DARK_PURPLE), MenuIcons.text(", killing", ChatFormatting.GRAY)),
                                    MenuIcons.line(MenuIcons.text("mobs reduces your ", ChatFormatting.GRAY), MenuIcons.text(SkyblockIcons.HEAT_RESISTANCE + " Heat", ChatFormatting.RED), MenuIcons.text(" by ", ChatFormatting.GRAY), MenuIcons.text(fmt(maxHeat * (lvl / 100.0)), ChatFormatting.RED), MenuIcons.text(".", ChatFormatting.GRAY)));
                        },
                        (r, lvl) -> r.ordinal() < Rarity.LEGENDARY.ordinal() ? List.of() : perk("Cannibal",
                                MenuIcons.line(MenuIcons.text("Increases damage dealt to ", ChatFormatting.GRAY), MenuIcons.bold("Bal", ChatFormatting.RED), MenuIcons.text(" by", ChatFormatting.GRAY)),
                                MenuIcons.line(MenuIcons.text(fmt(1.0 * lvl) + "%", ChatFormatting.GREEN), MenuIcons.text(".", ChatFormatting.GRAY)))
                )
        ));

        // 6. Scatha (Mining, 0.28 Common - Legendary)
        register(new PetType(
                "SCATHA",
                "Scatha",
                SkillType.MINING,
                "Mining Pet",
                100,
                List.of(Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE, Rarity.EPIC, Rarity.LEGENDARY),
                MenuIcons.TEX_PET_SCATHA,
                (rarity, level) -> StatBlock.builder()
                        .add(Stat.MINING_SPEED, 1.0 * level)
                        .add(Stat.MINING_FORTUNE, 1.25 * level)
                        .build(),
                List.of(
                        (r, lvl) -> {
                            double mult = switch (r) {
                                case COMMON -> 0.1;
                                case UNCOMMON -> 0.2;
                                case RARE -> 0.3;
                                case EPIC -> 0.4;
                                default -> 0.5;
                            };
                            return perk("Burrowing",
                                    MenuIcons.line(MenuIcons.text("Grants a ", ChatFormatting.GRAY), MenuIcons.text("+" + fmt(mult * lvl) + "%", ChatFormatting.GREEN), MenuIcons.text(" chance to find", ChatFormatting.GRAY)),
                                    MenuIcons.line(MenuIcons.text("Treasure Chests", ChatFormatting.YELLOW), MenuIcons.text(" while mining.", ChatFormatting.GRAY)));
                        },
                        (r, lvl) -> {
                            if (r.ordinal() < Rarity.EPIC.ordinal()) return List.of();
                            double mult = r == Rarity.EPIC ? 1.0 : 1.25;
                            return perk("Drill Infusion",
                                    MenuIcons.line(MenuIcons.text("Grants ", ChatFormatting.GRAY), MenuIcons.text("+" + fmt(mult * lvl) + SkyblockIcons.MINING_FORTUNE + " Gemstone Fortune", ChatFormatting.GOLD), MenuIcons.text(" to", ChatFormatting.GRAY)),
                                    MenuIcons.plain("Drills.", ChatFormatting.GRAY));
                        },
                        (r, lvl) -> r.ordinal() < Rarity.LEGENDARY.ordinal() ? List.of() : perk("Bejeweled Eyes",
                                MenuIcons.line(MenuIcons.text("Gain ", ChatFormatting.GRAY), MenuIcons.text("+" + fmt(0.2 * lvl) + "% Gemstone Powder", ChatFormatting.LIGHT_PURPLE), MenuIcons.text(" from", ChatFormatting.GRAY)),
                                MenuIcons.plain("all sources.", ChatFormatting.GRAY))
                )
        ));

        // 7. Glacite Golem (Mining, Common - Legendary)
        register(new PetType(
                "GLACITE_GOLEM",
                "Glacite Golem",
                SkillType.MINING,
                "Mining Pet",
                100,
                List.of(Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE, Rarity.EPIC, Rarity.LEGENDARY),
                MenuIcons.TEX_PET_GLACITE_GOLEM,
                (rarity, level) -> StatBlock.builder()
                        .add(Stat.COLD_RESISTANCE, 0.1 * level)
                        .add(Stat.MINING_SPEED, 1.25 * level)
                        .build(),
                List.of(
                        (r, lvl) -> {
                            double mult = switch (r) {
                                case COMMON -> 0.1;
                                case UNCOMMON, RARE -> 0.15;
                                default -> 0.2;
                            };
                            return perk("Powder-powered",
                                    MenuIcons.line(MenuIcons.text("Gain ", ChatFormatting.GRAY), MenuIcons.text("+" + fmt(mult * lvl) + "%", ChatFormatting.GREEN), MenuIcons.text(" more ", ChatFormatting.GRAY), MenuIcons.text("Glacite Powder", ChatFormatting.AQUA), MenuIcons.text(" from", ChatFormatting.GRAY)),
                                    MenuIcons.plain("most sources.", ChatFormatting.GRAY));
                        },
                        (r, lvl) -> {
                            if (r.ordinal() < Rarity.RARE.ordinal()) return List.of();
                            double mult = r == Rarity.RARE ? 0.75 : 1.0;
                            return perk("Iceborn",
                                    MenuIcons.line(MenuIcons.text("Gain ", ChatFormatting.GRAY), MenuIcons.text("+" + fmt(mult * lvl), ChatFormatting.GREEN), MenuIcons.text(" " + SkyblockIcons.MINING_FORTUNE + " Mining Fortune", ChatFormatting.GOLD), MenuIcons.text(" while in", ChatFormatting.GRAY)),
                                    MenuIcons.line(MenuIcons.text("the ", ChatFormatting.GRAY), MenuIcons.text("Glacite Mineshafts", ChatFormatting.AQUA), MenuIcons.text(".", ChatFormatting.GRAY)));
                        },
                        (r, lvl) -> r.ordinal() < Rarity.LEGENDARY.ordinal() ? List.of() : perk("Frozen Perfection",
                                MenuIcons.line(MenuIcons.text("Gain ", ChatFormatting.GRAY), MenuIcons.text("+" + fmt(0.01 * lvl), ChatFormatting.GREEN), MenuIcons.text(" " + SkyblockIcons.PRISTINE + " Pristine", ChatFormatting.DARK_PURPLE), MenuIcons.text(" for every ", ChatFormatting.GRAY), MenuIcons.text("Frozen", ChatFormatting.AQUA)),
                                MenuIcons.line(MenuIcons.text("Corpse", ChatFormatting.AQUA), MenuIcons.text(" you've looted in the current", ChatFormatting.GRAY)),
                                MenuIcons.line(MenuIcons.text("Glacite Mineshaft", ChatFormatting.AQUA), MenuIcons.text(".", ChatFormatting.GRAY)))
                )
        ));

        // 8. Enderman (Combat, Common - Mythic)
        register(new PetType(
                "ENDERMAN",
                "Enderman",
                SkillType.COMBAT,
                "Combat Pet",
                100,
                List.of(Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE, Rarity.EPIC, Rarity.LEGENDARY, Rarity.MYTHIC),
                MenuIcons.TEX_PET_ENDERMAN,
                (rarity, level) -> StatBlock.builder()
                        .add(Stat.CRIT_DAMAGE, 0.75 * level)
                        .build(),
                List.of(
                        (r, lvl) -> {
                            double mult = switch (r) {
                                case COMMON -> 0.1;
                                case UNCOMMON, RARE -> 0.2;
                                default -> 0.3;
                            };
                            return perk("Enderian",
                                    MenuIcons.line(MenuIcons.text("Take ", ChatFormatting.GRAY), MenuIcons.text(fmt(mult * lvl) + "%", ChatFormatting.GREEN), MenuIcons.text(" less damage from ", ChatFormatting.GRAY), MenuIcons.text(SkyblockIcons.ENDER + " Ender", ChatFormatting.DARK_PURPLE)),
                                    MenuIcons.plain("mobs.", ChatFormatting.GRAY));
                        },
                        (r, lvl) -> {
                            if (r.ordinal() < Rarity.RARE.ordinal()) return List.of();
                            double mult = r == Rarity.RARE ? 0.4 : 0.5;
                            return perk("Teleport Savvy",
                                    MenuIcons.plain("Buffs Transmission abilities, granting", ChatFormatting.GRAY),
                                    MenuIcons.line(MenuIcons.text(fmt(mult * lvl), ChatFormatting.GREEN), MenuIcons.text(" weapon damage for 5s on use.", ChatFormatting.GRAY)));
                        },
                        (r, lvl) -> r.ordinal() < Rarity.LEGENDARY.ordinal() ? List.of() : perk("Zealot Madness",
                                MenuIcons.plain("Increases your odds to find a", ChatFormatting.GRAY),
                                MenuIcons.line(MenuIcons.text("special Zealot by ", ChatFormatting.GRAY), MenuIcons.text(fmt(0.25 * lvl) + "%", ChatFormatting.GREEN), MenuIcons.text(".", ChatFormatting.GRAY))),
                        (r, lvl) -> r.ordinal() < Rarity.MYTHIC.ordinal() ? List.of() : perk("Enderman Slayer",
                                MenuIcons.line(MenuIcons.text("Gain ", ChatFormatting.GRAY), MenuIcons.text("+" + fmt(0.5 * lvl) + SkyblockIcons.WISDOM + " Combat Wisdom", ChatFormatting.DARK_AQUA), MenuIcons.text(" towards", ChatFormatting.GRAY)),
                                MenuIcons.plain("Endermen.", ChatFormatting.DARK_PURPLE))
                )
        ));

        // 9. Blaze (Combat, Common - Legendary)
        register(new PetType(
                "BLAZE",
                "Blaze",
                SkillType.COMBAT,
                "Combat Pet",
                100,
                List.of(Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE, Rarity.EPIC, Rarity.LEGENDARY),
                MenuIcons.TEX_PET_BLAZE,
                (rarity, level) -> StatBlock.builder()
                        .add(Stat.DEFENSE, 0.3 * level)
                        .add(Stat.INTELLIGENCE, 1.0 * level)
                        .build(),
                List.of(
                        (r, lvl) -> {
                            double mult = switch (r) {
                                case COMMON -> 0.05;
                                case UNCOMMON, RARE -> 0.07;
                                default -> 0.1;
                            };
                            return perk("Nether Embodiment",
                                    MenuIcons.line(MenuIcons.text("Increases ", ChatFormatting.GRAY), MenuIcons.text("Combat", ChatFormatting.RED), MenuIcons.text(" stats by ", ChatFormatting.GRAY), MenuIcons.text(fmt(mult * lvl) + "%", ChatFormatting.GREEN), MenuIcons.text(" while", ChatFormatting.GRAY)),
                                    MenuIcons.line(MenuIcons.text("on the ", ChatFormatting.GRAY), MenuIcons.text("Crimson Isle", ChatFormatting.RED), MenuIcons.text(".", ChatFormatting.GRAY)));
                        },
                        (r, lvl) -> r.ordinal() < Rarity.RARE.ordinal() ? List.of() : perk("Bling Armor",
                                MenuIcons.line(MenuIcons.text("Upgrades ", ChatFormatting.GRAY), MenuIcons.text("Blaze Armor", ChatFormatting.RED), MenuIcons.text(" stats and", ChatFormatting.GRAY)),
                                MenuIcons.line(MenuIcons.text("ability by ", ChatFormatting.GRAY), MenuIcons.text(fmt(0.4 * lvl) + "%", ChatFormatting.GREEN), MenuIcons.text(".", ChatFormatting.GRAY))),
                        (r, lvl) -> r.ordinal() < Rarity.LEGENDARY.ordinal() ? List.of() : perk("Fusion-Style Potato",
                                MenuIcons.plain("Double effects of hot potato books.", ChatFormatting.GRAY))
                )
        ));

        // 10. Subzero Wisp (Combat / Gabagool, Legendary)
        register(new PetType(
                "SUBZERO_WISP",
                "Subzero Wisp",
                SkillType.COMBAT,
                "Gabagool Pet, feed to gain XP",
                100,
                List.of(Rarity.LEGENDARY),
                MenuIcons.TEX_PET_SUBZERO_WISP,
                (rarity, level) -> StatBlock.builder()
                        .add(Stat.HEALTH, 6.0 * level)
                        .add(Stat.TRUE_DEFENSE, 0.35 * level)
                        .add(Stat.DAMAGE, 0.25 * level)
                        .add(Stat.INTELLIGENCE, 2.5 * level)
                        .build(),
                List.of(
                        (r, lvl) -> perk("Icehammer",
                                MenuIcons.line(MenuIcons.text("Lets you break fire pillars ", ChatFormatting.GRAY), MenuIcons.text("2x", ChatFormatting.GREEN)),
                                MenuIcons.line(MenuIcons.text("faster, healing you for ", ChatFormatting.GRAY), MenuIcons.text("50%", ChatFormatting.RED), MenuIcons.text(" of your", ChatFormatting.GRAY)),
                                MenuIcons.line(MenuIcons.text("max ", ChatFormatting.GRAY), MenuIcons.text(SkyblockIcons.HEALTH, ChatFormatting.RED), MenuIcons.text(" over ", ChatFormatting.GRAY), MenuIcons.text("3s", ChatFormatting.GREEN), MenuIcons.text(".", ChatFormatting.GRAY))),
                        (r, lvl) -> perk("Blaze Slayer",
                                MenuIcons.line(MenuIcons.text("Gain ", ChatFormatting.GRAY), MenuIcons.text("+" + fmt(0.5 * lvl) + SkyblockIcons.WISDOM + " Combat Wisdom", ChatFormatting.DARK_AQUA), MenuIcons.text(" towards", ChatFormatting.GRAY)),
                                MenuIcons.line(MenuIcons.text("Blazes", ChatFormatting.GOLD), MenuIcons.text(".", ChatFormatting.GRAY))),
                        (r, lvl) -> perk("Extinguish",
                                MenuIcons.plain("While in combat on the Crimson Isle,", ChatFormatting.GRAY),
                                MenuIcons.line(MenuIcons.text("spawn a pool every ", ChatFormatting.GRAY), MenuIcons.text("8s", ChatFormatting.GREEN), MenuIcons.text(".", ChatFormatting.GRAY))),
                        (r, lvl) -> perk("Ephemeral Stability",
                                MenuIcons.line(MenuIcons.text("Regenerate mana ", ChatFormatting.GRAY), MenuIcons.text("40%", ChatFormatting.AQUA), MenuIcons.text(" faster.", ChatFormatting.GRAY)))
                )
        ));

        // 11. Parrot (Alchemy, Epic - Legendary)
        register(new PetType(
                "PARROT",
                "Parrot",
                SkillType.ALCHEMY,
                "Alchemy Pet",
                100,
                List.of(Rarity.EPIC, Rarity.LEGENDARY),
                MenuIcons.TEX_PET_PARROT,
                (rarity, level) -> StatBlock.builder()
                        .add(Stat.CRIT_DAMAGE, 0.1 * level)
                        .add(Stat.INTELLIGENCE, 1.0 * level)
                        .build(),
                List.of(
                        (r, lvl) -> perk("Flamboyant",
                                MenuIcons.line(MenuIcons.text("Adds ", ChatFormatting.GRAY), MenuIcons.text(fmt(0.2 * lvl), ChatFormatting.GREEN), MenuIcons.text(" levels to intimidation", ChatFormatting.GRAY)),
                                MenuIcons.plain("accessories", ChatFormatting.GRAY)),
                        (r, lvl) -> perk("Repeat",
                                MenuIcons.line(MenuIcons.text("Boosts potions duration by ", ChatFormatting.GRAY), MenuIcons.text(fmt(5.0 + 0.35 * lvl) + "%", ChatFormatting.GREEN), MenuIcons.text(".", ChatFormatting.GRAY))),
                        (r, lvl) -> r.ordinal() < Rarity.LEGENDARY.ordinal() ? List.of() : perk("Bird Discourse",
                                MenuIcons.line(MenuIcons.text("Gives ", ChatFormatting.GRAY), MenuIcons.text("+" + fmt(5.0 + 0.25 * lvl) + SkyblockIcons.STRENGTH + " Strength", ChatFormatting.RED), MenuIcons.text(" to players", ChatFormatting.GRAY)),
                                MenuIcons.line(MenuIcons.text("within ", ChatFormatting.GRAY), MenuIcons.text("20", ChatFormatting.GREEN), MenuIcons.text(" blocks", ChatFormatting.GRAY)),
                                MenuIcons.plain("Doesn't stack", ChatFormatting.DARK_GRAY)),
                        (r, lvl) -> r.ordinal() < Rarity.LEGENDARY.ordinal() ? List.of() : perk("Parrot Feather Infusion",
                                MenuIcons.plain("When summoned or in your Pets menu,", ChatFormatting.GRAY),
                                MenuIcons.line(MenuIcons.text("boost the duration of consumed ", ChatFormatting.GRAY), MenuIcons.text("God", ChatFormatting.RED)),
                                MenuIcons.line(MenuIcons.text("Potions ", ChatFormatting.RED), MenuIcons.text("and ", ChatFormatting.GRAY), MenuIcons.text("Mixins ", ChatFormatting.RED), MenuIcons.text("by ", ChatFormatting.GRAY), MenuIcons.text(fmt(0.2 * lvl) + "%", ChatFormatting.GREEN), MenuIcons.text(".", ChatFormatting.GRAY)))
                )
        ));
    }
}
