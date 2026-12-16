package catgirlclaude.slayersim.stats;

import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Individual Hypixel SkyBlock potion effects bundled into a {@code GOD_POTION_2}
 * (including Basic Brew enhancements such as KnockOff Cola, Decent Coffee, Tepid Green Tea,
 * Pulpous Orange Juice, Dctr. Paper, Tutti-Frutti Flavored Poison, Bitter Iced Tea, and
 * Viking's Tear).
 */
public enum SkyblockPotionEffect {
    STRENGTH(
            "strength",
            "Strength VIII",
            "Strength Effect",
            ChatFormatting.DARK_RED,
            0x932423,
            StatBlock.builder().add(Stat.STRENGTH, 78.75).build(),
            () -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Increases ", ChatFormatting.GRAY),
                            MenuIcons.text(SkyblockIcons.STRENGTH + " Strength", ChatFormatting.RED),
                            MenuIcons.text(" by ", ChatFormatting.GRAY),
                            MenuIcons.text("+78.75", ChatFormatting.GREEN),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            )
    ),
    CRITICAL(
            "critical",
            "Critical IV",
            "Critical Effect",
            ChatFormatting.DARK_RED,
            0x551A1A,
            StatBlock.builder().add(Stat.CRIT_CHANCE, 25.0).add(Stat.CRIT_DAMAGE, 40.0).build(),
            () -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Increases ", ChatFormatting.GRAY),
                            MenuIcons.text(SkyblockIcons.CRIT_CHANCE + " Crit Chance", ChatFormatting.BLUE),
                            MenuIcons.text(" by ", ChatFormatting.GRAY),
                            MenuIcons.text("25%", ChatFormatting.GREEN),
                            MenuIcons.text(" and", ChatFormatting.GRAY)
                    ),
                    MenuIcons.line(
                            MenuIcons.text(SkyblockIcons.CRIT_DAMAGE + " Crit Damage", ChatFormatting.BLUE),
                            MenuIcons.text(" by ", ChatFormatting.GRAY),
                            MenuIcons.text("40%", ChatFormatting.GREEN),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            )
    ),
    SPIRIT(
            "spirit",
            "Spirit IV",
            "Spirit Effect",
            ChatFormatting.AQUA,
            0xB8F2FF,
            StatBlock.builder().add(Stat.SPEED, 40.0).add(Stat.CRIT_DAMAGE, 40.0).build(),
            () -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Grants ", ChatFormatting.GRAY),
                            MenuIcons.text("+40", ChatFormatting.GREEN),
                            MenuIcons.text(" " + SkyblockIcons.SPEED + " Speed", ChatFormatting.WHITE),
                            MenuIcons.text(" and ", ChatFormatting.GRAY),
                            MenuIcons.text("+40%", ChatFormatting.GREEN),
                            MenuIcons.text(" " + SkyblockIcons.CRIT_DAMAGE, ChatFormatting.BLUE)
                    ),
                    MenuIcons.plain("Crit Damage.", ChatFormatting.BLUE)
            )
    ),
    SPEED(
            "speed",
            "Speed VIII",
            "Speed Effect",
            ChatFormatting.BLUE,
            0x7CAFC6,
            StatBlock.builder().add(Stat.SPEED, 48.0).build(),
            () -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Grants ", ChatFormatting.GRAY),
                            MenuIcons.text("+48", ChatFormatting.GREEN),
                            MenuIcons.text(" " + SkyblockIcons.SPEED + " Speed", ChatFormatting.WHITE),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            )
    ),
    RABBIT(
            "rabbit",
            "Rabbit VI",
            "Rabbit Effect",
            ChatFormatting.GREEN,
            0x55FF55,
            StatBlock.builder().add(Stat.SPEED, 60.0).build(),
            () -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Grants Jump Boost III and ", ChatFormatting.GRAY),
                            MenuIcons.text("+60", ChatFormatting.GREEN),
                            MenuIcons.text(" " + SkyblockIcons.SPEED, ChatFormatting.WHITE)
                    ),
                    MenuIcons.plain("Speed.", ChatFormatting.WHITE)
            )
    ),
    JUMP_BOOST(
            "jump_boost",
            "Jump Boost IV",
            "Jump Boost Effect",
            ChatFormatting.AQUA,
            0x22FF4C,
            StatBlock.empty(),
            () -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Increases your jump height to ", ChatFormatting.GRAY),
                            MenuIcons.text("4.1", ChatFormatting.GREEN)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("blocks", ChatFormatting.GREEN),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            )
    ),
    ADRENALINE(
            "adrenaline",
            "Adrenaline VIII",
            "Adrenaline Effect",
            ChatFormatting.RED,
            0xFF5555,
            StatBlock.builder().add(Stat.SPEED, 40.0).build(),
            () -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Grants ", ChatFormatting.GRAY),
                            MenuIcons.text("+375", ChatFormatting.GREEN),
                            MenuIcons.text(" of absorption and ", ChatFormatting.GRAY),
                            MenuIcons.text("+40", ChatFormatting.GREEN)
                    ),
                    MenuIcons.line(
                            MenuIcons.text(SkyblockIcons.SPEED + " Speed", ChatFormatting.WHITE),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            )
    ),
    AGILITY(
            "agility",
            "Agility IV",
            "Agility Effect",
            ChatFormatting.DARK_PURPLE,
            0x9B59B6,
            StatBlock.builder().add(Stat.SPEED, 40.0).build(),
            () -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Grants ", ChatFormatting.GRAY),
                            MenuIcons.text("+40", ChatFormatting.GREEN),
                            MenuIcons.text(" " + SkyblockIcons.SPEED + " Speed", ChatFormatting.WHITE),
                            MenuIcons.text(" and increases", ChatFormatting.GRAY)
                    ),
                    MenuIcons.plain("the chance for mob attacks to miss", ChatFormatting.GRAY),
                    MenuIcons.line(
                            MenuIcons.text("by ", ChatFormatting.GRAY),
                            MenuIcons.text("40%", ChatFormatting.GREEN),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            )
    ),
    ABSORPTION(
            "absorption",
            "Absorption VIII",
            "Absorption Effect",
            ChatFormatting.GOLD,
            0xFFD700,
            StatBlock.empty(),
            () -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Grants ", ChatFormatting.GRAY),
                            MenuIcons.text("+375", ChatFormatting.GREEN),
                            MenuIcons.text(" of absorption.", ChatFormatting.GRAY)
                    )
            )
    ),
    RESISTANCE(
            "resistance",
            "Resistance VIII",
            "Resistance Effect",
            ChatFormatting.GREEN,
            0x55AA55,
            StatBlock.builder().add(Stat.DEFENSE, 66.0).build(),
            () -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Increases ", ChatFormatting.GRAY),
                            MenuIcons.text(SkyblockIcons.DEFENSE + " Defense", ChatFormatting.GREEN),
                            MenuIcons.text(" by ", ChatFormatting.GRAY),
                            MenuIcons.text("+66", ChatFormatting.GREEN),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            )
    ),
    TRUE_RESISTANCE(
            "true_resistance",
            "True Resistance IV",
            "True Resistance Effect",
            ChatFormatting.WHITE,
            0xE0E0E0,
            StatBlock.builder().add(Stat.TRUE_DEFENSE, 20.0).build(),
            () -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Gain ", ChatFormatting.GRAY),
                            MenuIcons.text("+20" + SkyblockIcons.TRUE_DEFENSE + " True Defense", ChatFormatting.WHITE),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            )
    ),
    REGENERATION(
            "regeneration",
            "Regeneration IX",
            "Regeneration Effect",
            ChatFormatting.DARK_RED,
            0xCD5CAB,
            StatBlock.builder().add(Stat.HEALTH_REGEN, 31.5).build(),
            () -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Grants ", ChatFormatting.GRAY),
                            MenuIcons.text("+31.5" + SkyblockIcons.HEALTH_REGEN + " Health Regen", ChatFormatting.RED),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            )
    ),
    ARCHERY(
            "archery",
            "Archery IV",
            "Archery Effect",
            ChatFormatting.AQUA,
            0x55FFFF,
            StatBlock.empty(),
            () -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Increases bow damage by ", ChatFormatting.GRAY),
                            MenuIcons.text("80%", ChatFormatting.GREEN),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            )
    ),
    DODGE(
            "dodge",
            "Dodge IV",
            "Dodge Effect",
            ChatFormatting.BLUE,
            0x3498DB,
            StatBlock.empty(),
            () -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Mob attacks have a ", ChatFormatting.GRAY),
                            MenuIcons.text("40%", ChatFormatting.GREEN),
                            MenuIcons.text(" chance to", ChatFormatting.GRAY)
                    ),
                    MenuIcons.plain("miss.", ChatFormatting.GRAY)
            )
    ),
    BURNING(
            "burning",
            "Burning IV",
            "Burning Effect",
            ChatFormatting.GOLD,
            0xFF7700,
            StatBlock.empty(),
            () -> List.of(
                    MenuIcons.plain("Increases the duration of fire", ChatFormatting.GRAY),
                    MenuIcons.line(
                            MenuIcons.text("damage that you inflict on enemies by ", ChatFormatting.GRAY),
                            MenuIcons.text("20%", ChatFormatting.GREEN),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            )
    ),
    MANA(
            "mana",
            "Mana VIII",
            "Mana Effect",
            ChatFormatting.BLUE,
            0x3B82F6,
            StatBlock.empty(),
            () -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Grants ", ChatFormatting.GRAY),
                            MenuIcons.text("+9.6 " + SkyblockIcons.INTELLIGENCE + " Mana", ChatFormatting.AQUA),
                            MenuIcons.text(" per second.", ChatFormatting.GRAY)
                    )
            )
    ),
    HASTE(
            "haste",
            "Haste IV",
            "Haste Effect",
            ChatFormatting.YELLOW,
            0xD9C043,
            StatBlock.builder().add(Stat.MINING_SPEED, 200.0).build(),
            () -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Grants ", ChatFormatting.GRAY),
                            MenuIcons.text("+200", ChatFormatting.GREEN),
                            MenuIcons.text(" " + SkyblockIcons.MINING_SPEED + " Mining Speed", ChatFormatting.GOLD),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            )
    ),
    SPELUNKER(
            "spelunker",
            "Spelunker V",
            "Spelunker Effect",
            ChatFormatting.AQUA,
            0x38BDF8,
            StatBlock.builder().add(Stat.MINING_FORTUNE, 25.0).build(),
            () -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Grants ", ChatFormatting.GRAY),
                            MenuIcons.text("+25", ChatFormatting.GREEN),
                            MenuIcons.text(" " + SkyblockIcons.MINING_FORTUNE + " Mining Fortune", ChatFormatting.GOLD),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            )
    ),
    MAGIC_FIND(
            "magic_find",
            "Magic Find IV",
            "Magic Find Effect",
            ChatFormatting.AQUA,
            0x55FFFF,
            StatBlock.builder().add(Stat.MAGIC_FIND, 10.0).build(),
            () -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Grants ", ChatFormatting.GRAY),
                            MenuIcons.text("+10", ChatFormatting.GREEN),
                            MenuIcons.text(" " + SkyblockIcons.MAGIC_FIND + " Magic Find", ChatFormatting.AQUA),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            )
    ),
    PET_GROWTH(
            "pet_growth",
            "Pet Growth IV",
            "Pet Growth Effect",
            ChatFormatting.LIGHT_PURPLE,
            0xFF55FF,
            StatBlock.builder().add(Stat.PET_GROWTH, 10.0).build(),
            () -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Grants ", ChatFormatting.GRAY),
                            MenuIcons.text("+10", ChatFormatting.GREEN),
                            MenuIcons.text(" " + SkyblockIcons.PET_GROWTH + " Pet Growth", ChatFormatting.LIGHT_PURPLE),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            )
    ),
    EXPERIENCE(
            "experience",
            "Experience IV",
            "Experience Effect",
            ChatFormatting.BLUE,
            0x2563EB,
            StatBlock.builder().add(Stat.COMBAT_WISDOM, 10.0).build(),
            () -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Gain ", ChatFormatting.GRAY),
                            MenuIcons.text("40%", ChatFormatting.GREEN),
                            MenuIcons.text(" more experience orbs and ", ChatFormatting.GRAY),
                            MenuIcons.text("+10" + SkyblockIcons.WISDOM, ChatFormatting.DARK_AQUA)
                    ),
                    MenuIcons.plain("Combat Wisdom.", ChatFormatting.DARK_AQUA)
            )
    ),
    FIRE_RESISTANCE(
            "fire_resistance",
            "Fire Resistance I",
            "Fire Resistance Effect",
            ChatFormatting.RED,
            0xE49A3A,
            StatBlock.empty(),
            () -> List.of(
                    MenuIcons.plain("Grants immunity to fire and lava", ChatFormatting.GRAY),
                    MenuIcons.plain("damage.", ChatFormatting.GRAY)
            )
    ),
    NIGHT_VISION(
            "night_vision",
            "Night Vision I",
            "Night Vision Effect",
            ChatFormatting.DARK_PURPLE,
            0x1F1FA1,
            StatBlock.empty(),
            () -> List.of(
                    MenuIcons.plain("Grants greater visibility at night.", ChatFormatting.GRAY)
            )
    ),
    WATER_BREATHING(
            "water_breathing",
            "Water Breathing VI",
            "Water Breathing Effect",
            ChatFormatting.BLUE,
            0x2E5299,
            StatBlock.empty(),
            () -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Grants a ", ChatFormatting.GRAY),
                            MenuIcons.text("100%", ChatFormatting.GREEN),
                            MenuIcons.text(" chance of not taking", ChatFormatting.GRAY)
                    ),
                    MenuIcons.plain("drowning damage.", ChatFormatting.GRAY)
            )
    ),
    COMBAT_XP_BOOST(
            "combat_xp_boost",
            "Combat XP Boost III",
            "Combat XP Boost Effect",
            ChatFormatting.GREEN,
            0x22C55E,
            StatBlock.builder().add(Stat.COMBAT_WISDOM, 20.0).build(),
            () -> wisdomDescription("Combat Wisdom")
    ),
    FARMING_XP_BOOST(
            "farming_xp_boost",
            "Farming XP Boost III",
            "Farming XP Boost Effect",
            ChatFormatting.GREEN,
            0x4ADE80,
            StatBlock.builder().add(Stat.FARMING_WISDOM, 20.0).build(),
            () -> wisdomDescription("Farming Wisdom")
    ),
    FISHING_XP_BOOST(
            "fishing_xp_boost",
            "Fishing XP Boost III",
            "Fishing XP Boost Effect",
            ChatFormatting.GREEN,
            0x38BDF8,
            StatBlock.builder().add(Stat.FISHING_WISDOM, 20.0).build(),
            () -> wisdomDescription("Fishing Wisdom")
    ),
    FORAGING_XP_BOOST(
            "foraging_xp_boost",
            "Foraging XP Boost III",
            "Foraging XP Boost Effect",
            ChatFormatting.GREEN,
            0x16A34A,
            StatBlock.builder().add(Stat.FORAGING_WISDOM, 20.0).build(),
            () -> wisdomDescription("Foraging Wisdom")
    ),
    MINING_XP_BOOST(
            "mining_xp_boost",
            "Mining XP Boost III",
            "Mining XP Boost Effect",
            ChatFormatting.GREEN,
            0xF59E0B,
            StatBlock.builder().add(Stat.MINING_WISDOM, 20.0).build(),
            () -> wisdomDescription("Mining Wisdom")
    ),
    ALCHEMY_XP_BOOST(
            "alchemy_xp_boost",
            "Alchemy XP Boost III",
            "Alchemy XP Boost Effect",
            ChatFormatting.GREEN,
            0xA855F7,
            StatBlock.builder().add(Stat.ALCHEMY_WISDOM, 20.0).build(),
            () -> wisdomDescription("Alchemy Wisdom")
    ),
    ENCHANTING_XP_BOOST(
            "enchanting_xp_boost",
            "Enchanting XP Boost III",
            "Enchanting XP Boost Effect",
            ChatFormatting.GREEN,
            0x6366F1,
            StatBlock.builder().add(Stat.ENCHANTING_WISDOM, 20.0).build(),
            () -> wisdomDescription("Enchanting Wisdom")
    );

    private static final Map<String, SkyblockPotionEffect> BY_ID;

    static {
        Map<String, SkyblockPotionEffect> map = new HashMap<>();
        for (SkyblockPotionEffect effect : values()) {
            map.put(effect.id, effect);
        }
        BY_ID = Collections.unmodifiableMap(map);
    }

    private final String id;
    private final String displayName;
    private final String statsBreakdownLabel;
    private final ChatFormatting nameColor;
    private final int potionColorRgb;
    private final StatBlock statBonuses;
    private final Supplier<List<Component>> descriptionSupplier;

    SkyblockPotionEffect(
            String id,
            String displayName,
            String statsBreakdownLabel,
            ChatFormatting nameColor,
            int potionColorRgb,
            StatBlock statBonuses,
            Supplier<List<Component>> descriptionSupplier
    ) {
        this.id = id;
        this.displayName = displayName;
        this.statsBreakdownLabel = statsBreakdownLabel;
        this.nameColor = nameColor;
        this.potionColorRgb = potionColorRgb;
        this.statBonuses = statBonuses;
        this.descriptionSupplier = descriptionSupplier;
    }

    private static List<Component> wisdomDescription(String wisdomName) {
        return List.of(
                MenuIcons.line(
                        MenuIcons.text("Grants ", ChatFormatting.GRAY),
                        MenuIcons.text("+20" + SkyblockIcons.WISDOM + " " + wisdomName, ChatFormatting.DARK_AQUA),
                        MenuIcons.text(".", ChatFormatting.GRAY)
                )
        );
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getStatsBreakdownLabel() {
        return statsBreakdownLabel;
    }

    public ChatFormatting getNameColor() {
        return nameColor;
    }

    public int getPotionColorRgb() {
        return potionColorRgb;
    }

    public StatBlock getStatBonuses() {
        return statBonuses;
    }

    public List<Component> getDescriptionLines() {
        return descriptionSupplier.get();
    }

    public String getStatsBreakdownTag() {
        return "POTION:" + id;
    }

    public static SkyblockPotionEffect fromId(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        return BY_ID.get(id.trim().toLowerCase(Locale.ROOT));
    }
}
