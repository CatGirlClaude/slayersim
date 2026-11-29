package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.items.utility.ArrowSwapperItem;
import catgirlclaude.slayersim.stats.PowerStone;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Registers SkyBlock materials, Hex upgrade items, Arrow Swapper, and pre-texture-pack
 * Power Stones referenced across GUIs and shops (sourced from NotEnoughUpdates-REPO &amp; live GUIs).
 */
final class MentionedItems {

    // Verified pre-texture-pack-update Mojang skull hashes from NotEnoughUpdates-REPO
    private static final String TEX_MAGMA_URCHIN = "1d4041c0334f7b18fe97f7d4cc3826783266ca4e451b4f10a08006c5329854fb";
    private static final String TEX_LUXURIOUS_SPOOL = "94af5f3b50e2dea2687d292cc3a5e42c028b8626e638842fb4f78671debe276c";
    private static final String TEX_BEATING_HEART = "a338347c8a8456602f3bd9ae78ad383a7de6b569bb60bcf7f7b4345f0ef64045";
    private static final String TEX_SCORCHED_BOOKS = "46ee7e906686abd5ec192b079314c45f1fb8171d9e13caa4cf9f63afc2263fd5";
    private static final String TEX_ENDER_MONOCLE = "b8444224af2cd4a5d3909db772c7d0c95b1216c3ac019f4a0e7cdbb8f07f418f";
    private static final String TEX_FURBALL = "b548678e44f9f62d350c24a3e01907c0545bef66810590333e654bd931c187db";
    private static final String TEX_HAZMAT_ENDERMAN = "71e72890a79e500cf13a97d1374c5ac8a4f15a9e0d6885997fc6f2e3c11254c";
    private static final String TEX_DARK_ORB = "97c4036f80bf3609180c7c4a9568853fd815f154ad8438b92f3851019835b070";

    private static final List<Component> COLLECTION_ONLY = List.of(
            MenuIcons.plain("Collection Item", ChatFormatting.DARK_GRAY)
    );
    private static final List<Component> BREWING_AND_COLLECTION = List.of(
            MenuIcons.plain("Brewing Ingredient", ChatFormatting.DARK_GRAY),
            MenuIcons.plain("Collection Item", ChatFormatting.DARK_GRAY)
    );

    private MentionedItems() {
    }

    static void registerAll() {
        // Utility
        ItemRegistry.register(new ArrowSwapperItem());

        // Jax arrow crafting materials & upgrade families
        ore("IRON_INGOT", "Iron Ingot", Items.IRON_INGOT, Rarity.COMMON, false, COLLECTION_ONLY);
        ore("ENCHANTED_IRON", "Enchanted Iron Ingot", Items.IRON_INGOT, Rarity.UNCOMMON, true, COLLECTION_ONLY);
        ore("ENCHANTED_IRON_BLOCK", "Enchanted Iron Block", Items.IRON_BLOCK, Rarity.RARE, true, COLLECTION_ONLY);

        ore("GOLD_INGOT", "Gold Ingot", Items.GOLD_INGOT, Rarity.COMMON, false, BREWING_AND_COLLECTION);
        ore("ENCHANTED_GOLD", "Enchanted Gold Ingot", Items.GOLD_INGOT, Rarity.UNCOMMON, true, BREWING_AND_COLLECTION);
        ore("ENCHANTED_GOLD_BLOCK", "Enchanted Gold Block", Items.GOLD_BLOCK, Rarity.RARE, true, BREWING_AND_COLLECTION);

        ore("REDSTONE", "Redstone Dust", Items.REDSTONE, Rarity.COMMON, false, BREWING_AND_COLLECTION);
        ore("ENCHANTED_REDSTONE", "Enchanted Redstone Dust", Items.REDSTONE, Rarity.UNCOMMON, true, BREWING_AND_COLLECTION);
        ore("ENCHANTED_REDSTONE_BLOCK", "Enchanted Redstone Block", Items.REDSTONE_BLOCK, Rarity.RARE, true, BREWING_AND_COLLECTION);

        ore("EMERALD", "Emerald", Items.EMERALD, Rarity.COMMON, false, COLLECTION_ONLY);
        ore("ENCHANTED_EMERALD", "Enchanted Emerald", Items.EMERALD, Rarity.UNCOMMON, true, COLLECTION_ONLY);
        ore("ENCHANTED_EMERALD_BLOCK", "Enchanted Emerald Block", Items.EMERALD_BLOCK, Rarity.RARE, true, COLLECTION_ONLY);

        material("SLIME_BALL", "Slimeball", Items.SLIME_BALL, Rarity.COMMON, false, "", BREWING_AND_COLLECTION);
        material("ENCHANTED_SLIME_BALL", "Enchanted Slimeball", Items.SLIME_BALL, Rarity.UNCOMMON, true, "", COLLECTION_ONLY);
        material("ENCHANTED_SLIME_BLOCK", "Enchanted Slime Block", Items.SLIME_BLOCK, Rarity.RARE, true, "", COLLECTION_ONLY);

        material("ICE", "Ice", Items.ICE, Rarity.COMMON, false, "BLOCK", COLLECTION_ONLY);
        material("ENCHANTED_ICE", "Enchanted Ice", Items.ICE, Rarity.UNCOMMON, true, "BLOCK", COLLECTION_ONLY);
        material("ENCHANTED_PACKED_ICE", "Enchanted Packed Ice", Items.PACKED_ICE, Rarity.RARE, true, "BLOCK", COLLECTION_ONLY);

        material("SAND", "Sand", Items.SAND, Rarity.COMMON, false, "BLOCK", COLLECTION_ONLY);
        material("ENCHANTED_SAND", "Enchanted Sand", Items.SAND, Rarity.UNCOMMON, true, "BLOCK", COLLECTION_ONLY);

        material("SULPHUR", "Gunpowder", Items.GUNPOWDER, Rarity.COMMON, false, "", BREWING_AND_COLLECTION);
        material("ENCHANTED_GUNPOWDER", "Enchanted Gunpowder", Items.GUNPOWDER, Rarity.UNCOMMON, true, "", BREWING_AND_COLLECTION);
        material("ENCHANTED_FIREWORK_ROCKET", "Enchanted Firework Rocket", Items.FIREWORK_ROCKET, Rarity.RARE, true, "", COLLECTION_ONLY);

        material("STRING", "String", Items.STRING, Rarity.COMMON, false, "", COLLECTION_ONLY);
        material("ENCHANTED_STRING", "Enchanted String", Items.STRING, Rarity.UNCOMMON, true, "", COLLECTION_ONLY);

        material("INK_SACK-2", "Cactus Green", Items.GREEN_DYE, Rarity.COMMON, false, "", List.of());
        material("ENCHANTED_CACTUS_GREEN", "Enchanted Cactus Green", Items.GREEN_DYE, Rarity.UNCOMMON, true, "", BREWING_AND_COLLECTION);
        material("ENCHANTED_CACTUS", "Enchanted Cactus", Items.CACTUS, Rarity.RARE, true, "", BREWING_AND_COLLECTION);

        material("WHEAT", "Wheat", Items.WHEAT, Rarity.COMMON, false, "", COLLECTION_ONLY);
        material("ENCHANTED_WHEAT", "Enchanted Wheat", Items.WHEAT, Rarity.UNCOMMON, true, "", COLLECTION_ONLY);
        material("ENCHANTED_HAY_BLOCK", "Enchanted Hay Bale", Items.HAY_BLOCK, Rarity.UNCOMMON, true, "", List.of(
                MenuIcons.plain("Legacy Item", ChatFormatting.DARK_GRAY),
                Component.empty(),
                MenuIcons.plain("This item is no longer used", ChatFormatting.GRAY),
                MenuIcons.plain("throughout the game, and can be", ChatFormatting.GRAY),
                MenuIcons.plain("exchanged in your Legacy Trades", ChatFormatting.GRAY),
                MenuIcons.plain("menu, accessed through", ChatFormatting.GRAY),
                MenuIcons.plain("/legacytrades.", ChatFormatting.GRAY),
                Component.empty(),
                MenuIcons.line(
                        MenuIcons.bold("* ", ChatFormatting.DARK_GRAY),
                        MenuIcons.text("Co-op Soulbound ", ChatFormatting.DARK_GRAY),
                        MenuIcons.bold("*", ChatFormatting.DARK_GRAY)
                )
        ));

        // Hex upgrade items
        ItemRegistry.register(new SimpleSkyblockItem(
                "HOT_POTATO_BOOK",
                "Hot Potato Book",
                Items.BOOK,
                Rarity.EPIC,
                ItemCategory.MISC,
                "",
                true,
                null,
                List.of(
                        MenuIcons.plain("Combinable in Anvil", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("When applied to armor, grants ", ChatFormatting.GRAY),
                                MenuIcons.text("+2" + SkyblockIcons.DEFENSE, ChatFormatting.GREEN)
                        ),
                        MenuIcons.line(
                                MenuIcons.text("Defense ", ChatFormatting.GREEN),
                                MenuIcons.text("and ", ChatFormatting.GRAY),
                                MenuIcons.text("+4" + SkyblockIcons.HEALTH + " Health", ChatFormatting.RED),
                                MenuIcons.text(".", ChatFormatting.GRAY)
                        ),
                        Component.empty(),
                        MenuIcons.plain("When applied to weapons, grants", ChatFormatting.GRAY),
                        MenuIcons.line(
                                MenuIcons.text("+2" + SkyblockIcons.STRENGTH + " Strength ", ChatFormatting.RED),
                                MenuIcons.text("and ", ChatFormatting.GRAY),
                                MenuIcons.text("+2" + SkyblockIcons.DAMAGE + " Damage", ChatFormatting.RED),
                                MenuIcons.text(".", ChatFormatting.GRAY)
                        ),
                        Component.empty(),
                        MenuIcons.plain("This can be applied to an item up to", ChatFormatting.GRAY),
                        MenuIcons.line(
                                MenuIcons.text("10 ", ChatFormatting.GREEN),
                                MenuIcons.text("times!", ChatFormatting.GRAY)
                        )
                ),
                true
        ));
        ItemRegistry.register(new SimpleSkyblockItem(
                "FUMING_POTATO_BOOK",
                "Fuming Potato Book",
                Items.BOOK,
                Rarity.EPIC,
                ItemCategory.MISC,
                "DUNGEON ITEM",
                true,
                null,
                List.of(
                        MenuIcons.plain("Combinable in Anvil", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("When applied to armor, grants ", ChatFormatting.GRAY),
                                MenuIcons.text("+2" + SkyblockIcons.DEFENSE, ChatFormatting.GREEN)
                        ),
                        MenuIcons.line(
                                MenuIcons.text("Defense ", ChatFormatting.GREEN),
                                MenuIcons.text("and ", ChatFormatting.GRAY),
                                MenuIcons.text("+4" + SkyblockIcons.HEALTH + " Health", ChatFormatting.RED),
                                MenuIcons.text(".", ChatFormatting.GRAY)
                        ),
                        Component.empty(),
                        MenuIcons.plain("When applied to weapons, grants", ChatFormatting.GRAY),
                        MenuIcons.line(
                                MenuIcons.text("+2" + SkyblockIcons.STRENGTH + " Strength ", ChatFormatting.RED),
                                MenuIcons.text("and ", ChatFormatting.GRAY),
                                MenuIcons.text("+2" + SkyblockIcons.DAMAGE + " Damage", ChatFormatting.RED),
                                MenuIcons.text(".", ChatFormatting.GRAY)
                        ),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("This book bypasses the ", ChatFormatting.GRAY),
                                MenuIcons.text("Hot Potato", ChatFormatting.DARK_PURPLE)
                        ),
                        MenuIcons.line(
                                MenuIcons.text("Book ", ChatFormatting.DARK_PURPLE),
                                MenuIcons.text("limit of ", ChatFormatting.GRAY),
                                MenuIcons.text("10", ChatFormatting.GREEN),
                                MenuIcons.text(", allowing you to", ChatFormatting.GRAY)
                        ),
                        MenuIcons.line(
                                MenuIcons.text("upgrade an item up to ", ChatFormatting.GRAY),
                                MenuIcons.text("15 ", ChatFormatting.GREEN),
                                MenuIcons.text("times!", ChatFormatting.GRAY)
                        )
                ),
                true
        ));
        ItemRegistry.register(new SimpleSkyblockItem(
                "THE_ART_OF_WAR",
                "The Art of War",
                Items.BOOK,
                Rarity.LEGENDARY,
                ItemCategory.MISC,
                "",
                false,
                null,
                List.of(
                        MenuIcons.plain("Combinable in Anvil", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("Grants ", ChatFormatting.GRAY),
                                MenuIcons.text("+5" + SkyblockIcons.STRENGTH + " Strength ", ChatFormatting.RED),
                                MenuIcons.text("when applied", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain("to a weapon. Can only be applied to", ChatFormatting.GRAY),
                        MenuIcons.plain("an item once.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("In the midst of chaos, there is also", ChatFormatting.DARK_GRAY),
                        MenuIcons.plain("opportunity.", ChatFormatting.DARK_GRAY),
                        MenuIcons.plain(" - Sun Tzu", ChatFormatting.DARK_GRAY)
                ),
                true
        ));
        ItemRegistry.register(new SimpleSkyblockItem(
                "RECOMBOBULATOR_3000",
                "Recombobulator 3000",
                Items.PLAYER_HEAD,
                Rarity.LEGENDARY,
                ItemCategory.MISC,
                "DUNGEON ITEM",
                false,
                MenuIcons.TEX_RECOMBOBULATOR,
                List.of(
                        MenuIcons.plain("Combinable in Anvil", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Permanently increases the rarity of", ChatFormatting.GRAY),
                        MenuIcons.plain("an item. Can only be applied to an", ChatFormatting.GRAY),
                        MenuIcons.plain("item once.", ChatFormatting.GRAY)
                ),
                true
        ));

        // Power Stones (pre-texture-pack player heads + custom item models)
        powerStone("MAGMA_URCHIN", "Magma Urchin", Rarity.EPIC, TEX_MAGMA_URCHIN, PowerStone.HURTFUL, 25,
                List.of(),
                List.of(
                        MenuIcons.plain("+46.28" + SkyblockIcons.STRENGTH + " Strength", ChatFormatting.RED),
                        MenuIcons.plain("+185.13" + SkyblockIcons.CRIT_DAMAGE + " Crit Damage", ChatFormatting.BLUE)
                ),
                List.of(
                        MenuIcons.plain("+15" + SkyblockIcons.ATTACK_SPEED + " Attack Speed", ChatFormatting.YELLOW)
                ));
        powerStone("LUXURIOUS_SPOOL", "Luxurious Spool", Rarity.UNCOMMON, TEX_LUXURIOUS_SPOOL, PowerStone.SILKY, 15,
                List.of(
                        italicDarkGray("Older Spiders often make better"),
                        italicDarkGray("quality string. It is said that female"),
                        italicDarkGray("ones are even more sturdy, but it"),
                        italicDarkGray("was never proven.")
                ),
                List.of(
                        MenuIcons.plain("+219.84" + SkyblockIcons.CRIT_DAMAGE + " Crit Damage", ChatFormatting.BLUE),
                        MenuIcons.plain("+5.79" + SkyblockIcons.SPEED + " Speed", ChatFormatting.WHITE)
                ),
                List.of(
                        MenuIcons.plain("+5" + SkyblockIcons.ATTACK_SPEED + " Attack Speed", ChatFormatting.YELLOW)
                ));
        powerStone("BEATING_HEART", "Beating Heart", Rarity.RARE, TEX_BEATING_HEART, PowerStone.BLOODY, 20,
                List.of(),
                List.of(
                        MenuIcons.plain("+104.13" + SkyblockIcons.STRENGTH + " Strength", ChatFormatting.RED),
                        MenuIcons.plain("+104.13" + SkyblockIcons.CRIT_DAMAGE + " Crit Damage", ChatFormatting.BLUE),
                        MenuIcons.plain("+34.71" + SkyblockIcons.INTELLIGENCE + " Intelligence", ChatFormatting.AQUA)
                ),
                List.of(
                        MenuIcons.plain("+10" + SkyblockIcons.ATTACK_SPEED + " Attack Speed", ChatFormatting.YELLOW)
                ));
        powerStone("SCORCHED_BOOKS", "Scorched Books", Rarity.MYTHIC, TEX_SCORCHED_BOOKS, PowerStone.SCORCHING, 35,
                List.of(),
                List.of(
                        MenuIcons.plain("+80.99" + SkyblockIcons.STRENGTH + " Strength", ChatFormatting.RED),
                        MenuIcons.plain("+92.56" + SkyblockIcons.CRIT_DAMAGE + " Crit Damage", ChatFormatting.BLUE),
                        MenuIcons.plain("+17.36" + SkyblockIcons.ATTACK_SPEED + " Attack Speed", ChatFormatting.YELLOW)
                ),
                List.of(
                        MenuIcons.plain("+7" + SkyblockIcons.FEROCITY + " Ferocity", ChatFormatting.RED)
                ));
        powerStone("ENDER_MONOCLE", "Ender Monocle", Rarity.RARE, TEX_ENDER_MONOCLE, PowerStone.SIGHTED, 15,
                List.of(),
                List.of(
                        MenuIcons.plain("+347.11" + SkyblockIcons.INTELLIGENCE + " Intelligence", ChatFormatting.AQUA)
                ),
                List.of(
                        MenuIcons.plain("+3" + SkyblockIcons.ABILITY_DAMAGE + " Ability Damage", ChatFormatting.RED)
                ));
        powerStone("FURBALL", "Furball", Rarity.RARE, TEX_FURBALL, PowerStone.ITCHY, 20,
                List.of(),
                List.of(
                        MenuIcons.plain("+69.42" + SkyblockIcons.STRENGTH + " Strength", ChatFormatting.RED),
                        MenuIcons.plain("+80.99" + SkyblockIcons.CRIT_DAMAGE + " Crit Damage", ChatFormatting.BLUE),
                        MenuIcons.plain("+20.83" + SkyblockIcons.ATTACK_SPEED + " Attack Speed", ChatFormatting.YELLOW),
                        MenuIcons.plain("+5.79" + SkyblockIcons.SPEED + " Speed", ChatFormatting.WHITE)
                ),
                List.of(
                        MenuIcons.plain("+15" + SkyblockIcons.STRENGTH + " Strength", ChatFormatting.RED),
                        MenuIcons.plain("+15" + SkyblockIcons.CRIT_DAMAGE + " Crit Damage", ChatFormatting.BLUE)
                ));
        powerStone("HAZMAT_ENDERMAN", "Hazmat Enderman", Rarity.LEGENDARY, TEX_HAZMAT_ENDERMAN, PowerStone.SLENDER, 30,
                List.of(),
                List.of(
                        MenuIcons.plain("+80.99" + SkyblockIcons.HEALTH + " Health", ChatFormatting.RED),
                        MenuIcons.plain("+57.85" + SkyblockIcons.DEFENSE + " Defense", ChatFormatting.GREEN),
                        MenuIcons.plain("+57.85" + SkyblockIcons.STRENGTH + " Strength", ChatFormatting.RED),
                        MenuIcons.plain("+57.85" + SkyblockIcons.CRIT_DAMAGE + " Crit Damage", ChatFormatting.BLUE),
                        MenuIcons.plain("+10.41" + SkyblockIcons.ATTACK_SPEED + " Attack Speed", ChatFormatting.YELLOW),
                        MenuIcons.plain("+86.78" + SkyblockIcons.INTELLIGENCE + " Intelligence", ChatFormatting.AQUA),
                        MenuIcons.plain("+5.79" + SkyblockIcons.SPEED + " Speed", ChatFormatting.WHITE)
                ),
                List.of(
                        MenuIcons.plain("+100" + SkyblockIcons.DEFENSE + " Defense", ChatFormatting.GREEN),
                        MenuIcons.plain("+50" + SkyblockIcons.STRENGTH + " Strength", ChatFormatting.RED)
                ));
        powerStone("DARK_ORB", "Dark Orb", Rarity.RARE, TEX_DARK_ORB, PowerStone.SHADED, 20,
                List.of(
                        italicDarkGray("Assassins use it, apparently.")
                ),
                List.of(
                        MenuIcons.plain("+46.28" + SkyblockIcons.STRENGTH + " Strength", ChatFormatting.RED),
                        MenuIcons.plain("+173.56" + SkyblockIcons.CRIT_DAMAGE + " Crit Damage", ChatFormatting.BLUE),
                        MenuIcons.plain("+5.79" + SkyblockIcons.SPEED + " Speed", ChatFormatting.WHITE)
                ),
                List.of(
                        MenuIcons.plain("+3" + SkyblockIcons.ATTACK_SPEED + " Attack Speed", ChatFormatting.YELLOW),
                        MenuIcons.plain("+3" + SkyblockIcons.FEROCITY + " Ferocity", ChatFormatting.RED)
                ));
    }

    private static void ore(String id, String name, Item vanillaItem, Rarity rarity, boolean glint, List<Component> lore) {
        material(id, name, vanillaItem, rarity, glint, "ORE", lore);
    }

    private static void material(
            String id,
            String name,
            Item vanillaItem,
            Rarity rarity,
            boolean glint,
            String subtitle,
            List<Component> lore
    ) {
        ItemRegistry.register(new SimpleSkyblockItem(
                id,
                name,
                vanillaItem,
                rarity,
                ItemCategory.MATERIAL,
                subtitle,
                glint,
                null,
                lore,
                true
        ));
    }

    private static void powerStone(
            String id,
            String name,
            Rarity rarity,
            String skullHash,
            PowerStone unlocks,
            int combatReq,
            List<Component> flavorLines,
            List<Component> statsAt250Lines,
            List<Component> uniqueBonusLines
    ) {
        List<Component> lore = new ArrayList<>();
        lore.add(MenuIcons.line(
                MenuIcons.text("Combine ", ChatFormatting.GRAY),
                MenuIcons.text("x9 ", ChatFormatting.GREEN),
                MenuIcons.text("of this item at the", ChatFormatting.GRAY)
        ));
        lore.add(MenuIcons.line(
                MenuIcons.text("Thaumaturgist ", ChatFormatting.GOLD),
                MenuIcons.text("in the ", ChatFormatting.GRAY),
                MenuIcons.text("Hub ", ChatFormatting.AQUA),
                MenuIcons.text("to unlock the", ChatFormatting.GRAY)
        ));
        lore.add(MenuIcons.line(
                MenuIcons.text(unlocks.getDisplayName() + " ", ChatFormatting.GREEN),
                MenuIcons.text("power.", ChatFormatting.GRAY)
        ));
        if (!flavorLines.isEmpty()) {
            lore.add(Component.empty());
            lore.addAll(flavorLines);
        }
        lore.add(Component.empty());
        lore.add(MenuIcons.line(
                MenuIcons.text("At ", ChatFormatting.GRAY),
                MenuIcons.text("250 Accessory Power", ChatFormatting.GOLD),
                MenuIcons.text(":", ChatFormatting.GRAY)
        ));
        lore.addAll(statsAt250Lines);
        lore.add(Component.empty());
        lore.add(MenuIcons.plain("Unique Power Bonus:", ChatFormatting.GRAY));
        lore.addAll(uniqueBonusLines);
        lore.add(Component.empty());
        lore.add(MenuIcons.line(
                MenuIcons.text(SkyblockIcons.HEART_EXCLAMATION + " ", ChatFormatting.DARK_RED),
                MenuIcons.text("Requires ", ChatFormatting.RED),
                MenuIcons.text("Combat Skill " + combatReq, ChatFormatting.GREEN),
                MenuIcons.text(".", ChatFormatting.RED)
        ));

        Identifier itemModel = Identifier.fromNamespaceAndPath(
                "hypixel_skyblock", "item/power_stones/" + id.toLowerCase(Locale.ROOT));

        ItemRegistry.register(new SimpleSkyblockItem(
                id,
                name,
                Items.PLAYER_HEAD,
                rarity,
                ItemCategory.POWER_STONE,
                "POWER STONE",
                false,
                skullHash,
                itemModel,
                lore,
                true
        ));
    }

    private static Component italicDarkGray(String text) {
        return Component.literal(text).setStyle(Style.EMPTY.withItalic(true).withColor(ChatFormatting.DARK_GRAY));
    }
}
