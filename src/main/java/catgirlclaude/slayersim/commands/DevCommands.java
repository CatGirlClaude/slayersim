package catgirlclaude.slayersim.commands;

import catgirlclaude.slayersim.data.PlayerProfiles;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.data.StashStorage;
import catgirlclaude.slayersim.stats.PlayerBuffManager;
import catgirlclaude.slayersim.stats.PlayerVitals;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatModifier;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.TabListManager;
import catgirlclaude.slayersim.world.IslandId;
import catgirlclaude.slayersim.world.ProtectionRegion;
import catgirlclaude.slayersim.world.RegionFlag;
import catgirlclaude.slayersim.world.WorldGuardManager;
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
                .then(Commands.literal("printstash")
                        .executes(ctx -> printStash(ctx.getSource())))
                .then(Commands.literal("printregion")
                        .executes(ctx -> printRegion(ctx.getSource())))
                .then(Commands.literal("printprofiles")
                        .executes(ctx -> printProfiles(ctx.getSource())))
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
                "Vanilla HP: %.2f / %.2f | invulnerableTime=%d | sbInvulnUntil=%d | dmgInvulnUntil=%d",
                player.getHealth(), player.getMaxHealth(),
                player.invulnerableTime, vitals.getInvulnerableUntilTick(),
                vitals.getDamageInvulnerableUntilTick()
        )).withStyle(ChatFormatting.GRAY));
        return 1;
    }

    private static int printEffects(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        long tick = player.level().getServer().getTickCount();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        List<PlayerBuffManager.ActiveEffect> effects = PlayerBuffManager.getActiveEffects(player.getUUID(), tick, profile);

        player.sendSystemMessage(Component.literal("=== /dev printeffects (" + effects.size() + ") ===")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        if (effects.isEmpty()) {
            player.sendSystemMessage(Component.literal(" No active effects.").withStyle(ChatFormatting.GRAY));
            return 1;
        }
        for (PlayerBuffManager.ActiveEffect effect : effects) {
            String suffix = effect.enabled() ? "" : " [DISABLED]";
            player.sendSystemMessage(Component.literal(String.format(
                    Locale.ROOT,
                    " %s (%s): %s (%d ticks)%s",
                    effect.displayName(), effect.id(),
                    TabListManager.formatEffectDuration(effect.remainingTicks()),
                    effect.remainingTicks(),
                    suffix
            )).withStyle(effect.enabled() ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.RED));
        }
        return 1;
    }

    private static int printStash(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        StashStorage stash = ProfileManager.getProfile(player).getStashStorage();
        player.sendSystemMessage(Component.literal(String.format(
                Locale.ROOT,
                "=== /dev printstash (materials=%,d [%d types], items=%,d [%d stacks]) ===",
                stash.totalMaterialCount(), stash.materialTypeCount(),
                stash.totalItemCount(), stash.itemEntryCount()
        )).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        if (stash.isEmpty()) {
            player.sendSystemMessage(Component.literal(" Stash is empty.").withStyle(ChatFormatting.GRAY));
            return 1;
        }
        stash.getMaterialCounts().forEach((id, count) ->
                player.sendSystemMessage(Component.literal(String.format(Locale.ROOT, " [MAT] %s x%,d", id, count))
                        .withStyle(ChatFormatting.GREEN)));
        var items = stash.getItems();
        for (int i = 0; i < items.size(); i++) {
            var stack = items.get(i);
            player.sendSystemMessage(Component.literal(String.format(
                    Locale.ROOT, " [ITEM #%d] %s x%d", i, stack.getHoverName().getString(), stack.getCount()))
                    .withStyle(ChatFormatting.AQUA));
        }
        return 1;
    }

    private static int printRegion(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        IslandId island = IslandId.fromDimension(player.level().dimension());
        var pos = player.blockPosition();
        List<ProtectionRegion> regions = WorldGuardManager.getRegionsAt(island, pos);
        player.sendSystemMessage(Component.literal(String.format(
                Locale.ROOT,
                "=== /dev printregion (island=%s, pos=%d,%d,%d, bypassing=%s) ===",
                island != null ? island.getId() : "none",
                pos.getX(), pos.getY(), pos.getZ(),
                WorldGuardManager.isBypassing(player)
        )).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        if (regions.isEmpty()) {
            player.sendSystemMessage(Component.literal(" Matching regions: none").withStyle(ChatFormatting.GRAY));
        } else {
            for (ProtectionRegion region : regions) {
                player.sendSystemMessage(Component.literal(String.format(
                        Locale.ROOT,
                        " Region '%s' (priority=%d, global=%s)",
                        region.getId(), region.getPriority(), region.isGlobal()
                )).withStyle(ChatFormatting.AQUA));
            }
        }
        for (RegionFlag flag : RegionFlag.values()) {
            RegionFlag.FlagState state = WorldGuardManager.evaluateFlag(island, pos, flag);
            player.sendSystemMessage(Component.literal("  " + flag.getId() + ": ")
                    .withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(state.name())
                            .withStyle(state == RegionFlag.FlagState.ALLOW ? ChatFormatting.GREEN : ChatFormatting.RED)));
        }
        return 1;
    }

    private static int printProfiles(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        PlayerProfiles accounts = ProfileManager.getAccounts(player);
        int activeSlot = accounts.getActiveSlot();
        player.sendSystemMessage(Component.literal(String.format(
                Locale.ROOT,
                "=== /dev printprofiles (%d/%d, active=#%d) ===",
                accounts.getProfileCount(), accounts.getMaxSlots(), activeSlot + 1
        )).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        for (int i = 0; i < accounts.getMaxSlots(); i++) {
            SkyblockProfile p = accounts.getProfileAt(i);
            if (p == null) {
                player.sendSystemMessage(Component.literal(" Slot #" + (i + 1) + ": <empty>")
                        .withStyle(ChatFormatting.DARK_GRAY));
            } else {
                boolean active = i == activeSlot;
                player.sendSystemMessage(Component.literal(String.format(
                        Locale.ROOT,
                        " Slot #%d: %s (%s) | id=%s | snapshotItems=%d | purse=%.1f%s",
                        i + 1,
                        p.getFormattedDisplayName(),
                        p.getProfileMode().getId(),
                        p.getProfileId(),
                        p.getInventorySnapshot().countNonEmptyItems(),
                        p.getPurse(),
                        active ? " [ACTIVE]" : ""
                )).withStyle(active ? ChatFormatting.GREEN : ChatFormatting.AQUA));
            }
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
