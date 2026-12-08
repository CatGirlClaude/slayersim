package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Hypixel SkyBlock item reforges keyed by {@code (Reforge, ItemCategory, Rarity)}.
 */
public enum Reforge {
    // Melee Weapons
    WITHERED("withered", "Withered", 30, ItemCategory::isMeleeWeapon,
            List.of(
                    MenuIcons.line(
                            MenuIcons.text("Grants ", ChatFormatting.GRAY),
                            MenuIcons.text("+1" + SkyblockIcons.STRENGTH + " Strength ", ChatFormatting.RED),
                            MenuIcons.text("per ", ChatFormatting.GRAY),
                            MenuIcons.text("Catacombs", ChatFormatting.RED)
                    ),
                    MenuIcons.plain("skill level you have.", ChatFormatting.GRAY)
            ),
            table(
                    block(Stat.STRENGTH, 60),
                    block(Stat.STRENGTH, 75),
                    block(Stat.STRENGTH, 90),
                    block(Stat.STRENGTH, 110),
                    block(Stat.STRENGTH, 135),
                    block(Stat.STRENGTH, 170)
            )),

    FABLED("fabled", "Fabled", 22, ItemCategory::isMeleeWeapon,
            List.of(
                    MenuIcons.line(
                            MenuIcons.text(SkyblockIcons.CRIT_DAMAGE + " Crits ", ChatFormatting.BLUE),
                            MenuIcons.text("have a chance to deal up to", ChatFormatting.GRAY)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("+15% ", ChatFormatting.RED),
                            MenuIcons.text("more ", ChatFormatting.GRAY),
                            MenuIcons.text(SkyblockIcons.DAMAGE + " Damage", ChatFormatting.RED),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            ),
            table(
                    StatBlock.builder().set(Stat.STRENGTH, 30).set(Stat.CRIT_DAMAGE, 15).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 35).set(Stat.CRIT_DAMAGE, 20).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 40).set(Stat.CRIT_DAMAGE, 25).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 50).set(Stat.CRIT_DAMAGE, 32).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 60).set(Stat.CRIT_DAMAGE, 40).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 75).set(Stat.CRIT_DAMAGE, 50).build()
            )),

    HEROIC("heroic", "Heroic", 0, ItemCategory::isWeapon,
            List.of(),
            table(
                    StatBlock.builder().set(Stat.STRENGTH, 15).set(Stat.BONUS_ATTACK_SPEED, 1).set(Stat.INTELLIGENCE, 40).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 20).set(Stat.BONUS_ATTACK_SPEED, 2).set(Stat.INTELLIGENCE, 50).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 25).set(Stat.BONUS_ATTACK_SPEED, 2).set(Stat.INTELLIGENCE, 65).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 32).set(Stat.BONUS_ATTACK_SPEED, 3).set(Stat.INTELLIGENCE, 80).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 40).set(Stat.BONUS_ATTACK_SPEED, 5).set(Stat.INTELLIGENCE, 100).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 50).set(Stat.BONUS_ATTACK_SPEED, 7).set(Stat.INTELLIGENCE, 125).build()
            )),

    SPICY("spicy", "Spicy", 0, ItemCategory::isMeleeWeapon,
            List.of(),
            table(
                    StatBlock.builder().set(Stat.STRENGTH, 2).set(Stat.CRIT_CHANCE, 1).set(Stat.CRIT_DAMAGE, 25).set(Stat.BONUS_ATTACK_SPEED, 1).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 3).set(Stat.CRIT_CHANCE, 1).set(Stat.CRIT_DAMAGE, 35).set(Stat.BONUS_ATTACK_SPEED, 2).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 4).set(Stat.CRIT_CHANCE, 1).set(Stat.CRIT_DAMAGE, 45).set(Stat.BONUS_ATTACK_SPEED, 4).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 7).set(Stat.CRIT_CHANCE, 1).set(Stat.CRIT_DAMAGE, 60).set(Stat.BONUS_ATTACK_SPEED, 7).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 10).set(Stat.CRIT_CHANCE, 1).set(Stat.CRIT_DAMAGE, 80).set(Stat.BONUS_ATTACK_SPEED, 10).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 12).set(Stat.CRIT_CHANCE, 1).set(Stat.CRIT_DAMAGE, 100).set(Stat.BONUS_ATTACK_SPEED, 15).build()
            )),

    // Bows
    SPIRITUAL("spiritual", "Spiritual", 24, ItemCategory::isBow,
            List.of(
                    MenuIcons.line(
                            MenuIcons.text("Killing an enemy has a ", ChatFormatting.GRAY),
                            MenuIcons.text("10% ", ChatFormatting.GREEN),
                            MenuIcons.text("chance to", ChatFormatting.GRAY)
                    ),
                    MenuIcons.plain("spawn a Spirit Decoy while in " + SkyblockIcons.DUNGEON, ChatFormatting.GRAY),
                    MenuIcons.line(
                            MenuIcons.text("Dungeons", ChatFormatting.RED),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            ),
            table(
                    StatBlock.builder().set(Stat.STRENGTH, 4).set(Stat.CRIT_CHANCE, 7).set(Stat.CRIT_DAMAGE, 10).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 8).set(Stat.CRIT_CHANCE, 8).set(Stat.CRIT_DAMAGE, 15).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 14).set(Stat.CRIT_CHANCE, 9).set(Stat.CRIT_DAMAGE, 23).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 20).set(Stat.CRIT_CHANCE, 10).set(Stat.CRIT_DAMAGE, 37).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 28).set(Stat.CRIT_CHANCE, 12).set(Stat.CRIT_DAMAGE, 55).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 38).set(Stat.CRIT_CHANCE, 14).set(Stat.CRIT_DAMAGE, 75).build()
            )),

    PRECISE("precise", "Precise", 22, ItemCategory::isBow,
            List.of(
                    MenuIcons.line(
                            MenuIcons.text("Deal ", ChatFormatting.GRAY),
                            MenuIcons.text("+10% " + SkyblockIcons.DAMAGE + " Damage ", ChatFormatting.RED),
                            MenuIcons.text("when hitting a", ChatFormatting.GRAY)
                    ),
                    MenuIcons.plain("mob's head.", ChatFormatting.GRAY)
            ),
            table(
                    StatBlock.builder().set(Stat.STRENGTH, 3).set(Stat.CRIT_CHANCE, 8).set(Stat.CRIT_DAMAGE, 5).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 7).set(Stat.CRIT_CHANCE, 9).set(Stat.CRIT_DAMAGE, 10).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 12).set(Stat.CRIT_CHANCE, 10).set(Stat.CRIT_DAMAGE, 18).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 18).set(Stat.CRIT_CHANCE, 11).set(Stat.CRIT_DAMAGE, 32).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 25).set(Stat.CRIT_CHANCE, 13).set(Stat.CRIT_DAMAGE, 50).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 34).set(Stat.CRIT_CHANCE, 15).set(Stat.CRIT_DAMAGE, 70).build()
            )),

    RAPID("rapid", "Rapid", 0, ItemCategory::isBow,
            List.of(),
            table(
                    StatBlock.builder().set(Stat.STRENGTH, 2).set(Stat.CRIT_DAMAGE, 35).set(Stat.BONUS_ATTACK_SPEED, 1).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 3).set(Stat.CRIT_DAMAGE, 45).set(Stat.BONUS_ATTACK_SPEED, 2).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 4).set(Stat.CRIT_DAMAGE, 55).set(Stat.BONUS_ATTACK_SPEED, 2).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 7).set(Stat.CRIT_DAMAGE, 65).set(Stat.BONUS_ATTACK_SPEED, 3).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 10).set(Stat.CRIT_DAMAGE, 75).set(Stat.BONUS_ATTACK_SPEED, 4).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 12).set(Stat.CRIT_DAMAGE, 90).set(Stat.BONUS_ATTACK_SPEED, 5).build()
            )),

    HASTY("hasty", "Hasty", 0, ItemCategory::isBow,
            List.of(),
            table(
                    StatBlock.builder().set(Stat.STRENGTH, 3).set(Stat.CRIT_CHANCE, 20).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 5).set(Stat.CRIT_CHANCE, 25).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 7).set(Stat.CRIT_CHANCE, 30).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 10).set(Stat.CRIT_CHANCE, 40).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 15).set(Stat.CRIT_CHANCE, 50).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 20).set(Stat.CRIT_CHANCE, 55).build()
            )),

    UNREAL("unreal", "Unreal", 0, ItemCategory::isBow,
            List.of(),
            table(
                    StatBlock.builder().set(Stat.STRENGTH, 3).set(Stat.CRIT_CHANCE, 8).set(Stat.CRIT_DAMAGE, 5).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 7).set(Stat.CRIT_CHANCE, 9).set(Stat.CRIT_DAMAGE, 10).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 12).set(Stat.CRIT_CHANCE, 10).set(Stat.CRIT_DAMAGE, 18).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 18).set(Stat.CRIT_CHANCE, 11).set(Stat.CRIT_DAMAGE, 32).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 25).set(Stat.CRIT_CHANCE, 13).set(Stat.CRIT_DAMAGE, 50).build(),
                    StatBlock.builder().set(Stat.STRENGTH, 34).set(Stat.CRIT_CHANCE, 15).set(Stat.CRIT_DAMAGE, 70).build()
            )),

    // Armor
    ANCIENT("ancient", "Ancient", 30, ItemCategory::isArmor,
            List.of(
                    MenuIcons.line(
                            MenuIcons.text("Grants ", ChatFormatting.GRAY),
                            MenuIcons.text("+1" + SkyblockIcons.CRIT_DAMAGE + " Crit Damage ", ChatFormatting.BLUE),
                            MenuIcons.text("per", ChatFormatting.GRAY)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("Catacombs ", ChatFormatting.RED),
                            MenuIcons.text("skill level you have.", ChatFormatting.GRAY)
                    )
            ),
            table(
                    StatBlock.builder().set(Stat.HEALTH, 7).set(Stat.DEFENSE, 7).set(Stat.STRENGTH, 4).set(Stat.CRIT_CHANCE, 3).set(Stat.INTELLIGENCE, 6).build(),
                    StatBlock.builder().set(Stat.HEALTH, 10).set(Stat.DEFENSE, 10).set(Stat.STRENGTH, 6).set(Stat.CRIT_CHANCE, 4).set(Stat.INTELLIGENCE, 9).build(),
                    StatBlock.builder().set(Stat.HEALTH, 15).set(Stat.DEFENSE, 15).set(Stat.STRENGTH, 9).set(Stat.CRIT_CHANCE, 5).set(Stat.INTELLIGENCE, 13).build(),
                    StatBlock.builder().set(Stat.HEALTH, 20).set(Stat.DEFENSE, 20).set(Stat.STRENGTH, 12).set(Stat.CRIT_CHANCE, 6).set(Stat.INTELLIGENCE, 18).build(),
                    StatBlock.builder().set(Stat.HEALTH, 25).set(Stat.DEFENSE, 25).set(Stat.STRENGTH, 16).set(Stat.CRIT_CHANCE, 7).set(Stat.INTELLIGENCE, 24).build(),
                    StatBlock.builder().set(Stat.HEALTH, 30).set(Stat.DEFENSE, 30).set(Stat.STRENGTH, 20).set(Stat.CRIT_CHANCE, 8).set(Stat.INTELLIGENCE, 30).build()
            )),

    RENOWNED("renowned", "Renowned", 25, ItemCategory::isArmor,
            List.of(
                    MenuIcons.line(
                            MenuIcons.text("Increases all ", ChatFormatting.GRAY),
                            MenuIcons.text("Combat ", ChatFormatting.RED),
                            MenuIcons.text("Stats by ", ChatFormatting.GRAY),
                            MenuIcons.text("+1%", ChatFormatting.GREEN),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            ),
            table(
                    StatBlock.builder().set(Stat.HEALTH, 2).set(Stat.DEFENSE, 2).set(Stat.STRENGTH, 3).set(Stat.SPEED, 1).set(Stat.INTELLIGENCE, 3).set(Stat.CRIT_CHANCE, 2).set(Stat.CRIT_DAMAGE, 3).set(Stat.BONUS_ATTACK_SPEED, 1).build(),
                    StatBlock.builder().set(Stat.HEALTH, 3).set(Stat.DEFENSE, 3).set(Stat.STRENGTH, 4).set(Stat.SPEED, 1).set(Stat.INTELLIGENCE, 4).set(Stat.CRIT_CHANCE, 4).set(Stat.CRIT_DAMAGE, 4).set(Stat.BONUS_ATTACK_SPEED, 1).build(),
                    StatBlock.builder().set(Stat.HEALTH, 4).set(Stat.DEFENSE, 4).set(Stat.STRENGTH, 6).set(Stat.SPEED, 1).set(Stat.INTELLIGENCE, 6).set(Stat.CRIT_CHANCE, 6).set(Stat.CRIT_DAMAGE, 6).set(Stat.BONUS_ATTACK_SPEED, 2).build(),
                    StatBlock.builder().set(Stat.HEALTH, 6).set(Stat.DEFENSE, 6).set(Stat.STRENGTH, 8).set(Stat.SPEED, 1).set(Stat.INTELLIGENCE, 8).set(Stat.CRIT_CHANCE, 8).set(Stat.CRIT_DAMAGE, 8).set(Stat.BONUS_ATTACK_SPEED, 3).build(),
                    StatBlock.builder().set(Stat.HEALTH, 8).set(Stat.DEFENSE, 8).set(Stat.STRENGTH, 10).set(Stat.SPEED, 1).set(Stat.INTELLIGENCE, 10).set(Stat.CRIT_CHANCE, 10).set(Stat.CRIT_DAMAGE, 10).set(Stat.BONUS_ATTACK_SPEED, 4).build(),
                    StatBlock.builder().set(Stat.HEALTH, 10).set(Stat.DEFENSE, 10).set(Stat.STRENGTH, 12).set(Stat.SPEED, 1).set(Stat.INTELLIGENCE, 12).set(Stat.CRIT_CHANCE, 12).set(Stat.CRIT_DAMAGE, 12).set(Stat.BONUS_ATTACK_SPEED, 5).build()
            )),

    NECROTIC("necrotic", "Necrotic", 19, ItemCategory::isArmor,
            List.of(),
            table(
                    block(Stat.INTELLIGENCE, 30),
                    block(Stat.INTELLIGENCE, 60),
                    block(Stat.INTELLIGENCE, 90),
                    block(Stat.INTELLIGENCE, 120),
                    block(Stat.INTELLIGENCE, 150),
                    block(Stat.INTELLIGENCE, 200)
            )),

    LOVING("loving", "Loving", 21, cat -> cat == ItemCategory.CHESTPLATE,
            List.of(
                    MenuIcons.line(
                            MenuIcons.text("Grants ", ChatFormatting.GRAY),
                            MenuIcons.text("+5% " + SkyblockIcons.ABILITY_DAMAGE + " Ability Damage", ChatFormatting.RED),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            ),
            table(
                    StatBlock.builder().set(Stat.HEALTH, 4).set(Stat.DEFENSE, 4).set(Stat.INTELLIGENCE, 20).build(),
                    StatBlock.builder().set(Stat.HEALTH, 5).set(Stat.DEFENSE, 5).set(Stat.INTELLIGENCE, 40).build(),
                    StatBlock.builder().set(Stat.HEALTH, 6).set(Stat.DEFENSE, 6).set(Stat.INTELLIGENCE, 60).build(),
                    StatBlock.builder().set(Stat.HEALTH, 8).set(Stat.DEFENSE, 8).set(Stat.INTELLIGENCE, 80).build(),
                    StatBlock.builder().set(Stat.HEALTH, 10).set(Stat.DEFENSE, 10).set(Stat.INTELLIGENCE, 100).build(),
                    StatBlock.builder().set(Stat.HEALTH, 14).set(Stat.DEFENSE, 14).set(Stat.INTELLIGENCE, 120).build()
            )),

    // Equipment
    STRENGTHENED("strengthened", "Strengthened", 24, ItemCategory::isEquipment,
            List.of(),
            table(
                    StatBlock.builder().set(Stat.DEFENSE, 3).set(Stat.STRENGTH, 2).build(),
                    StatBlock.builder().set(Stat.DEFENSE, 4).set(Stat.STRENGTH, 3).build(),
                    StatBlock.builder().set(Stat.DEFENSE, 5).set(Stat.STRENGTH, 4).build(),
                    StatBlock.builder().set(Stat.DEFENSE, 6).set(Stat.STRENGTH, 5).build(),
                    StatBlock.builder().set(Stat.DEFENSE, 8).set(Stat.STRENGTH, 6).build(),
                    StatBlock.builder().set(Stat.DEFENSE, 10).set(Stat.STRENGTH, 7).build()
            )),

    WAXED("waxed", "Waxed", 24, ItemCategory::isEquipment,
            List.of(),
            table(
                    StatBlock.builder().set(Stat.HEALTH, 5).set(Stat.CRIT_CHANCE, 2).build(),
                    StatBlock.builder().set(Stat.HEALTH, 6).set(Stat.CRIT_CHANCE, 3).build(),
                    StatBlock.builder().set(Stat.HEALTH, 8).set(Stat.CRIT_CHANCE, 4).build(),
                    StatBlock.builder().set(Stat.HEALTH, 10).set(Stat.CRIT_CHANCE, 5).build(),
                    StatBlock.builder().set(Stat.HEALTH, 12).set(Stat.CRIT_CHANCE, 6).build(),
                    StatBlock.builder().set(Stat.HEALTH, 15).set(Stat.CRIT_CHANCE, 7).build()
            ));

    private final String id;
    private final String displayName;
    private final int requiredMiningLevel;
    private final Predicate<ItemCategory> applicablePredicate;
    private final List<Component> bonusLoreLines;
    private final Map<Rarity, StatBlock> statsByRarity;

    Reforge(
            String id,
            String displayName,
            int requiredMiningLevel,
            Predicate<ItemCategory> applicablePredicate,
            List<Component> bonusLoreLines,
            Map<Rarity, StatBlock> statsByRarity
    ) {
        this.id = id;
        this.displayName = displayName;
        this.requiredMiningLevel = requiredMiningLevel;
        this.applicablePredicate = applicablePredicate;
        this.bonusLoreLines = bonusLoreLines == null ? List.of() : List.copyOf(bonusLoreLines);
        this.statsByRarity = statsByRarity;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getRequiredMiningLevel() {
        return requiredMiningLevel;
    }

    /**
     * Mining Skill requirement enforced strictly when applying this reforge (e.g., via The Hex),
     * never when using an already-reforged item.
     */
    public ItemRequirement getApplyRequirement() {
        return requiredMiningLevel > 0 ? ItemRequirement.skill(SkillType.MINING, requiredMiningLevel) : null;
    }

    public boolean canBeAppliedBy(SkyblockProfile profile) {
        ItemRequirement req = getApplyRequirement();
        return req == null || req.isMet(profile);
    }

    public List<Component> getBonusLoreLines() {
        return bonusLoreLines;
    }

    public String getBonusDescription() {
        if (bonusLoreLines.isEmpty()) {
            return null;
        }
        return bonusLoreLines.stream()
                .map(Component::getString)
                .collect(Collectors.joining(" "));
    }

    public boolean isApplicableTo(ItemCategory category) {
        return category != null && applicablePredicate.test(category);
    }

    public StatBlock getStats(Rarity effectiveRarity) {
        if (effectiveRarity == null) {
            return StatBlock.empty();
        }
        Rarity lookup = effectiveRarity.ordinal() >= Rarity.MYTHIC.ordinal() ? Rarity.MYTHIC : effectiveRarity;
        return statsByRarity.getOrDefault(lookup, StatBlock.empty());
    }

    public static Reforge fromId(String id) {
        if (id == null || id.isEmpty()) {
            return null;
        }
        for (Reforge reforge : values()) {
            if (reforge.id.equalsIgnoreCase(id) || reforge.name().equalsIgnoreCase(id)) {
                return reforge;
            }
        }
        return null;
    }

    private static StatBlock block(Stat stat, double value) {
        return StatBlock.builder().set(stat, value).build();
    }

    private static Map<Rarity, StatBlock> table(
            StatBlock common,
            StatBlock uncommon,
            StatBlock rare,
            StatBlock epic,
            StatBlock legendary,
            StatBlock mythic
    ) {
        EnumMap<Rarity, StatBlock> map = new EnumMap<>(Rarity.class);
        map.put(Rarity.COMMON, common);
        map.put(Rarity.UNCOMMON, uncommon);
        map.put(Rarity.RARE, rare);
        map.put(Rarity.EPIC, epic);
        map.put(Rarity.LEGENDARY, legendary);
        map.put(Rarity.MYTHIC, mythic);
        return map;
    }
}
