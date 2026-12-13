package catgirlclaude.slayersim.commands;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.StashManager;
import catgirlclaude.slayersim.data.StashStorage;
import catgirlclaude.slayersim.ui.menu.StashGui;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Stash commands:
 * <ul>
 *     <li>{@code /pickupstash [materials|items|sacks]}</li>
 *     <li>{@code /viewstash [material|materials|item|items]}</li>
 *     <li>{@code /clearstash [confirm]}</li>
 * </ul>
 */
public final class StashCommands {

    private StashCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pickupstash")
                .executes(ctx -> {
                    StashManager.pickupStash(ctx.getSource().getPlayerOrException(), StashManager.PickupFilter.ALL);
                    return 1;
                })
                .then(Commands.literal("materials").executes(ctx -> {
                    StashManager.pickupStash(ctx.getSource().getPlayerOrException(), StashManager.PickupFilter.MATERIALS);
                    return 1;
                }))
                .then(Commands.literal("items").executes(ctx -> {
                    StashManager.pickupStash(ctx.getSource().getPlayerOrException(), StashManager.PickupFilter.ITEMS);
                    return 1;
                }))
                .then(Commands.literal("sacks").executes(ctx -> {
                    StashManager.insertMaterialStashIntoSacks(ctx.getSource().getPlayerOrException());
                    return 1;
                })));

        dispatcher.register(Commands.literal("viewstash")
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    StashStorage stash = ProfileManager.getProfile(player).getStashStorage();
                    StashGui.Tab defaultTab = stash.materialTypeCount() > 0 || stash.itemEntryCount() == 0
                            ? StashGui.Tab.MATERIALS
                            : StashGui.Tab.ITEMS;
                    StashGui.open(player, defaultTab, 0);
                    return 1;
                })
                .then(Commands.literal("material").executes(ctx -> {
                    StashGui.open(ctx.getSource().getPlayerOrException(), StashGui.Tab.MATERIALS, 0);
                    return 1;
                }))
                .then(Commands.literal("materials").executes(ctx -> {
                    StashGui.open(ctx.getSource().getPlayerOrException(), StashGui.Tab.MATERIALS, 0);
                    return 1;
                }))
                .then(Commands.literal("item").executes(ctx -> {
                    StashGui.open(ctx.getSource().getPlayerOrException(), StashGui.Tab.ITEMS, 0);
                    return 1;
                }))
                .then(Commands.literal("items").executes(ctx -> {
                    StashGui.open(ctx.getSource().getPlayerOrException(), StashGui.Tab.ITEMS, 0);
                    return 1;
                })));

        dispatcher.register(Commands.literal("clearstash")
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    StashStorage stash = ProfileManager.getProfile(player).getStashStorage();
                    if (stash.isEmpty()) {
                        player.sendSystemMessage(Component.literal("Your stash is already empty!").withStyle(ChatFormatting.GRAY));
                        return 1;
                    }
                    player.sendSystemMessage(Component.literal("WARNING: This will permanently delete all items in your stash! ")
                            .withStyle(ChatFormatting.RED)
                            .append(Component.literal("[CLICK TO CONFIRM]")
                                    .withStyle(s -> s.withColor(ChatFormatting.DARK_RED).withBold(true)
                                            .withClickEvent(new ClickEvent.RunCommand("/clearstash confirm")))));
                    return 1;
                })
                .then(Commands.literal("confirm").executes(ctx -> {
                    StashManager.clearStash(ctx.getSource().getPlayerOrException());
                    return 1;
                })));
    }
}
