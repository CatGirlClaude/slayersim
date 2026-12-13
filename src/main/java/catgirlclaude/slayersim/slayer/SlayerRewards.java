package catgirlclaude.slayersim.slayer;

import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.data.SlayerStorage;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Authoritative Hypixel SkyBlock Slayer level rewards, Global Combat Wisdom Buff,
 * and Slayer Bonus Rewards (LVL 6 Auto-Slayer &amp; LVL 7 4% cost reduction).
 */
public final class SlayerRewards {

    public record RecipeReward(String itemId, String displayName, ChatFormatting color, boolean pluralRecipes) {
    }

    public record LevelRewardDef(
            int level,
            String subtitle,
            Supplier<Item> iconSupplier,
            double healthBonus,
            double intelligenceBonus,
            double bossMagicFindBonus,
            double trackingBonus,
            int skyblockXp,
            String perkLine1,
            String perkLine2,
            List<RecipeReward> recipes
    ) {
        public Item icon() {
            return iconSupplier.get();
        }
    }

    private static final List<LevelRewardDef> ENDERMAN_REWARDS = List.of(
            new LevelRewardDef(1, "Noob", () -> Items.BLAZE_ROD, 1.0, 0.0, 1.0, 0.0, 15, null, null,
                    List.of(new RecipeReward("VOIDWALKER_KATANA", "Voidwalker Katana", ChatFormatting.GREEN, false))),
            new LevelRewardDef(2, "Novice", () -> Items.PAPER, 0.0, 2.0, 1.0, 0.0, 25, null, null,
                    List.of(
                            new RecipeReward("NULL_OVOID", "Null Ovoid", ChatFormatting.BLUE, false),
                            new RecipeReward("SOULFLOW_PILE", "Soulflow Pile", ChatFormatting.GREEN, false),
                            new RecipeReward("LESSER_SOULFLOW_ENGINE", "Lesser Soulflow Engine", ChatFormatting.BLUE, false),
                            new RecipeReward("SOULFLOW", "Soulflow", ChatFormatting.BLUE, false)
                    )),
            new LevelRewardDef(3, "Skilled", () -> Items.LEATHER_BOOTS, 2.0, 0.0, 1.0, 0.0, 35, null, null,
                    List.of(
                            new RecipeReward("SOUL_ESOWARD", "Soul Esoward", ChatFormatting.BLUE, false),
                            new RecipeReward("VOIDEDGE_KATANA", "Voidedge Katana", ChatFormatting.BLUE, false),
                            new RecipeReward("FINAL_DESTINATION_HELMET", "Final Destination Helmet", ChatFormatting.GOLD, false),
                            new RecipeReward("FINAL_DESTINATION_CHESTPLATE", "Final Destination Chestplate", ChatFormatting.GOLD, false),
                            new RecipeReward("FINAL_DESTINATION_LEGGINGS", "Final Destination Leggings", ChatFormatting.GOLD, false),
                            new RecipeReward("FINAL_DESTINATION_BOOTS", "Final Destination Boots", ChatFormatting.GOLD, false)
                    )),
            new LevelRewardDef(4, "Destroyer", () -> Items.PLAYER_HEAD, 0.0, 2.0, 1.0, 0.0, 50, null, null,
                    List.of(
                            new RecipeReward("TRAVEL_SCROLL_VOID_SEPULTURE", "Travel Scroll to the Void Sepulture", ChatFormatting.DARK_PURPLE, false),
                            new RecipeReward("VOIDLING_GENERATOR_1", "Voidling Minion", ChatFormatting.BLUE, true)
                    )),
            new LevelRewardDef(5, "Bulldozer", () -> Items.BOOK, 3.0, 0.0, 1.0, 0.0, 75, null, null,
                    List.of(
                            new RecipeReward("JUJU_SHORTBOW", "Juju Shortbow", ChatFormatting.DARK_PURPLE, false),
                            new RecipeReward("SOULFLOW_BATTERY", "Soulflow Battery", ChatFormatting.BLUE, false),
                            new RecipeReward("SOULFLOW_ENGINE", "Soulflow Engine", ChatFormatting.DARK_PURPLE, false),
                            new RecipeReward("VORPAL_KATANA", "Vorpal Katana", ChatFormatting.DARK_PURPLE, false),
                            new RecipeReward("GLOOMLOCK_GRIMOIRE", "Gloomlock Grimoire", ChatFormatting.DARK_PURPLE, false)
                    )),
            new LevelRewardDef(6, "Savage", () -> Items.GOLDEN_HOE, 0.0, 5.0, 1.0, 0.0, 100, null, null,
                    List.of(
                            new RecipeReward("GYROKINETIC_WAND", "Gyrokinetic Wand", ChatFormatting.DARK_PURPLE, false),
                            new RecipeReward("ASPECT_OF_THE_VOID", "Aspect of the Void", ChatFormatting.DARK_PURPLE, false),
                            new RecipeReward("ATOMSPLIT_KATANA", "Atomsplit Katana", ChatFormatting.GOLD, false),
                            new RecipeReward("SINSEEKER_SCYTHE", "Sinseeker Scythe", ChatFormatting.DARK_PURPLE, false)
                    )),
            new LevelRewardDef(7, "Voidwracker", () -> Items.BOW, 4.0, 0.0, 1.0, 0.0, 125, null, null,
                    List.of(
                            new RecipeReward("SOULFLOW_SUPERCELL", "Soulflow Supercell", ChatFormatting.DARK_PURPLE, false),
                            new RecipeReward("ETHERWARP_CONDUIT", "Etherwarp Conduit", ChatFormatting.DARK_PURPLE, false),
                            new RecipeReward("ENDER_RELIC", "Ender Relic", ChatFormatting.GOLD, false),
                            new RecipeReward("TERMINATOR", "Terminator", ChatFormatting.GOLD, false)
                    )),
            new LevelRewardDef(8, "Tall Purple Hater", () -> Items.CHEST, 0.0, 4.0, 1.0, 0.0, 150,
                    "+15% chance to find RNGesus enchants", "in Superpairs", List.of()),
            new LevelRewardDef(9, "Definition of End", () -> Items.CHEST, 5.0, 0.0, 2.0, 5.0, 150,
                    null, null, List.of())
    );

    private SlayerRewards() {
    }

    public static List<LevelRewardDef> getLevelRewards(SlayerType type) {
        if (type == SlayerType.ENDERMAN) {
            return ENDERMAN_REWARDS;
        }
        return List.of();
    }

    public static LevelRewardDef getLevelReward(SlayerType type, int level) {
        for (LevelRewardDef def : getLevelRewards(type)) {
            if (def.level() == level) {
                return def;
            }
        }
        return null;
    }

    /**
     * Computes permanent passive stats (Health, Intelligence, Tracking) granted by all Slayer levels.
     */
    public static StatBlock computePermanentSlayerStats(SkyblockProfile profile) {
        if (profile == null) {
            return StatBlock.empty();
        }
        StatBlock.Builder builder = StatBlock.builder();
        for (SlayerType type : SlayerType.values()) {
            builder.addAll(computePermanentSlayerStats(profile, type));
        }
        return builder.build();
    }

    /**
     * Computes permanent passive stats granted by a single {@link SlayerType}.
     */
    public static StatBlock computePermanentSlayerStats(SkyblockProfile profile, SlayerType type) {
        if (profile == null || type == null) {
            return StatBlock.empty();
        }
        List<LevelRewardDef> rewards = getLevelRewards(type);
        if (rewards.isEmpty()) {
            return StatBlock.empty();
        }
        StatBlock.Builder builder = StatBlock.builder();
        int lvl = profile.getSlayerLevel(type);
        for (LevelRewardDef def : rewards) {
            if (def.level() <= lvl) {
                builder.add(Stat.HEALTH, def.healthBonus());
                builder.add(Stat.INTELLIGENCE, def.intelligenceBonus());
                builder.add(Stat.TRACKING, def.trackingBonus());
            }
        }
        return builder.build();
    }

    /**
     * Returns boss-specific bonus Magic Find (e.g. +1..+10 on Voidgloom Seraph from Enderman Slayer 1..9).
     */
    public static double getBossMagicFindBonus(SlayerType type, int slayerLevel) {
        if (type == null || slayerLevel <= 0) {
            return 0.0;
        }
        double total = 0.0;
        for (LevelRewardDef def : getLevelRewards(type)) {
            if (def.level() <= slayerLevel) {
                total += def.bossMagicFindBonus();
            }
        }
        return total;
    }

    /**
     * Global Combat Wisdom Buff per boss based on highest slain tier:
     * Tier I..III grant +1 each; Tier IV &amp; V grant +2 each (cumulative: 0, 1, 2, 3, 5, 7).
     */
    public static int combatWisdomForHighestTier(int highestTier) {
        return switch (Math.clamp(highestTier, 0, 5)) {
            case 1 -> 1;
            case 2 -> 2;
            case 3 -> 3;
            case 4 -> 5;
            case 5 -> 7;
            default -> 0;
        };
    }

    public static int computeGlobalCombatWisdom(SlayerStorage storage) {
        if (storage == null) {
            return 0;
        }
        int total = 0;
        for (SlayerType type : SlayerType.values()) {
            total += combatWisdomForHighestTier(storage.getHighestSlainTier(type));
        }
        return total;
    }

    public static boolean hasSlayerBonusLvl6(SkyblockProfile profile) {
        return profile != null
                && profile.getSlayerLevel(SlayerType.ZOMBIE) >= 6
                && profile.getSlayerLevel(SlayerType.SPIDER) >= 6
                && profile.getSlayerLevel(SlayerType.WOLF) >= 6;
    }

    public static boolean hasSlayerBonusLvl7(SkyblockProfile profile) {
        return profile != null
                && profile.getSlayerLevel(SlayerType.ZOMBIE) >= 7
                && profile.getSlayerLevel(SlayerType.SPIDER) >= 7
                && profile.getSlayerLevel(SlayerType.WOLF) >= 7;
    }

    public static boolean isAutoSlayerUnlocked(SkyblockProfile profile) {
        return profile != null && (profile.isSandboxMode() || hasSlayerBonusLvl6(profile));
    }

    public static List<Component> buildRewardLines(SlayerType type, LevelRewardDef def, String indent) {
        List<Component> out = new ArrayList<>();
        String pad = indent == null ? "" : indent;
        if (def.healthBonus() > 0.0) {
            out.add(MenuIcons.plain(pad + "+" + formatInt(def.healthBonus()) + SkyblockIcons.HEALTH + " Health", ChatFormatting.RED));
        }
        if (def.intelligenceBonus() > 0.0) {
            out.add(MenuIcons.plain(pad + "+" + formatInt(def.intelligenceBonus()) + SkyblockIcons.INTELLIGENCE + " Intelligence", ChatFormatting.AQUA));
        }
        if (def.trackingBonus() > 0.0) {
            out.add(MenuIcons.plain(pad + "+" + formatInt(def.trackingBonus()) + SkyblockIcons.TRACKING + " Tracking", ChatFormatting.LIGHT_PURPLE));
        }
        if (def.bossMagicFindBonus() > 0.0) {
            out.add(MenuIcons.line(
                    MenuIcons.text(pad + "+" + formatInt(def.bossMagicFindBonus()) + SkyblockIcons.MAGIC_FIND + " Magic Find", ChatFormatting.AQUA),
                    MenuIcons.text(" on ", ChatFormatting.GRAY),
                    MenuIcons.text(type.getBossName(), ChatFormatting.DARK_PURPLE)
            ));
        }
        for (RecipeReward recipe : def.recipes()) {
            String suffix = recipe.pluralRecipes() ? " Recipes" : " Recipe";
            if ("SINSEEKER_SCYTHE".equals(recipe.itemId())) {
                out.add(MenuIcons.line(
                        MenuIcons.text(pad + "Sin", ChatFormatting.DARK_RED),
                        MenuIcons.text("seeker Scythe ", ChatFormatting.DARK_PURPLE),
                        MenuIcons.text("Recipe", ChatFormatting.GRAY)
                ));
            } else {
                out.add(MenuIcons.line(
                        MenuIcons.text(pad + recipe.displayName() + " ", recipe.color()),
                        MenuIcons.text(suffix.trim(), ChatFormatting.GRAY)
                ));
            }
        }
        if (def.perkLine1() != null) {
            out.add(MenuIcons.line(
                    MenuIcons.text(pad + "Perk: ", ChatFormatting.DARK_PURPLE),
                    MenuIcons.text(def.perkLine1(), ChatFormatting.LIGHT_PURPLE)
            ));
            if (def.perkLine2() != null) {
                out.add(MenuIcons.plain(pad + def.perkLine2(), ChatFormatting.LIGHT_PURPLE));
            }
        }
        if (def.skyblockXp() > 0) {
            out.add(MenuIcons.line(
                    MenuIcons.text(pad + "+", ChatFormatting.DARK_GRAY),
                    MenuIcons.text(def.skyblockXp() + " SkyBlock XP", ChatFormatting.AQUA)
            ));
        }
        return out;
    }

    private static String formatInt(double v) {
        return Long.toString(Math.round(v));
    }
}
