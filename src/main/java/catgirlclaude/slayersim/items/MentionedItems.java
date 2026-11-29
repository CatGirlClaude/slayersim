package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.items.utility.ArrowSwapperItem;
import catgirlclaude.slayersim.stats.PowerStone;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Registers SkyBlock materials, Hex upgrade items, Arrow Swapper, and pre-texture-pack
 * Power Stones referenced across GUIs and shops (sourced from NotEnoughUpdates-REPO).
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

    private MentionedItems() {
    }

    static void registerAll() {
        // Utility
        ItemRegistry.register(new ArrowSwapperItem());

        // Jax arrow crafting materials & upgrade families
        ore("IRON_INGOT", "Iron Ingot", Items.IRON_INGOT, Rarity.COMMON, false);
        ore("ENCHANTED_IRON", "Enchanted Iron Ingot", Items.IRON_INGOT, Rarity.UNCOMMON, true);
        ore("ENCHANTED_IRON_BLOCK", "Enchanted Iron Block", Items.IRON_BLOCK, Rarity.RARE, true);

        ore("GOLD_INGOT", "Gold Ingot", Items.GOLD_INGOT, Rarity.COMMON, false);
        ore("ENCHANTED_GOLD", "Enchanted Gold Ingot", Items.GOLD_INGOT, Rarity.UNCOMMON, true);
        ore("ENCHANTED_GOLD_BLOCK", "Enchanted Gold Block", Items.GOLD_BLOCK, Rarity.RARE, true);

        ore("REDSTONE", "Redstone Dust", Items.REDSTONE, Rarity.COMMON, false);
        ore("ENCHANTED_REDSTONE", "Enchanted Redstone Dust", Items.REDSTONE, Rarity.UNCOMMON, true);
        ore("ENCHANTED_REDSTONE_BLOCK", "Enchanted Redstone Block", Items.REDSTONE_BLOCK, Rarity.RARE, true);

        ore("EMERALD", "Emerald", Items.EMERALD, Rarity.COMMON, false);
        ore("ENCHANTED_EMERALD", "Enchanted Emerald", Items.EMERALD, Rarity.UNCOMMON, true);
        ore("ENCHANTED_EMERALD_BLOCK", "Enchanted Emerald Block", Items.EMERALD_BLOCK, Rarity.RARE, true);

        material("SLIME_BALL", "Slimeball", Items.SLIME_BALL, Rarity.COMMON, false, "");
        material("ENCHANTED_SLIME_BALL", "Enchanted Slimeball", Items.SLIME_BALL, Rarity.UNCOMMON, true, "");
        material("ENCHANTED_SLIME_BLOCK", "Enchanted Slime Block", Items.SLIME_BLOCK, Rarity.RARE, true, "");

        material("ICE", "Ice", Items.ICE, Rarity.COMMON, false, "BLOCK");
        material("ENCHANTED_ICE", "Enchanted Ice", Items.ICE, Rarity.UNCOMMON, true, "BLOCK");
        material("ENCHANTED_PACKED_ICE", "Enchanted Packed Ice", Items.PACKED_ICE, Rarity.RARE, true, "BLOCK");

        material("SAND", "Sand", Items.SAND, Rarity.COMMON, false, "BLOCK");
        material("ENCHANTED_SAND", "Enchanted Sand", Items.SAND, Rarity.UNCOMMON, true, "BLOCK");

        material("SULPHUR", "Gunpowder", Items.GUNPOWDER, Rarity.COMMON, false, "");
        material("ENCHANTED_GUNPOWDER", "Enchanted Gunpowder", Items.GUNPOWDER, Rarity.UNCOMMON, true, "");
        material("ENCHANTED_FIREWORK_ROCKET", "Enchanted Firework Rocket", Items.FIREWORK_ROCKET, Rarity.RARE, true, "");

        material("STRING", "String", Items.STRING, Rarity.COMMON, false, "");
        material("ENCHANTED_STRING", "Enchanted String", Items.STRING, Rarity.UNCOMMON, true, "");

        material("INK_SACK-2", "Cactus Green", Items.GREEN_DYE, Rarity.COMMON, false, "");
        material("ENCHANTED_CACTUS_GREEN", "Enchanted Cactus Green", Items.GREEN_DYE, Rarity.UNCOMMON, true, "");
        material("ENCHANTED_CACTUS", "Enchanted Cactus", Items.CACTUS, Rarity.RARE, true, "");

        material("WHEAT", "Wheat", Items.WHEAT, Rarity.COMMON, false, "");
        material("ENCHANTED_WHEAT", "Enchanted Wheat", Items.WHEAT, Rarity.UNCOMMON, true, "");
        material("ENCHANTED_HAY_BLOCK", "Enchanted Hay Bale", Items.HAY_BLOCK, Rarity.UNCOMMON, true, "");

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
                        MenuIcons.plain("Combine in The Hex or Anvil to", ChatFormatting.GRAY),
                        MenuIcons.plain("grant +2 Damage & +2 Strength on", ChatFormatting.GRAY),
                        MenuIcons.plain("weapons, or +4 HP & +2 Def on armor.", ChatFormatting.GRAY)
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
                        MenuIcons.plain("Raises the Potato Book cap from", ChatFormatting.GRAY),
                        MenuIcons.plain("10 to 15 in The Hex.", ChatFormatting.GRAY)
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
                        MenuIcons.plain("Applies +5 Strength to any weapon", ChatFormatting.GRAY),
                        MenuIcons.plain("in The Hex.", ChatFormatting.GRAY)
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
                        MenuIcons.plain("Increases an item's rarity by 1", ChatFormatting.GRAY),
                        MenuIcons.plain("tier in The Hex.", ChatFormatting.GRAY)
                ),
                true
        ));

        // Power Stones (pre-texture-pack player heads)
        powerStone("MAGMA_URCHIN", "Magma Urchin", Rarity.EPIC, TEX_MAGMA_URCHIN, PowerStone.HURTFUL);
        powerStone("LUXURIOUS_SPOOL", "Luxurious Spool", Rarity.UNCOMMON, TEX_LUXURIOUS_SPOOL, PowerStone.SILKY);
        powerStone("BEATING_HEART", "Beating Heart", Rarity.RARE, TEX_BEATING_HEART, PowerStone.BLOODY);
        powerStone("SCORCHED_BOOKS", "Scorched Books", Rarity.MYTHIC, TEX_SCORCHED_BOOKS, PowerStone.SCORCHING);
        powerStone("ENDER_MONOCLE", "Ender Monocle", Rarity.RARE, TEX_ENDER_MONOCLE, PowerStone.SIGHTED);
        powerStone("FURBALL", "Furball", Rarity.RARE, TEX_FURBALL, PowerStone.ITCHY);
        powerStone("HAZMAT_ENDERMAN", "Hazmat Enderman", Rarity.LEGENDARY, TEX_HAZMAT_ENDERMAN, PowerStone.SLENDER);
        powerStone("DARK_ORB", "Dark Orb", Rarity.RARE, TEX_DARK_ORB, PowerStone.SHADED);
    }

    private static void ore(String id, String name, Item vanillaItem, Rarity rarity, boolean glint) {
        material(id, name, vanillaItem, rarity, glint, "ORE");
    }

    private static void material(String id, String name, Item vanillaItem, Rarity rarity, boolean glint, String subtitle) {
        ItemRegistry.register(new SimpleSkyblockItem(
                id,
                name,
                vanillaItem,
                rarity,
                ItemCategory.MATERIAL,
                subtitle,
                glint,
                null,
                List.of(),
                true
        ));
    }

    private static void powerStone(String id, String name, Rarity rarity, String skullHash, PowerStone unlocks) {
        List<Component> lore = List.of(
                MenuIcons.line(
                        MenuIcons.text("Unlocks Power: ", ChatFormatting.GRAY),
                        MenuIcons.text(unlocks.getDisplayName(), ChatFormatting.GOLD)
                ),
                MenuIcons.plain("Bring 9 to Maxwell in the Hub (/maxwell)", ChatFormatting.GRAY),
                MenuIcons.plain("to learn this Thaumaturgy Power.", ChatFormatting.GRAY)
        );
        ItemRegistry.register(new SimpleSkyblockItem(
                id,
                name,
                Items.PLAYER_HEAD,
                rarity,
                ItemCategory.POWER_STONE,
                "POWER STONE",
                false,
                skullHash,
                lore,
                true
        ));
    }
}
