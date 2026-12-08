package catgirlclaude.slayersim.commands;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.items.Enchant;
import catgirlclaude.slayersim.items.GemstoneQuality;
import catgirlclaude.slayersim.items.GemstoneSlot;
import catgirlclaude.slayersim.items.GemstoneType;
import catgirlclaude.slayersim.items.ItemCategory;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.ItemDef;
import catgirlclaude.slayersim.items.ItemLoreBuilder;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.Reforge;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.items.Upgrade;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.menu.SkyblockMenuGui;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Developer & sandbox item manipulation commands ({@code /item} and {@code /sb give}).
 */
public final class ItemCommands {

    private static final SuggestionProvider<CommandSourceStack> ITEM_IDS = (ctx, builder) ->
            SharedSuggestionProvider.suggest(ItemRegistry.allIds(), builder);

    private static final SuggestionProvider<CommandSourceStack> REFORGE_IDS = (ctx, builder) ->
            SharedSuggestionProvider.suggest(
                    Arrays.stream(Reforge.values()).map(Reforge::getId),
                    builder
            );

    private static final SuggestionProvider<CommandSourceStack> ENCHANT_IDS = (ctx, builder) ->
            SharedSuggestionProvider.suggest(
                    Arrays.stream(Enchant.values()).map(Enchant::getId),
                    builder
            );

    private static final SuggestionProvider<CommandSourceStack> GEM_TYPES = (ctx, builder) ->
            SharedSuggestionProvider.suggest(
                    Arrays.stream(GemstoneType.values()).map(t -> t.name().toLowerCase(Locale.ROOT)),
                    builder
            );

    private static final SuggestionProvider<CommandSourceStack> GEM_QUALITIES = (ctx, builder) ->
            SharedSuggestionProvider.suggest(
                    Arrays.stream(GemstoneQuality.values()).map(q -> q.name().toLowerCase(Locale.ROOT)),
                    builder
            );

    private ItemCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(buildItemCommandTree(Commands.literal("sbitem")));

        dispatcher.register(Commands.literal("sb")
                .executes(ctx -> {
                    SkyblockMenuGui.open(ctx.getSource().getPlayerOrException());
                    return 1;
                })
                .then(Commands.literal("give")
                        .then(Commands.argument("id", StringArgumentType.word())
                                .suggests(ITEM_IDS)
                                .executes(ctx -> giveItem(ctx.getSource(), StringArgumentType.getString(ctx, "id")))))
                .then(buildItemCommandTree(Commands.literal("item")))
        );

        dispatcher.register(Commands.literal("sbmenu")
                .executes(ctx -> {
                    SkyblockMenuGui.open(ctx.getSource().getPlayerOrException());
                    return 1;
                })
        );
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildItemCommandTree(
            LiteralArgumentBuilder<CommandSourceStack> root
    ) {
        return root
                .then(Commands.literal("list")
                        .executes(ctx -> listItems(ctx.getSource())))
                .then(Commands.literal("give")
                        .then(Commands.argument("id", StringArgumentType.word())
                                .suggests(ITEM_IDS)
                                .executes(ctx -> giveItem(ctx.getSource(), StringArgumentType.getString(ctx, "id")))))
                .then(Commands.literal("reforge")
                        .then(Commands.argument("reforge", StringArgumentType.word())
                                .suggests(REFORGE_IDS)
                                .executes(ctx -> applyReforge(ctx.getSource(), StringArgumentType.getString(ctx, "reforge")))))
                .then(Commands.literal("enchant")
                        .then(Commands.argument("enchant", StringArgumentType.word())
                                .suggests(ENCHANT_IDS)
                                .then(Commands.argument("level", IntegerArgumentType.integer(0, 10))
                                        .executes(ctx -> applyEnchant(
                                                ctx.getSource(),
                                                StringArgumentType.getString(ctx, "enchant"),
                                                IntegerArgumentType.getInteger(ctx, "level")
                                        )))))
                .then(Commands.literal("hpb")
                        .then(Commands.argument("count", IntegerArgumentType.integer(0, Upgrade.MAX_TOTAL_POTATO_BOOKS))
                                .executes(ctx -> applyPotatoBooks(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "count")))))
                .then(Commands.literal("recomb")
                        .executes(ctx -> toggleRecomb(ctx.getSource())))
                .then(Commands.literal("aow")
                        .executes(ctx -> toggleArtOfWar(ctx.getSource())))
                .then(Commands.literal("gem")
                        .then(Commands.argument("slot", IntegerArgumentType.integer(0, 5))
                                .then(Commands.argument("type", StringArgumentType.word())
                                        .suggests(GEM_TYPES)
                                        .then(Commands.argument("quality", StringArgumentType.word())
                                                .suggests(GEM_QUALITIES)
                                                .executes(ctx -> socketGemstone(
                                                        ctx.getSource(),
                                                        IntegerArgumentType.getInteger(ctx, "slot"),
                                                        StringArgumentType.getString(ctx, "type"),
                                                        StringArgumentType.getString(ctx, "quality")
                                                ))))))
                .then(Commands.literal("max")
                        .executes(ctx -> maxHeldItem(ctx.getSource())));
    }

    private static int listItems(CommandSourceStack source) {
        String ids = String.join(", ", ItemRegistry.allIds());
        source.sendSuccess(() -> Component.literal("Registered items (" + ItemRegistry.allIds().size() + "): " + ids)
                .withStyle(ChatFormatting.AQUA), false);
        return 1;
    }

    private static int giveItem(CommandSourceStack source, String id) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemStack stack = ItemRegistry.createStack(id);
        if (stack.isEmpty()) {
            source.sendFailure(Component.literal("Unknown SkyBlock item ID: " + id));
            return 0;
        }
        ItemLoreBuilder.syncRequirementLore(stack, ProfileManager.getProfile(player));
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        source.sendSuccess(() -> Component.literal("Gave " + id.toUpperCase(Locale.ROOT)).withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static ItemDef requireHeldSkyblockItem(ServerPlayer player, CommandSourceStack source) {
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        ItemDef def = ItemRegistry.resolve(held);
        if (def == null) {
            source.sendFailure(Component.literal("Hold a SkyBlock item in your main hand."));
        }
        return def;
    }

    private static void updateHeld(ServerPlayer player, ItemDef def, ItemData updated) {
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        def.item().rebuildItemStack(held, updated, ProfileManager.getProfile(player));
        StatPipeline.invalidate(player.getUUID());
    }

    private static int applyReforge(CommandSourceStack source, String reforgeId) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemDef def = requireHeldSkyblockItem(player, source);
        if (def == null) return 0;

        Reforge reforge = Reforge.fromId(reforgeId);
        if (reforge == null) {
            source.sendFailure(Component.literal("Unknown reforge: " + reforgeId));
            return 0;
        }
        if (!reforge.isApplicableTo(def.item().getCategory())) {
            source.sendFailure(Component.literal(reforge.getDisplayName() + " cannot be applied to " + def.item().getCategory().getDisplayName()));
            return 0;
        }
        updateHeld(player, def, def.data().toBuilder().reforge(reforge).build());
        source.sendSuccess(() -> Component.literal("Applied reforge " + reforge.getDisplayName()).withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static int applyEnchant(CommandSourceStack source, String enchantId, int level) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemDef def = requireHeldSkyblockItem(player, source);
        if (def == null) return 0;

        Enchant enchant = Enchant.fromId(enchantId);
        if (enchant == null) {
            source.sendFailure(Component.literal("Unknown enchant: " + enchantId));
            return 0;
        }
        if (level > 0 && !enchant.isApplicableTo(def.item().getCategory())) {
            source.sendFailure(Component.literal(enchant.getDisplayName() + " cannot be applied to " + def.item().getCategory().getDisplayName()));
            return 0;
        }
        updateHeld(player, def, def.data().toBuilder().enchant(enchant, level).build());
        source.sendSuccess(() -> Component.literal("Updated " + enchant.getDisplayName() + " " + Enchant.toRoman(enchant.clampLevel(level))).withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static int applyPotatoBooks(CommandSourceStack source, int count) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemDef def = requireHeldSkyblockItem(player, source);
        if (def == null) return 0;

        updateHeld(player, def, def.data().toBuilder().potatoBooks(count).build());
        source.sendSuccess(() -> Component.literal("Set Potato Books to " + count).withStyle(ChatFormatting.YELLOW), false);
        return 1;
    }

    private static int toggleRecomb(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemDef def = requireHeldSkyblockItem(player, source);
        if (def == null) return 0;

        boolean next = !def.data().recombobulated();
        updateHeld(player, def, def.data().toBuilder().recombobulated(next).build());
        source.sendSuccess(() -> Component.literal("Recombobulator: " + (next ? "ON" : "OFF")).withStyle(ChatFormatting.LIGHT_PURPLE), false);
        return 1;
    }

    private static int toggleArtOfWar(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemDef def = requireHeldSkyblockItem(player, source);
        if (def == null) return 0;

        boolean next = !def.data().artOfWar();
        updateHeld(player, def, def.data().toBuilder().artOfWar(next).build());
        source.sendSuccess(() -> Component.literal("Art of War: " + (next ? "ON" : "OFF")).withStyle(ChatFormatting.GOLD), false);
        return 1;
    }

    private static int socketGemstone(
            CommandSourceStack source,
            int slotIndex,
            String typeName,
            String qualityName
    ) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemDef def = requireHeldSkyblockItem(player, source);
        if (def == null) return 0;

        List<GemstoneSlot.GemstoneSlotType> slotTypes = def.item().getGemstoneSlotTypes();
        if (slotIndex < 0 || slotIndex >= slotTypes.size()) {
            source.sendFailure(Component.literal("Item has " + slotTypes.size() + " gemstone slots."));
            return 0;
        }
        GemstoneType type = GemstoneType.fromName(typeName);
        GemstoneQuality quality = GemstoneQuality.fromName(qualityName);
        if (type == null || quality == null) {
            source.sendFailure(Component.literal("Invalid gemstone type or quality."));
            return 0;
        }
        if (!slotTypes.get(slotIndex).accepts(type)) {
            source.sendFailure(Component.literal("Slot " + slotIndex + " (" + slotTypes.get(slotIndex).getDisplayName() + ") does not accept " + type.getDisplayName()));
            return 0;
        }
        updateHeld(player, def, def.data().toBuilder().gemstone(slotIndex, type, quality).build());
        source.sendSuccess(() -> Component.literal("Socketed " + quality.getDisplayName() + " " + type.getDisplayName() + " into slot " + slotIndex).withStyle(ChatFormatting.LIGHT_PURPLE), false);
        return 1;
    }

    private static int maxHeldItem(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemDef def = requireHeldSkyblockItem(player, source);
        if (def == null) return 0;

        SkyblockItem item = def.item();
        ItemCategory cat = item.getCategory();
        ItemData.Builder builder = def.data().toBuilder()
                .recombobulated(true)
                .potatoBooks(Upgrade.MAX_TOTAL_POTATO_BOOKS);

        if (cat.isMeleeWeapon()) {
            builder.reforge(Reforge.FABLED)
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
            builder.reforge(Reforge.SPIRITUAL)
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
            builder.reforge(Reforge.ANCIENT)
                    .enchant(Enchant.GROWTH, 7)
                    .enchant(Enchant.PROTECTION, 7)
                    .enchant(Enchant.REJUVENATE, 5)
                    .enchant(Enchant.LEGION, 5);
        } else if (cat == ItemCategory.WAND) {
            builder.enchant(Enchant.ULTIMATE_WISE, 5);
        }

        List<GemstoneSlot.GemstoneSlotType> slots = item.getGemstoneSlotTypes();
        for (int i = 0; i < slots.size(); i++) {
            GemstoneSlot.GemstoneSlotType slotType = slots.get(i);
            GemstoneType gem = switch (slotType) {
                case RUBY, DEFENSIVE -> GemstoneType.RUBY;
                case AMETHYST -> GemstoneType.AMETHYST;
                case OPAL -> GemstoneType.OPAL;
                case SAPPHIRE -> GemstoneType.SAPPHIRE;
                case ONYX -> GemstoneType.ONYX;
                default -> GemstoneType.JASPER;
            };
            builder.gemstone(i, gem, GemstoneQuality.PERFECT);
        }

        updateHeld(player, def, builder.build());
        source.sendSuccess(() -> Component.literal("Maxed out " + item.getDisplayName() + "!").withStyle(ChatFormatting.GOLD), false);
        return 1;
    }
}
