package catgirlclaude.slayersim.ui;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.stats.PlayerVitals;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Renders the Hypixel SkyBlock Action Bar HUD:
 * {@code <HP>/<MaxHP>❤   <Defense>❈ Defense   <Mana>/<MaxMana>✎}
 * with temporary center notices when casting item abilities.
 */
public final class ActionBarManager {

    public static final int SKILL_XP_NOTICE_TICKS = 30;

    private record AbilityOverride(Component message, long expiresAtTick) {
    }

    private static final Map<UUID, AbilityOverride> OVERRIDES = new ConcurrentHashMap<>();

    private ActionBarManager() {
    }

    public static void showAbilityNotice(ServerPlayer player, Component notice, int durationTicks) {
        long now = player.level().getServer().getTickCount();
        OVERRIDES.put(player.getUUID(), new AbilityOverride(notice, now + Math.max(1, durationTicks)));
        sendNow(player, StatPipeline.getStats(player), ProfileManager.getProfile(player));
    }

    public static void showSkillXpNotice(ServerPlayer player, SkillType skill, double gainedXp, double totalSkillXp) {
        if (player == null || skill == null || gainedXp <= 0.0) {
            return;
        }
        showAbilityNotice(player, formatSkillXpNotice(skill, gainedXp, totalSkillXp), SKILL_XP_NOTICE_TICKS);
    }

    public static Component formatSkillXpNotice(SkillType skill, double gainedXp, double totalSkillXp) {
        int level = skill.getLevelForXp(totalSkillXp);
        if (level >= skill.getMaxLevel()) {
            double overflow = skill.getOverflowXp(totalSkillXp);
            return Component.literal(String.format(
                    Locale.ROOT,
                    "+%.1f %s (%,.0f/0)",
                    gainedXp,
                    skill.getDisplayName(),
                    overflow
            )).withStyle(ChatFormatting.DARK_AQUA);
        }
        double currentLevelStart = skill.getXpForLevel(level);
        double nextLevelStart = skill.getXpForLevel(level + 1);
        double progress = Math.max(0.0, totalSkillXp - currentLevelStart);
        double required = Math.max(1.0, nextLevelStart - currentLevelStart);
        return Component.literal(String.format(
                Locale.ROOT,
                "+%.1f %s (%,.0f/%,.0f)",
                gainedXp,
                skill.getDisplayName(),
                progress,
                required
        )).withStyle(ChatFormatting.DARK_AQUA);
    }

    public static void tick(ServerPlayer player, StatBlock stats, SkyblockProfile profile) {
        long now = player.level().getServer().getTickCount();
        if (now % 5L != 0L) {
            return;
        }
        sendNow(player, stats, profile);
    }

    public static void sendNow(ServerPlayer player, StatBlock stats, SkyblockProfile profile) {
        long now = player.level().getServer().getTickCount();
        AbilityOverride override = OVERRIDES.get(player.getUUID());
        Component center = null;
        if (override != null) {
            if (now < override.expiresAtTick()) {
                center = override.message();
            } else {
                OVERRIDES.remove(player.getUUID());
            }
        }

        PlayerVitals.State vitals = PlayerVitals.getOrCreate(player, stats);
        double maxHp = Math.max(1.0, stats.get(Stat.HEALTH));
        int maxMana = PlayerVitals.computeMaxMana(stats.get(Stat.INTELLIGENCE));

        Component bar = formatActionBar(
                vitals.getCurrentHealth(),
                maxHp,
                stats.get(Stat.DEFENSE),
                vitals.getCurrentMana(),
                maxMana,
                vitals.getOverflowMana(),
                profile.getSoulflow(),
                center
        );
        player.sendSystemMessage(bar, true);
    }

    public static Component formatActionBar(
            double hp,
            double maxHp,
            double defense,
            double mana,
            double maxMana,
            double overflowMana,
            int soulflow,
            Component centerOverride
    ) {
        return formatActionBar(
                hp,
                maxHp,
                defense,
                (int) Math.floor(Math.max(0.0, mana)),
                (int) Math.floor(Math.max(0.0, maxMana)),
                (int) Math.floor(Math.max(0.0, overflowMana)),
                soulflow,
                centerOverride
        );
    }

    public static Component formatActionBar(
            double hp,
            double maxHp,
            double defense,
            int mana,
            int maxMana,
            int overflowMana,
            int soulflow,
            Component centerOverride
    ) {
        MutableComponent out = Component.literal(String.format(
                Locale.ROOT,
                "%,.0f/%,.0f%s",
                Math.ceil(Math.max(0.0, hp)),
                Math.ceil(Math.max(1.0, maxHp)),
                SkyblockIcons.HEALTH
        )).withStyle(ChatFormatting.RED);

        out.append(Component.literal("     "));
        if (centerOverride != null) {
            out.append(centerOverride);
        } else {
            out.append(Component.literal(String.format(
                    Locale.ROOT,
                    "%,.0f%s Defense",
                    Math.max(0.0, defense),
                    SkyblockIcons.DEFENSE
            )).withStyle(ChatFormatting.GREEN));
        }

        out.append(Component.literal("     "));
        out.append(Component.literal(String.format(
                Locale.ROOT,
                "%,d/%,d%s Mana",
                Math.max(0, mana),
                Math.max(1, maxMana),
                SkyblockIcons.INTELLIGENCE
        )).withStyle(ChatFormatting.AQUA));

        if (overflowMana >= 1) {
            out.append(Component.literal(String.format(
                    Locale.ROOT,
                    " %,d%s",
                    overflowMana,
                    SkyblockIcons.OVERFLOW_MANA
            )).withStyle(ChatFormatting.DARK_AQUA));
        }

        return out;
    }

    public static void clearPlayer(UUID playerId) {
        OVERRIDES.remove(playerId);
    }

    public static void clearAll() {
        OVERRIDES.clear();
    }
}
