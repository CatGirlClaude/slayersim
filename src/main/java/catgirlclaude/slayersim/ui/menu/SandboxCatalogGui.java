package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.items.Enchant;
import catgirlclaude.slayersim.items.GemstoneQuality;
import catgirlclaude.slayersim.items.GemstoneSlot;
import catgirlclaude.slayersim.items.GemstoneType;
import catgirlclaude.slayersim.items.ItemCategory;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.ItemDef;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.Reforge;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.items.Upgrade;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Arrays;
import java.util.List;

/**
 * Alpha Centauri "Item Catalog" &amp; Quick Held-Item Modifier GUI (6x9).
 */
public final class SandboxCatalogGui {

    private SandboxCatalogGui() {
    }

    public static void open(ServerPlayer player) {
        ServerGui gui = new ServerGui(6, Component.literal("Item Catalog"));

        gui.setSlot(4, MenuIcons.button(
                Items.CHEST,
                "Item Catalog",
                ChatFormatting.LIGHT_PURPLE,
                List.of(
                        MenuIcons.plain("Click any registered SkyBlock item", ChatFormatting.GRAY),
                        MenuIcons.plain("to add a copy to your inventory.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Use /hex to customize upgrades!", ChatFormatting.DARK_GRAY)
                )
        ));

        int slot = 10;
        for (SkyblockItem item : ItemRegistry.allItems()) {
            while (slot % 9 == 0 || slot % 9 == 8) {
                slot++;
            }
            if (slot >= 35) {
                break;
            }
            ItemStack preview = item.createItemStack();
            gui.setSlot(slot++, preview, (p, s, action) -> {
                ItemStack copy = item.createItemStack();
                if (!p.getInventory().add(copy)) {
                    p.drop(copy, false);
                }
                p.sendSystemMessage(MenuIcons.plain("Added " + item.getDisplayName() + " to inventory.", ChatFormatting.GREEN));
            });
        }

        // Row 4: Held item quick modifiers
        gui.setSlot(37, MenuIcons.texturedHead(
                MenuIcons.TEX_RECOMBOBULATOR,
                "Recombobulate Held Item",
                ChatFormatting.LIGHT_PURPLE,
                List.of(
                        MenuIcons.plain("Toggles Recombobulator 3000 on", ChatFormatting.GRAY),
                        MenuIcons.plain("your main-hand item (+1 Rarity).", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to toggle!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> modifyHeld(p, def -> def.data().toBuilder().recombobulated(!def.data().recombobulated()).build(), "Toggled Recombobulator."));

        gui.setSlot(38, MenuIcons.button(
                Items.BOOK,
                "Apply +15 Potato Books",
                ChatFormatting.YELLOW,
                List.of(
                        MenuIcons.plain("Applies 10 Hot Potato Books +", ChatFormatting.GRAY),
                        MenuIcons.plain("5 Fuming Potato Books.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to apply!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> modifyHeld(p, def -> def.data().toBuilder().potatoBooks(Upgrade.MAX_TOTAL_POTATO_BOOKS).build(), "Applied 15 Potato Books."));

        gui.setSlot(39, MenuIcons.button(
                Items.WRITABLE_BOOK,
                "Toggle Art of War",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Grants ", ChatFormatting.GRAY),
                                MenuIcons.text("+5 " + Stat.STRENGTH.getIcon() + " Strength", Stat.STRENGTH.getColor()),
                                MenuIcons.text(" on weapons.", ChatFormatting.GRAY)
                        ),
                        Component.empty(),
                        MenuIcons.plain("Click to toggle!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> modifyHeld(p, def -> def.data().toBuilder().artOfWar(!def.data().artOfWar()).build(), "Toggled The Art of War."));

        gui.setSlot(40, MenuIcons.button(
                Items.ANVIL,
                "Cycle Reforge",
                ChatFormatting.BLUE,
                List.of(
                        MenuIcons.plain("Cycles compatible Reforges for", ChatFormatting.GRAY),
                        MenuIcons.plain("your held item.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to cycle!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> cycleReforge(p));

        gui.setSlot(42, MenuIcons.button(
                Items.GOLD_BLOCK,
                "Max Out Held Item",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.plain("Recomb + 15 Potato Books + Art of War", ChatFormatting.GRAY),
                        MenuIcons.plain("+ Top Reforge + Enchants + Perfect Gems.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to max!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> maxHeld(p));

        MenuIcons.addNavigationRow(gui, 5, "Centauri", CentauriGui::open);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    @FunctionalInterface
    private interface ItemUpdater {
        ItemData update(ItemDef def);
    }

    private static void modifyHeld(ServerPlayer player, ItemUpdater updater, String feedback) {
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        ItemDef def = ItemRegistry.resolve(held);
        if (def == null) {
            player.sendSystemMessage(MenuIcons.plain("Hold a SkyBlock item in your main hand first.", ChatFormatting.RED));
            return;
        }
        def.item().rebuildItemStack(held, updater.update(def));
        StatPipeline.invalidate(player.getUUID());
        player.sendSystemMessage(MenuIcons.plain(feedback, ChatFormatting.GREEN));
    }

    private static void cycleReforge(ServerPlayer player) {
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        ItemDef def = ItemRegistry.resolve(held);
        if (def == null) {
            player.sendSystemMessage(MenuIcons.plain("Hold a SkyBlock item in your main hand first.", ChatFormatting.RED));
            return;
        }
        List<Reforge> compatible = Arrays.stream(Reforge.values())
                .filter(r -> r.isApplicableTo(def.item().getCategory()))
                .toList();
        if (compatible.isEmpty()) {
            player.sendSystemMessage(MenuIcons.plain("No reforges available for this category.", ChatFormatting.RED));
            return;
        }
        Reforge current = def.getReforge();
        int nextIdx = current == null ? 0 : (compatible.indexOf(current) + 1) % compatible.size();
        Reforge next = compatible.get(nextIdx);
        def.item().rebuildItemStack(held, def.data().toBuilder().reforge(next).build());
        StatPipeline.invalidate(player.getUUID());
        player.sendSystemMessage(MenuIcons.plain("Reforged to " + next.getDisplayName() + ".", ChatFormatting.GREEN));
    }

    private static void maxHeld(ServerPlayer player) {
        modifyHeld(player, def -> {
            SkyblockItem item = def.item();
            ItemCategory cat = item.getCategory();
            ItemData.Builder b = def.data().toBuilder()
                    .recombobulated(true)
                    .potatoBooks(Upgrade.MAX_TOTAL_POTATO_BOOKS);
            if (cat.isMeleeWeapon()) {
                b.reforge(Reforge.FABLED)
                        .artOfWar(true)
                        .enchant(Enchant.SHARPNESS, 7)
                        .enchant(Enchant.ENDER_SLAYER, 7)
                        .enchant(Enchant.CRITICAL, 7)
                        .enchant(Enchant.GIANT_KILLER, 7)
                        .enchant(Enchant.PROSECUTE, 6)
                        .enchant(Enchant.SYPHON, 5)
                        .enchant(Enchant.LETHALITY, 6)
                        .enchant(Enchant.MANA_STEAL, 3)
                        .enchant(Enchant.VICIOUS, 5)
                        .enchant(Enchant.ULTIMATE_WISE, 5);
            } else if (cat.isBow()) {
                b.reforge(Reforge.SPIRITUAL)
                        .artOfWar(true)
                        .enchant(Enchant.POWER, 7)
                        .enchant(Enchant.OVERLOAD, 5)
                        .enchant(Enchant.INFINITE_QUIVER, 10)
                        .enchant(Enchant.SNIPE, 4)
                        .enchant(Enchant.CUBISM, 6)
                        .enchant(Enchant.PIERCING, 1)
                        .enchant(Enchant.CRITICAL, 7)
                        .enchant(Enchant.VICIOUS, 5)
                        .enchant(Enchant.SOUL_EATER, 5);
            } else if (cat.isArmor()) {
                b.reforge(Reforge.ANCIENT)
                        .enchant(Enchant.GROWTH, 7)
                        .enchant(Enchant.PROTECTION, 7)
                        .enchant(Enchant.REJUVENATE, 5)
                        .enchant(Enchant.LEGION, 5);
            } else if (cat == ItemCategory.WAND) {
                b.enchant(Enchant.ULTIMATE_WISE, 5);
            }
            List<GemstoneSlot.GemstoneSlotType> slots = item.getGemstoneSlotTypes();
            for (int i = 0; i < slots.size(); i++) {
                GemstoneType gem = switch (slots.get(i)) {
                    case RUBY, DEFENSIVE -> GemstoneType.RUBY;
                    case AMETHYST -> GemstoneType.AMETHYST;
                    case OPAL -> GemstoneType.OPAL;
                    case SAPPHIRE -> GemstoneType.SAPPHIRE;
                    case ONYX -> GemstoneType.ONYX;
                    default -> GemstoneType.JASPER;
                };
                b.gemstone(i, gem, GemstoneQuality.PERFECT);
            }
            return b.build();
        }, "Maxed out held SkyBlock item!");
    }
}
