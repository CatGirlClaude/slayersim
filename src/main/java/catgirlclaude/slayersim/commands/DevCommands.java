package catgirlclaude.slayersim.commands;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.stats.PlayerBuffManager;
import catgirlclaude.slayersim.stats.PlayerVitals;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatModifier;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.TabListManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Developer diagnostic commands under {@code /dev}.
 */
public final class DevCommands {

    private static final SuggestionProvider<CommandSourceStack> STAT_NAMES = (ctx, builder) ->
            SharedSuggestionProvider.suggest(
                    Arrays.stream(Stat.values()).map(s -> s.name().toLowerCase(Locale.ROOT)),
                    builder
            );

    private DevCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("dev")
                .then(Commands.literal("printstats")
                        .executes(ctx -> printStats(ctx.getSource()))
                        .then(Commands.argument("stat", StringArgumentType.word())
                                .suggests(STAT_NAMES)
                                .executes(ctx -> printSingleStat(
                                        ctx.getSource(),
                                        StringArgumentType.getString(ctx, "stat")
                                ))))
                .then(Commands.literal("printvitals")
                        .executes(ctx -> printVitals(ctx.getSource())))
                .then(Commands.literal("printeffects")
                        .executes(ctx -> printEffects(ctx.getSource())))
        );
    }

    private static int printStats(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        StatPipeline.DetailedStats detailed = StatPipeline.computeDetailed(player);
        StatBlock stats = detailed.stats();
        PlayerVitals.State vitals = PlayerVitals.getOrCreate(player, stats);
        int maxMana = PlayerVitals.computeMaxMana(stats.get(Stat.INTELLIGENCE));
        double maxHp = Math.max(1.0, stats.get(Stat.HEALTH));
        double effectiveSpeedCap = Stat.SPEED.getMaxValue() + detailed.speedCapBonus();

        player.sendSystemMessage(Component.literal("=== /dev printstats (" + player.getName().getString() + ") ===")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        player.sendSystemMessage(Component.literal(String.format(
                Locale.ROOT,
                "HP: %.2f / %.2f (vanilla %.1f / %.1f) | Abs: %.2f | Mana (int): %d / %d (raw Intel=%.2f) | Overflow: %d | Soulflow: %d | SpeedCap: %.0f",
                vitals.getCurrentHealth(), maxHp,
                player.getHealth(), player.getMaxHealth(),
                vitals.getAbsorption(),
                vitals.getCurrentMana(), maxMana, stats.get(Stat.INTELLIGENCE),
                vitals.getOverflowMana(),
                profile.getSoulflow(),
                effectiveSpeedCap
        )).withStyle(ChatFormatting.AQUA));

        for (Stat stat : Stat.values()) {
            StatPipeline.StatEntry entry = detailed.entry(stat);
            String suffix = stat.isPercentage() ? "%" : "";
            boolean modified = entry.flat() != 0.0
                    || entry.additivePercent() != 0.0
                    || entry.multiplicative() != 1.0
                    || !entry.modifiers().isEmpty();

            var line = Component.literal(String.format(
                    Locale.ROOT,
                    " %s %s: %.2f%s",
                    stat.getIcon(), stat.getDisplayName(), entry.finalValue(), suffix
            )).withStyle(stat.getColor());

            if (modified) {
                line.append(Component.literal(String.format(
                        Locale.ROOT,
                        " (base=%.2f, flat=%+.2f, add=%+.2f%%, mult=%.3fx, preClamp=%.2f, mods=%d)",
                        entry.base(), entry.flat(), entry.additivePercent(), entry.multiplicative(),
                        entry.preClamp(), entry.modifiers().size()
                )).withStyle(ChatFormatting.DARK_GRAY));
            } else {
                line.append(Component.literal(" (base)").withStyle(ChatFormatting.DARK_GRAY));
            }
            player.sendSystemMessage(line);
        }
        return 1;
    }

    private static int printSingleStat(CommandSourceStack source, String rawStat)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Stat target = parseStat(rawStat);
        if (target == null) {
            source.sendFailure(Component.literal("Unknown stat: " + rawStat));
            return 0;
        }
        StatPipeline.DetailedStats detailed = StatPipeline.computeDetailed(player);
        StatPipeline.StatEntry entry = detailed.entry(target);
        String suffix = target.isPercentage() ? "%" : "";

        player.sendSystemMessage(Component.literal(String.format(
                Locale.ROOT,
                "=== /dev printstats %s (%s %s) ===",
                target.name(), target.getIcon(), target.getDisplayName()
        )).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        player.sendSystemMessage(Component.literal(String.format(
                Locale.ROOT,
                "Final: %.2f%s | Base: %.2f | Flat: %+.2f | Add: %+.2f%% | Mult: %.4fx | PreClamp: %.2f",
                entry.finalValue(), suffix, entry.base(), entry.flat(),
                entry.additivePercent(), entry.multiplicative(), entry.preClamp()
        )).withStyle(ChatFormatting.AQUA));

        if (entry.modifiers().isEmpty()) {
            player.sendSystemMessage(Component.literal(" (no modifiers)").withStyle(ChatFormatting.GRAY));
        } else {
            for (StatModifier mod : entry.modifiers()) {
                player.sendSystemMessage(Component.literal(String.format(
                        Locale.ROOT,
                        "  [%s] %s -> %+.4f",
                        mod.type().name(), mod.source(), mod.value()
                )).withStyle(ChatFormatting.GRAY));
            }
        }
        return 1;
    }

    private static int printVitals(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        StatBlock stats = StatPipeline.getStats(player);
        PlayerVitals.State vitals = PlayerVitals.getOrCreate(player, stats);
        long tick = player.level().getServer().getTickCount();
        int maxMana = PlayerVitals.computeMaxMana(stats.get(Stat.INTELLIGENCE));

        player.sendSystemMessage(Component.literal("=== /dev printvitals (tick=" + tick + ") ===")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        player.sendSystemMessage(Component.literal(String.format(
                Locale.ROOT,
                "SkyBlock HP: %.2f / %.2f | Abs: %.2f | HealMult: %.2fx",
                vitals.getCurrentHealth(), stats.get(Stat.HEALTH), vitals.getAbsorption(), vitals.getHealMultiplier()
        )).withStyle(ChatFormatting.RED));
        player.sendSystemMessage(Component.literal(String.format(
                Locale.ROOT,
                "SkyBlock Mana (int): %d / %d (regen/s=%d) | Overflow (int): %d | Soulflow: %d",
                vitals.getCurrentMana(), maxMana,
                PlayerVitals.computeNaturalManaRegen(maxMana),
                vitals.getOverflowMana(),
                profile.getSoulflow()
        )).withStyle(ChatFormatting.AQUA));
        player.sendSystemMessage(Component.literal(String.format(
                Locale.ROOT,
                "Vanilla HP: %.2f / %.2f | invulnerableTime=%d | sbInvulnUntil=%d",
                player.getHealth(), player.getMaxHealth(),
                player.invulnerableTime, vitals.getInvulnerableUntilTick()
        )).withStyle(ChatFormatting.GRAY));
        return 1;
    }

    private static int printEffects(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        long tick = player.level().getServer().getTickCount();
        List<PlayerBuffManager.ActiveEffect> effects = PlayerBuffManager.getActiveEffects(player.getUUID(), tick);

        player.sendSystemMessage(Component.literal("=== /dev printeffects (" + effects.size() + ") ===")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        if (effects.isEmpty()) {
            player.sendSystemMessage(Component.literal(" No active effects.").withStyle(ChatFormatting.GRAY));
            return 1;
        }
        for (PlayerBuffManager.ActiveEffect effect : effects) {
            player.sendSystemMessage(Component.literal(String.format(
                    Locale.ROOT,
                    " %s (%s): %s (%d ticks)",
                    effect.displayName(), effect.id(),
                    TabListManager.formatEffectDuration(effect.remainingTicks()),
                    effect.remainingTicks()
            )).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        return 1;
    }

    private static Stat parseStat(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT).replace('-', '_');
        for (Stat s : Stat.values()) {
            if (s.name().equalsIgnoreCase(normalized) || s.getDisplayName().replace(" ", "_").equalsIgnoreCase(normalized)) {
                return s;
            }
        }
        return null;
    }
}
