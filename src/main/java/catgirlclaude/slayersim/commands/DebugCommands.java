package catgirlclaude.slayersim.commands;

import catgirlclaude.slayersim.combat.CombatXpManager;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.stats.PlayerVitals;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Locale;

/**
 * Developer and sandbox commands for inspecting stats, toggling combat verbosity,
 * setting Combat Skill levels, and testing the server-side GUI framework.
 */
public final class DebugCommands {

    private DebugCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("slayersim")
                .then(Commands.literal("stats")
                        .executes(ctx -> showStats(ctx.getSource())))
                .then(Commands.literal("verbose")
                        .executes(ctx -> toggleVerbose(ctx.getSource())))
                .then(Commands.literal("combat")
                        .then(Commands.argument("level", IntegerArgumentType.integer(0, CombatXpManager.MAX_LEVEL))
                                .executes(ctx -> setCombatLevel(
                                        ctx.getSource(),
                                        IntegerArgumentType.getInteger(ctx, "level")
                                ))))
                .then(Commands.literal("gui")
                        .executes(ctx -> openTestGui(ctx.getSource())))
        );
    }

    private static int showStats(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        StatBlock stats = StatPipeline.getStats(player);
        PlayerVitals.State vitals = PlayerVitals.getOrCreate(player, stats);
        int combatLevel = CombatXpManager.getLevelForXp(profile.getCombatXp());

        player.sendSystemMessage(Component.literal("--- SlayerSim Stats (Combat " + combatLevel + ") ---")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        player.sendSystemMessage(Component.literal(String.format(
                Locale.ROOT,
                "%s HP: %.0f/%.0f   %s Def: %.0f   %s Mana: %.0f/%.0f   %s Soulflow: %d",
                SkyblockIcons.HEALTH, vitals.getCurrentHealth(), stats.get(Stat.HEALTH),
                SkyblockIcons.DEFENSE, stats.get(Stat.DEFENSE),
                SkyblockIcons.INTELLIGENCE, vitals.getCurrentMana(), PlayerVitals.computeMaxMana(stats.get(Stat.INTELLIGENCE)),
                SkyblockIcons.SOULFLOW, profile.getSoulflow()
        )).withStyle(ChatFormatting.AQUA));
        player.sendSystemMessage(Component.literal(String.format(
                Locale.ROOT,
                "%s Str: %.0f   %s CC: %.0f%%   %s CD: %.0f%%   %s AtkSpd: %.0f%%   %s Fero: %.0f   %s Vit: %.0f",
                SkyblockIcons.STRENGTH, stats.get(Stat.STRENGTH),
                SkyblockIcons.CRIT_CHANCE, stats.get(Stat.CRIT_CHANCE),
                SkyblockIcons.CRIT_DAMAGE, stats.get(Stat.CRIT_DAMAGE),
                SkyblockIcons.ATTACK_SPEED, stats.get(Stat.BONUS_ATTACK_SPEED),
                SkyblockIcons.FEROCITY, stats.get(Stat.FEROCITY),
                SkyblockIcons.VITALITY, stats.get(Stat.VITALITY)
        )).withStyle(ChatFormatting.GRAY));
        return 1;
    }

    private static int toggleVerbose(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        boolean next = !profile.isVerboseCombat();
        profile.setVerboseCombat(next);
        player.sendSystemMessage(
                Component.literal("Verbose combat breakdown: ")
                        .withStyle(ChatFormatting.GRAY)
                        .append(Component.literal(next ? "ENABLED" : "DISABLED")
                                .withStyle(next ? ChatFormatting.GREEN : ChatFormatting.RED))
        );
        return 1;
    }

    private static int setCombatLevel(CommandSourceStack source, int level) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        profile.setCombatXp(CombatXpManager.getXpForLevel(level));
        StatPipeline.invalidate(player.getUUID());
        player.sendSystemMessage(Component.literal("Set Combat level to " + level)
                .withStyle(ChatFormatting.GREEN));
        return 1;
    }

    private static int openTestGui(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerGui gui = new ServerGui(3, Component.literal("SlayerSim Sandbox Check"));

        ItemStack statsBtn = new ItemStack(Items.NETHER_STAR);
        statsBtn.set(DataComponents.CUSTOM_NAME, Component.literal("View Stats").withStyle(ChatFormatting.GREEN));
        gui.setSlot(1, 4, statsBtn, (p, slot, action) -> {
            p.closeContainer();
            p.sendSystemMessage(Component.literal("ServerGui click registered: " + action).withStyle(ChatFormatting.AQUA));
        });
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
        return 1;
    }
}
