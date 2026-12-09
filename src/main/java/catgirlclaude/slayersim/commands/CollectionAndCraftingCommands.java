package catgirlclaude.slayersim.commands;

import catgirlclaude.slayersim.collection.CollectionCategory;
import catgirlclaude.slayersim.collection.CollectionDef;
import catgirlclaude.slayersim.collection.CollectionRegistry;
import catgirlclaude.slayersim.crafting.RecipeRegistry;
import catgirlclaude.slayersim.crafting.SkyblockRecipe;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.ui.menu.CollectionsGui;
import catgirlclaude.slayersim.ui.menu.CraftingGui;
import catgirlclaude.slayersim.ui.menu.RecipeBookGui;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Player-facing commands for Collections, Recipe Book, /recipe lookup, Crafting Table, and Trades:
 * {@code /collection}, {@code /collections}, {@code /recipes}, {@code /recipe},
 * {@code /craft}, {@code /wb}, {@code /workbench}, {@code /trades}.
 */
public final class CollectionAndCraftingCommands {

    private static final SuggestionProvider<CommandSourceStack> COLLECTION_SUGGESTIONS = (ctx, builder) -> {
        CollectionRegistry.loadDefaults();
        List<String> suggestions = new ArrayList<>();
        for (CollectionCategory cat : CollectionCategory.values()) {
            suggestions.add(cat.getId());
        }
        for (CollectionDef def : CollectionRegistry.all()) {
            suggestions.add(def.id().toLowerCase(Locale.ROOT));
        }
        return SharedSuggestionProvider.suggest(suggestions, builder);
    };

    private static final SuggestionProvider<CommandSourceStack> RECIPE_SUGGESTIONS = (ctx, builder) -> {
        RecipeRegistry.loadDefaults();
        List<String> suggestions = new ArrayList<>();
        for (SkyblockRecipe recipe : RecipeRegistry.all()) {
            suggestions.add(recipe.outputItemId().toLowerCase(Locale.ROOT));
            SkyblockItem item = recipe.resolveOutputItem();
            if (item != null && !item.getDisplayName().isBlank()) {
                suggestions.add(item.getDisplayName());
            }
        }
        return SharedSuggestionProvider.suggest(suggestions, builder);
    };

    private CollectionAndCraftingCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        registerCollectionCommand(dispatcher, "collection");
        registerCollectionCommand(dispatcher, "collections");

        dispatcher.register(Commands.literal("recipes")
                .executes(ctx -> {
                    RecipeBookGui.open(ctx.getSource().getPlayerOrException());
                    return 1;
                }));

        registerRecipeCommand(dispatcher, "recipe");
        registerRecipeCommand(dispatcher, "viewrecipe");

        for (String craftAlias : List.of("craft", "wb", "workbench")) {
            dispatcher.register(Commands.literal(craftAlias)
                    .executes(ctx -> {
                        CraftingGui.open(ctx.getSource().getPlayerOrException());
                        return 1;
                    }));
        }

        dispatcher.register(Commands.literal("trades")
                .executes(ctx -> {
                    RecipeBookGui.openTrades(ctx.getSource().getPlayerOrException());
                    return 1;
                }));
    }

    private static void registerRecipeCommand(CommandDispatcher<CommandSourceStack> dispatcher, String literal) {
        dispatcher.register(Commands.literal(literal)
                .executes(ctx -> {
                    RecipeBookGui.open(ctx.getSource().getPlayerOrException());
                    return 1;
                })
                .then(Commands.argument("query", StringArgumentType.greedyString())
                        .suggests(RECIPE_SUGGESTIONS)
                        .executes(ctx -> openRecipeQuery(
                                ctx.getSource(),
                                StringArgumentType.getString(ctx, "query")
                        ))));
    }

    private static void registerCollectionCommand(CommandDispatcher<CommandSourceStack> dispatcher, String literal) {
        dispatcher.register(Commands.literal(literal)
                .executes(ctx -> {
                    CollectionsGui.open(ctx.getSource().getPlayerOrException());
                    return 1;
                })
                .then(Commands.argument("query", StringArgumentType.greedyString())
                        .suggests(COLLECTION_SUGGESTIONS)
                        .executes(ctx -> openCollectionQuery(
                                ctx.getSource(),
                                StringArgumentType.getString(ctx, "query")
                        ))));
    }

    private static int openCollectionQuery(CommandSourceStack source, String rawQuery)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        CollectionRegistry.loadDefaults();
        String trimmed = rawQuery == null ? "" : rawQuery.trim();
        if (trimmed.isEmpty()) {
            CollectionsGui.open(player);
            return 1;
        }

        CollectionCategory cat = CollectionCategory.fromId(trimmed);
        if (cat != null) {
            CollectionsGui.openCategory(player, cat);
            return 1;
        }

        String normalized = trimmed.toUpperCase(Locale.ROOT).replace(' ', '_');
        CollectionDef exact = CollectionRegistry.get(normalized);
        if (exact != null) {
            return openUnlockedCollection(source, player, exact);
        }

        List<CollectionDef> matches = CollectionRegistry.search(trimmed);
        if (!matches.isEmpty()) {
            return openUnlockedCollection(source, player, matches.getFirst());
        }

        source.sendFailure(Component.literal("Unknown collection or category: " + trimmed)
                .withStyle(ChatFormatting.RED));
        return 0;
    }

    private static int openUnlockedCollection(CommandSourceStack source, ServerPlayer player, CollectionDef def) {
        if (!CollectionsGui.isCollectionUnlocked(ProfileManager.getProfile(player), def)) {
            source.sendFailure(Component.literal("You have not unlocked this collection yet!")
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        CollectionsGui.openCollection(player, def);
        return 1;
    }

    private static int openRecipeQuery(CommandSourceStack source, String rawQuery)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        RecipeRegistry.loadDefaults();
        String trimmed = rawQuery == null ? "" : rawQuery.trim();
        if (trimmed.isEmpty()) {
            RecipeBookGui.open(player);
            return 1;
        }

        String normalized = trimmed.toUpperCase(Locale.ROOT).replace(' ', '_');
        SkyblockRecipe byId = RecipeRegistry.get(normalized);
        if (byId != null) {
            RecipeBookGui.openRecipe(player, byId);
            return 1;
        }

        SkyblockRecipe byOutput = RecipeRegistry.getPrimaryByOutputItem(normalized);
        if (byOutput != null) {
            RecipeBookGui.openRecipe(player, byOutput);
            return 1;
        }

        for (SkyblockRecipe recipe : RecipeRegistry.all()) {
            SkyblockItem item = recipe.resolveOutputItem();
            if (item != null && item.getDisplayName().equalsIgnoreCase(trimmed)) {
                RecipeBookGui.openRecipe(player, recipe);
                return 1;
            }
        }

        RecipeBookGui.openSearch(player, trimmed, 0);
        return 1;
    }
}
