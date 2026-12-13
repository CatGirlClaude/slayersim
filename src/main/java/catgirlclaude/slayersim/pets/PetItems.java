package catgirlclaude.slayersim.pets;

import catgirlclaude.slayersim.items.ItemCategory;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.SimpleSkyblockItem;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * Registers all {@link PetItemType} items, Kat Flowers/Bouquets, and missing Kat upgrade materials
 * into {@link ItemRegistry}.
 */
public final class PetItems {

    private PetItems() {
    }

    public static void registerAll() {
        for (PetItemType item : PetItemRegistry.all()) {
            if (ItemRegistry.get(item.id()) != null) {
                continue;
            }
            List<Component> lore = new ArrayList<>();
            lore.add(MenuIcons.plain("Consumed on use", ChatFormatting.DARK_GRAY));
            lore.add(Component.empty());
            lore.add(MenuIcons.line(MenuIcons.text("Pet Items", ChatFormatting.GREEN), MenuIcons.text(" can boost pets in many", ChatFormatting.GRAY)));
            lore.add(MenuIcons.plain("powerful ways! A pet can only hold", ChatFormatting.GRAY));
            lore.add(MenuIcons.line(MenuIcons.text("one ", ChatFormatting.GRAY), MenuIcons.text("Pet Item", ChatFormatting.GREEN), MenuIcons.text(", but you can ", ChatFormatting.GRAY), MenuIcons.text("swap", ChatFormatting.YELLOW), MenuIcons.text(" it at", ChatFormatting.GRAY)));
            lore.add(MenuIcons.plain("any time!", ChatFormatting.GRAY));
            lore.add(Component.empty());
            lore.addAll(item.effectLore());
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Right-click on your pet to give it this item!", ChatFormatting.YELLOW));

            ItemRegistry.register(new SimpleSkyblockItem(
                    item.id(),
                    item.displayName(),
                    item.vanillaItem(),
                    item.rarity(),
                    ItemCategory.PET_ITEM,
                    "PET ITEM",
                    item.glint(),
                    item.skullTextureHash(),
                    null,
                    StatBlock.empty(),
                    List.of(),
                    lore,
                    List.of(),
                    List.of(),
                    false
            ));
        }

        // Kat Flowers & Bouquets
        registerIfAbsent(new SimpleSkyblockItem(
                "KAT_FLOWER",
                "Kat Flower",
                Items.RED_TULIP,
                Rarity.SPECIAL,
                ItemCategory.MISC,
                "ITEM",
                true,
                null,
                List.of(
                        MenuIcons.line(MenuIcons.text("Give this to ", ChatFormatting.GRAY), MenuIcons.text("Kat", ChatFormatting.AQUA), MenuIcons.text(" the ", ChatFormatting.GRAY), MenuIcons.text("Pet Sitter", ChatFormatting.GREEN), MenuIcons.text(" in", ChatFormatting.GRAY)),
                        MenuIcons.line(MenuIcons.text("order to skip ", ChatFormatting.GRAY), MenuIcons.text("1 day", ChatFormatting.BLUE), MenuIcons.text(" of wait time while", ChatFormatting.GRAY)),
                        MenuIcons.plain("upgrading your pet!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.line(MenuIcons.text("Right-click on ", ChatFormatting.YELLOW), MenuIcons.text("Kat", ChatFormatting.AQUA), MenuIcons.text(" to use!", ChatFormatting.YELLOW))
                ),
                true
        ));

        registerIfAbsent(new SimpleSkyblockItem(
                "KAT_BOUQUET",
                "Kat Bouquet",
                Items.ROSE_BUSH,
                Rarity.SPECIAL,
                ItemCategory.MISC,
                "ITEM",
                true,
                null,
                List.of(
                        MenuIcons.line(MenuIcons.text("Give this to ", ChatFormatting.GRAY), MenuIcons.text("Kat", ChatFormatting.AQUA), MenuIcons.text(" the ", ChatFormatting.GRAY), MenuIcons.text("Pet Sitter", ChatFormatting.GREEN), MenuIcons.text(" in", ChatFormatting.GRAY)),
                        MenuIcons.line(MenuIcons.text("order to skip ", ChatFormatting.GRAY), MenuIcons.text("5 days", ChatFormatting.BLUE), MenuIcons.text(" of wait time", ChatFormatting.GRAY)),
                        MenuIcons.plain("while upgrading your pet!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.line(MenuIcons.text("Right-click on ", ChatFormatting.YELLOW), MenuIcons.text("Kat", ChatFormatting.AQUA), MenuIcons.text(" to use!", ChatFormatting.YELLOW))
                ),
                true
        ));

        // Missing Kat upgrade materials
        registerIfAbsent(new SimpleSkyblockItem(
                "YOGGIE",
                "Yoggie",
                Items.PAPER,
                Rarity.UNCOMMON,
                ItemCategory.MATERIAL,
                "MATERIAL",
                true,
                null,
                List.of(MenuIcons.plain("Dropped by Yogs in the Crystal Hollows.", ChatFormatting.GRAY)),
                true
        ));

        registerIfAbsent(new SimpleSkyblockItem(
                "BLACK_WOOLEN_YARN",
                "Black Woolen Yarn",
                Items.PAPER,
                Rarity.MYTHIC,
                ItemCategory.MISC,
                "ITEM",
                true,
                null,
                List.of(
                        MenuIcons.line(MenuIcons.text("Use at ", ChatFormatting.GRAY), MenuIcons.text("Kat", ChatFormatting.AQUA), MenuIcons.text(" to upgrade ", ChatFormatting.GRAY), MenuIcons.text("Black Cat", ChatFormatting.GOLD)),
                        MenuIcons.line(MenuIcons.text("Pets", ChatFormatting.GOLD), MenuIcons.text(" to ", ChatFormatting.GRAY), MenuIcons.text("Mythic", ChatFormatting.LIGHT_PURPLE), MenuIcons.text(" rarity.", ChatFormatting.GRAY))
                ),
                true
        ));

        registerIfAbsent(new SimpleSkyblockItem(
                "ENDERMAN_CORTEX_REWRITER",
                "Enderman Cortex Rewriter",
                Items.PLAYER_HEAD,
                Rarity.MYTHIC,
                ItemCategory.MISC,
                "ITEM",
                false,
                MenuIcons.TEX_VOID_SEPULTURE,
                List.of(
                        MenuIcons.line(MenuIcons.text("Use at ", ChatFormatting.GRAY), MenuIcons.text("Kat", ChatFormatting.AQUA), MenuIcons.text(" to upgrade ", ChatFormatting.GRAY), MenuIcons.text("Enderman", ChatFormatting.YELLOW)),
                        MenuIcons.line(MenuIcons.text("Pets", ChatFormatting.YELLOW), MenuIcons.text(" to ", ChatFormatting.GRAY), MenuIcons.text("Mythic", ChatFormatting.LIGHT_PURPLE), MenuIcons.text(" rarity.", ChatFormatting.GRAY))
                ),
                false
        ));

        registerIfAbsent(new SimpleSkyblockItem(
                "GLACITE_AMALGAMATION",
                "Glacite Amalgamation",
                Items.PAPER,
                Rarity.EPIC,
                ItemCategory.MATERIAL,
                "MATERIAL",
                true,
                null,
                List.of(MenuIcons.plain("Forged from Glacite Crystals in the Dwarven Mines.", ChatFormatting.GRAY)),
                true
        ));
    }

    private static void registerIfAbsent(SimpleSkyblockItem item) {
        if (ItemRegistry.get(item.getSkyblockId()) == null) {
            ItemRegistry.register(item);
        }
    }
}
