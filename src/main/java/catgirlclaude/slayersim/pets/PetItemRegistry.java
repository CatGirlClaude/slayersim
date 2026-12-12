package catgirlclaude.slayersim.pets;

import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Registry of all SkyBlock {@link PetItemType} definitions (including 0.28 Pet Growth boosts,
 * Hephaestus items, Remedies, Quick Claw, Bejeweled Collar, Shelmet, Plushie, and Tier Boost).
 */
public final class PetItemRegistry {

    private static final Map<String, PetItemType> ITEMS = new LinkedHashMap<>();

    static {
        registerAll();
    }

    private PetItemRegistry() {
    }

    private static void register(PetItemType type) {
        ITEMS.put(type.id().toUpperCase(Locale.ROOT), type);
    }

    public static PetItemType get(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        return ITEMS.get(id.trim().toUpperCase(Locale.ROOT));
    }

    public static Collection<PetItemType> all() {
        return Collections.unmodifiableCollection(ITEMS.values());
    }

    private static Component growthLine(double amount, String skillNameOrNull) {
        String val = MenuIcons.formatStatNumber(amount);
        if (skillNameOrNull == null) {
            return MenuIcons.line(
                    MenuIcons.text("Grants ", ChatFormatting.GRAY),
                    MenuIcons.text("+" + val + SkyblockIcons.PET_GROWTH + " Pet Growth", ChatFormatting.LIGHT_PURPLE),
                    MenuIcons.text(".", ChatFormatting.GRAY)
            );
        }
        return MenuIcons.line(
                MenuIcons.text("Grants ", ChatFormatting.GRAY),
                MenuIcons.text("+" + val + SkyblockIcons.PET_GROWTH + " Pet Growth", ChatFormatting.LIGHT_PURPLE),
                MenuIcons.text(" for ", ChatFormatting.GRAY),
                MenuIcons.text(skillNameOrNull, ChatFormatting.GREEN),
                MenuIcons.text(".", ChatFormatting.GRAY)
        );
    }

    private static void registerAll() {
        // 0.28 Pet Growth Items
        register(PetItemType.builder("HEPHAESTUS_URN", "Hephaestus Urn", Rarity.LEGENDARY, Items.PLAYER_HEAD)
                .skull("455f8bb5782498a84f4be9071b92726bac9a55df73426a1b9afc591e47c981ef")
                .flatStats(StatBlock.builder().add(Stat.PET_GROWTH, 60.0).build())
                .effectLore(List.of(growthLine(60, null)))
                .build());

        register(PetItemType.builder("CRETAN_URN", "Cretan Urn", Rarity.EPIC, Items.PLAYER_HEAD)
                .skull("895df42056d79602a6915fec6ef804bbe57b450a0a484ce9997403d0c904d356")
                .flatStats(StatBlock.builder().add(Stat.PET_GROWTH, 30.0).build())
                .effectLore(List.of(growthLine(30, null)))
                .build());

        register(PetItemType.builder("PET_ITEM_ALL_SKILLS_BOOST_COMMON", "All Skills Exp Boost", Rarity.COMMON, Items.DIAMOND)
                .glint()
                .flatStats(StatBlock.builder().add(Stat.PET_GROWTH, 10.0).build())
                .effectLore(List.of(growthLine(10, null)))
                .build());

        register(PetItemType.builder("PET_ITEM_ALL_SKILLS_SUPER_BOOST", "All Skills Exp Super-Boost", Rarity.RARE, Items.DIAMOND)
                .glint()
                .flatStats(StatBlock.builder().add(Stat.PET_GROWTH, 20.0).build())
                .effectLore(List.of(growthLine(20, null)))
                .build());

        // Skill-specific 0.28 Growth Boosts (Combat & Mining)
        register(PetItemType.builder("PET_ITEM_COMBAT_SKILL_BOOST_COMMON", "Common Combat Growth Boost", Rarity.COMMON, Items.IRON_SWORD)
                .glint()
                .skillGrowth(SkillType.COMBAT, 15.0)
                .effectLore(List.of(growthLine(15, "Combat")))
                .build());

        register(PetItemType.builder("PET_ITEM_COMBAT_SKILL_BOOST_UNCOMMON", "Uncommon Combat Growth Boost", Rarity.UNCOMMON, Items.IRON_SWORD)
                .glint()
                .skillGrowth(SkillType.COMBAT, 30.0)
                .effectLore(List.of(growthLine(30, "Combat")))
                .build());

        register(PetItemType.builder("PET_ITEM_COMBAT_SKILL_BOOST_RARE", "Rare Combat Growth Boost", Rarity.RARE, Items.IRON_SWORD)
                .glint()
                .skillGrowth(SkillType.COMBAT, 45.0)
                .effectLore(List.of(growthLine(45, "Combat")))
                .build());

        register(PetItemType.builder("PET_ITEM_COMBAT_SKILL_BOOST_EPIC", "Epic Combat Growth Boost", Rarity.EPIC, Items.IRON_SWORD)
                .glint()
                .skillGrowth(SkillType.COMBAT, 60.0)
                .effectLore(List.of(growthLine(60, "Combat")))
                .build());

        register(PetItemType.builder("PET_ITEM_MINING_SKILL_BOOST_COMMON", "Common Mining Growth Boost", Rarity.COMMON, Items.IRON_PICKAXE)
                .glint()
                .skillGrowth(SkillType.MINING, 15.0)
                .effectLore(List.of(growthLine(15, "Mining")))
                .build());

        register(PetItemType.builder("PET_ITEM_MINING_SKILL_BOOST_UNCOMMON", "Uncommon Mining Growth Boost", Rarity.UNCOMMON, Items.IRON_PICKAXE)
                .glint()
                .skillGrowth(SkillType.MINING, 30.0)
                .effectLore(List.of(growthLine(30, "Mining")))
                .build());

        register(PetItemType.builder("PET_ITEM_MINING_SKILL_BOOST_RARE", "Rare Mining Growth Boost", Rarity.RARE, Items.IRON_PICKAXE)
                .glint()
                .skillGrowth(SkillType.MINING, 45.0)
                .effectLore(List.of(growthLine(45, "Mining")))
                .build());

        register(PetItemType.builder("PET_ITEM_MINING_SKILL_BOOST_EPIC", "Epic Mining Growth Boost", Rarity.EPIC, Items.IRON_PICKAXE)
                .glint()
                .skillGrowth(SkillType.MINING, 60.0)
                .effectLore(List.of(growthLine(60, "Mining")))
                .build());

        // Stat Multipliers & Combat / Mining Pet Items
        register(PetItemType.builder("HEPHAESTUS_RELIC", "Hephaestus Relic", Rarity.LEGENDARY, Items.PLAYER_HEAD)
                .skull("769cd5350a65e7b289027058d2ffd9d82fdaf88408c82d4dbd5b5b5d3262a320")
                .allStatsPercent(50.0)
                .effectLore(List.of(MenuIcons.line(
                        MenuIcons.text("Increases all pet stats by ", ChatFormatting.GRAY),
                        MenuIcons.text("50%", ChatFormatting.GREEN),
                        MenuIcons.text(".", ChatFormatting.GRAY))))
                .build());

        register(PetItemType.builder("MINOS_RELIC", "Minos Relic", Rarity.EPIC, Items.PLAYER_HEAD)
                .skull("40b4648cbd817c7b5fc654c9c054e360d81bbfe1a00f214657a174e3e0d07d21")
                .allStatsPercent(33.3)
                .effectLore(List.of(MenuIcons.line(
                        MenuIcons.text("Increases all pet stats by ", ChatFormatting.GRAY),
                        MenuIcons.text("33.3%", ChatFormatting.GREEN),
                        MenuIcons.text(".", ChatFormatting.GRAY))))
                .build());

        register(PetItemType.builder("ANTIQUE_REMEDIES", "Antique Remedies", Rarity.EPIC, Items.POPPY)
                .glint()
                .strengthPercent(80.0)
                .effectLore(List.of(MenuIcons.line(
                        MenuIcons.text("Increases the pet's ", ChatFormatting.GRAY),
                        MenuIcons.text(SkyblockIcons.STRENGTH + " Strength", ChatFormatting.RED),
                        MenuIcons.text(" by ", ChatFormatting.GRAY),
                        MenuIcons.text("80%", ChatFormatting.GREEN),
                        MenuIcons.text(".", ChatFormatting.GRAY))))
                .build());

        register(PetItemType.builder("HEPHAESTUS_REMEDIES", "Hephaestus Remedies", Rarity.LEGENDARY, Items.PLAYER_HEAD)
                .skull("e0c0f2fe2cc8e729881fa824cd95f1b2c14bd4b1a1eb9e94fe4ddc6d4d34aeb5")
                .strengthPercent(100.0)
                .effectLore(List.of(MenuIcons.line(
                        MenuIcons.text("Increases this pet's ", ChatFormatting.GRAY),
                        MenuIcons.text(SkyblockIcons.STRENGTH + " Strength", ChatFormatting.RED),
                        MenuIcons.text(" by ", ChatFormatting.GRAY),
                        MenuIcons.text("100%", ChatFormatting.GREEN),
                        MenuIcons.text(".", ChatFormatting.GRAY))))
                .build());

        register(PetItemType.builder("PET_ITEM_QUICK_CLAW", "Quick Claw", Rarity.LEGENDARY, Items.PLAYER_HEAD)
                .skull("6312a5a12ecb24d6852db388e6a34721cc67f522ccde7e824b9f75e95036ac93")
                .quickClaw(1.0)
                .effectLore(List.of(
                        MenuIcons.line(MenuIcons.text("Every 2 pet levels, you gain ", ChatFormatting.GRAY), MenuIcons.text("+1" + SkyblockIcons.MINING_SPEED, ChatFormatting.GOLD)),
                        MenuIcons.line(MenuIcons.text("Mining Speed", ChatFormatting.GOLD), MenuIcons.text(" and ", ChatFormatting.GRAY), MenuIcons.text("+1" + SkyblockIcons.MINING_FORTUNE + " Mining Fortune", ChatFormatting.GOLD), MenuIcons.text(".", ChatFormatting.GRAY))))
                .build());

        register(PetItemType.builder("BEJEWELED_COLLAR", "Bejeweled Collar", Rarity.RARE, Items.PLAYER_HEAD)
                .skull("9ca2fda0290626f337e96adbb570fc476d5403344fb39535aa7dacfe85d01640")
                .flatStats(StatBlock.builder().add(Stat.MINING_SPEED, 25.0).add(Stat.MINING_FORTUNE, 10.0).build())
                .effectLore(List.of(
                        MenuIcons.line(MenuIcons.text("Grants ", ChatFormatting.GRAY), MenuIcons.text("+25" + SkyblockIcons.MINING_SPEED + " Mining Speed", ChatFormatting.GOLD), MenuIcons.text(" and ", ChatFormatting.GRAY), MenuIcons.text("+10" + SkyblockIcons.MINING_FORTUNE, ChatFormatting.GOLD)),
                        MenuIcons.line(MenuIcons.text("Mining Fortune", ChatFormatting.GOLD), MenuIcons.text(".", ChatFormatting.GRAY))))
                .build());

        register(PetItemType.builder("DWARF_TURTLE_SHELMET", "Dwarf Turtle Shelmet", Rarity.RARE, Items.PLAYER_HEAD)
                .skull("bac1510610d50443fd97f34a6e94e21d0b93d5c7529f3d95c1816ce24a13dc84")
                .knockbackImmune()
                .effectLore(List.of(
                        MenuIcons.plain("Makes the pet's owner immune", ChatFormatting.GRAY),
                        MenuIcons.plain("to knockback.", ChatFormatting.GRAY)))
                .build());

        register(PetItemType.builder("HEPHAESTUS_SHELMET", "Hephaestus Shelmet", Rarity.LEGENDARY, Items.PLAYER_HEAD)
                .skull("ab192eca11e16e34d52d9fe69fa5169f1be3570af29d59ed789d7ea28069c9ae")
                .flatStats(StatBlock.builder().add(Stat.TRUE_DEFENSE, 20.0).build())
                .knockbackImmune()
                .effectLore(List.of(
                        MenuIcons.line(MenuIcons.text("Grants ", ChatFormatting.GRAY), MenuIcons.text("+20" + SkyblockIcons.TRUE_DEFENSE + " True Defense", ChatFormatting.WHITE), MenuIcons.text(" and", ChatFormatting.GRAY)),
                        MenuIcons.plain("makes the pet's owner immune to", ChatFormatting.GRAY),
                        MenuIcons.plain("knockback.", ChatFormatting.GRAY)))
                .build());

        register(PetItemType.builder("CROCHET_TIGER_PLUSHIE", "Crochet Tiger Plushie", Rarity.EPIC, Items.PLAYER_HEAD)
                .skull("f66fb4d9e6ae0c5e61ec6b9131e015fb89792852e195e96864662ba422ef26e2")
                .flatStats(StatBlock.builder().add(Stat.BONUS_ATTACK_SPEED, 35.0).build())
                .effectLore(List.of(MenuIcons.line(
                        MenuIcons.text("Grants ", ChatFormatting.GRAY),
                        MenuIcons.text("+35" + SkyblockIcons.ATTACK_SPEED + " Attack Speed", ChatFormatting.YELLOW),
                        MenuIcons.text(".", ChatFormatting.GRAY))))
                .build());

        register(PetItemType.builder("HEPHAESTUS_PLUSHIE", "Hephaestus Plushie", Rarity.LEGENDARY, Items.PLAYER_HEAD)
                .skull("2086a2d1f0c37eeee81fb1b6aff719976fa3028cbc765bfb4050623465c6c9ac")
                .flatStats(StatBlock.builder().add(Stat.BONUS_ATTACK_SPEED, 50.0).build())
                .effectLore(List.of(MenuIcons.line(
                        MenuIcons.text("Grants ", ChatFormatting.GRAY),
                        MenuIcons.text("+50" + SkyblockIcons.ATTACK_SPEED + " Attack Speed", ChatFormatting.YELLOW),
                        MenuIcons.text(".", ChatFormatting.GRAY))))
                .build());

        register(PetItemType.builder("PET_ITEM_TEXTBOOK", "Textbook", Rarity.LEGENDARY, Items.BOOK)
                .glint()
                .intelligencePercent(100.0)
                .effectLore(List.of(MenuIcons.line(
                        MenuIcons.text("Increases the pet's ", ChatFormatting.GRAY),
                        MenuIcons.text(SkyblockIcons.INTELLIGENCE + " Intelligence", ChatFormatting.AQUA),
                        MenuIcons.text(" by ", ChatFormatting.GRAY),
                        MenuIcons.text("100%", ChatFormatting.GREEN),
                        MenuIcons.text(".", ChatFormatting.GRAY))))
                .build());

        register(PetItemType.builder("PET_ITEM_IRON_CLAWS_COMMON", "Iron Claws", Rarity.COMMON, Items.IRON_INGOT)
                .glint()
                .critPercent(40.0)
                .effectLore(List.of(
                        MenuIcons.line(MenuIcons.text("Increases the pet's ", ChatFormatting.GRAY), MenuIcons.text(SkyblockIcons.CRIT_DAMAGE + " Crit Damage", ChatFormatting.BLUE)),
                        MenuIcons.line(MenuIcons.text("by ", ChatFormatting.GRAY), MenuIcons.text("40%", ChatFormatting.GREEN), MenuIcons.text(" and ", ChatFormatting.GRAY), MenuIcons.text(SkyblockIcons.CRIT_CHANCE + " Crit Chance", ChatFormatting.BLUE), MenuIcons.text(" by ", ChatFormatting.GRAY), MenuIcons.text("40%", ChatFormatting.GREEN), MenuIcons.text(".", ChatFormatting.GRAY))))
                .build());

        register(PetItemType.builder("PET_ITEM_SHARPENED_CLAWS_UNCOMMON", "Sharpened Claws", Rarity.UNCOMMON, Items.PRISMARINE_SHARD)
                .glint()
                .flatStats(StatBlock.builder().add(Stat.CRIT_DAMAGE, 15.0).build())
                .effectLore(List.of(MenuIcons.line(
                        MenuIcons.text("Grants ", ChatFormatting.GRAY),
                        MenuIcons.text("+15" + SkyblockIcons.CRIT_DAMAGE + " Crit Damage", ChatFormatting.BLUE),
                        MenuIcons.text(".", ChatFormatting.GRAY))))
                .build());

        register(PetItemType.builder("PET_ITEM_SPOOKY_CUPCAKE", "Spooky Cupcake", Rarity.UNCOMMON, Items.PLAYER_HEAD)
                .skull("497ad99d53aacce6b7a84d874e67b8c56fadedfdf6a2565c7626cefbfc30c351")
                .flatStats(StatBlock.builder().add(Stat.STRENGTH, 30.0).add(Stat.SPEED, 20.0).build())
                .effectLore(List.of(MenuIcons.line(
                        MenuIcons.text("Grants ", ChatFormatting.GRAY),
                        MenuIcons.text("+30" + SkyblockIcons.STRENGTH + " Strength", ChatFormatting.RED),
                        MenuIcons.text(" and ", ChatFormatting.GRAY),
                        MenuIcons.text("+20" + SkyblockIcons.SPEED + " Speed", ChatFormatting.WHITE),
                        MenuIcons.text(".", ChatFormatting.GRAY))))
                .build());

        register(PetItemType.builder("PET_ITEM_EXP_SHARE", "Exp Share", Rarity.EPIC, Items.DANDELION)
                .glint()
                .expShareBonus()
                .effectLore(List.of(
                        MenuIcons.plain("While equipped in an Exp Share slot", ChatFormatting.GRAY),
                        MenuIcons.line(MenuIcons.text("this pet gains ", ChatFormatting.GRAY), MenuIcons.text("+15%", ChatFormatting.GREEN), MenuIcons.text(" Exp Share rate.", ChatFormatting.GRAY))))
                .build());

        register(PetItemType.builder("PET_ITEM_TIER_BOOST", "Tier Boost", Rarity.LEGENDARY, Items.HOPPER)
                .glint()
                .tierBoost()
                .effectLore(List.of(MenuIcons.line(
                        MenuIcons.text("Boosts the ", ChatFormatting.GRAY),
                        MenuIcons.text("rarity", ChatFormatting.GREEN),
                        MenuIcons.text(" of your pet by 1 tier!", ChatFormatting.GRAY))))
                .build());

        register(PetItemType.builder("PET_ITEM_BUBBLEGUM", "Bubblegum", Rarity.RARE, Items.PLAYER_HEAD)
                .skull("d05584c5394eb90ff5fbd1b25909371258b1526e6a47f72455a3f84dd7603a8c")
                .doubleDeployableDuration()
                .effectLore(List.of(
                        MenuIcons.plain("Your pet fuses its power with placed", ChatFormatting.GRAY),
                        MenuIcons.line(MenuIcons.text("Deployables", ChatFormatting.BLUE), MenuIcons.text(" to give them ", ChatFormatting.GRAY), MenuIcons.text("2x", ChatFormatting.GREEN), MenuIcons.text(" duration.", ChatFormatting.GRAY))))
                .build());

        register(PetItemType.builder("PET_ITEM_LUCKY_CLOVER", "Lucky Clover", Rarity.EPIC, Items.LILY_PAD)
                .glint()
                .effectLore(List.of(MenuIcons.line(
                        MenuIcons.text("Grants ", ChatFormatting.GRAY),
                        MenuIcons.text("+7" + SkyblockIcons.OVERBLOOM + " Overbloom", ChatFormatting.YELLOW),
                        MenuIcons.text(".", ChatFormatting.GRAY))))
                .build());

        register(PetItemType.builder("HEPHAESTUS_SOUVENIR", "Hephaestus Souvenir", Rarity.LEGENDARY, Items.PLAYER_HEAD)
                .skull("912cb4bc82ce9fe06ec40e798d14ac2e954405b5f69cc6272e742ef31d008c10")
                .flatStats(StatBlock.builder().add(Stat.SEA_CREATURE_CHANCE, 10.0).build())
                .effectLore(List.of(MenuIcons.line(
                        MenuIcons.text("Grants ", ChatFormatting.GRAY),
                        MenuIcons.text("+10" + SkyblockIcons.SEA_CREATURE_CHANCE + " Sea Creature Chance", ChatFormatting.DARK_AQUA),
                        MenuIcons.text(".", ChatFormatting.GRAY))))
                .build());
    }
}
