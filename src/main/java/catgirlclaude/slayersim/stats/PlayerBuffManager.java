package catgirlclaude.slayersim.stats;

import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks temporary stat buffs (e.g., Soulcry Ferocity), heal-over-time effects
 * (e.g., Wand of Atonement), and individual God Potion effects ({@link SkyblockPotionEffect})
 * per player, including Booster Cookie per-effect toggles and vanilla status effect sync.
 */
public final class PlayerBuffManager {

    private static final int VANILLA_EFFECT_REFRESH_TICKS = 300;

    public record ActiveEffect(
            String id,
            String displayName,
            long remainingTicks,
            SkyblockPotionEffect potionEffect,
            boolean enabled,
            ChatFormatting nameColor,
            List<Component> descriptionLines
    ) {
        public ActiveEffect(String id, String displayName, long remainingTicks) {
            this(id, displayName, remainingTicks, null, true, ChatFormatting.LIGHT_PURPLE, List.of());
        }
    }

    private record StatBuff(
            String buffId,
            Stat stat,
            double value,
            StatModifier.ModifierType type,
            long expiresAtTick
    ) {
    }

    private record HealOverTimeBuff(
            String buffId,
            double healPerSecond,
            long expiresAtTick,
            long nextHealTick
    ) {
    }

    private static final Map<UUID, List<StatBuff>> STAT_BUFFS = new ConcurrentHashMap<>();
    private static final Map<UUID, List<HealOverTimeBuff>> HOT_BUFFS = new ConcurrentHashMap<>();

    private PlayerBuffManager() {
    }

    public static void addStatBuff(
            UUID playerId,
            String buffId,
            Stat stat,
            double value,
            StatModifier.ModifierType type,
            long expiresAtTick
    ) {
        List<StatBuff> list = STAT_BUFFS.computeIfAbsent(playerId, k -> new ArrayList<>());
        list.removeIf(b -> b.buffId().equals(buffId));
        list.add(new StatBuff(buffId, stat, value, type, expiresAtTick));
        StatPipeline.invalidate(playerId);
    }

    public static void addHealOverTime(
            UUID playerId,
            String buffId,
            double healPerSecond,
            long currentTick,
            long durationTicks
    ) {
        List<HealOverTimeBuff> list = HOT_BUFFS.computeIfAbsent(playerId, k -> new ArrayList<>());
        list.removeIf(b -> b.buffId().equals(buffId));
        list.add(new HealOverTimeBuff(buffId, healPerSecond, currentTick + durationTicks, currentTick + 20L));
    }

    /**
     * Applies flat stat bonuses granted by each enabled {@link SkyblockPotionEffect}
     * while the player has an active God Potion ({@code GOD_POTION_2}).
     */
    public static void contributeGodPotionStats(SkyblockProfile profile, StatPipeline.Accumulator acc) {
        if (profile == null || acc == null || !profile.hasGodPotionActive()) {
            return;
        }
        StatModifierCategory cat = StatModifierCategory.POTION_EFFECT;
        for (SkyblockPotionEffect effect : SkyblockPotionEffect.values()) {
            if (!profile.isPotionEffectEnabled(effect)) {
                continue;
            }
            StatBlock bonuses = effect.getStatBonuses();
            for (Stat stat : Stat.values()) {
                double val = bonuses.get(stat);
                if (Math.abs(val) > 1e-6) {
                    acc.addFlat(stat, val, effect.getStatsBreakdownLabel(), cat, effect.getStatsBreakdownTag());
                }
            }
        }
    }

    public static void contributeToStats(UUID playerId, long currentTick, StatPipeline.Accumulator acc) {
        List<StatBuff> list = STAT_BUFFS.get(playerId);
        if (list == null || list.isEmpty()) {
            return;
        }
        for (StatBuff buff : list) {
            if (currentTick < buff.expiresAtTick()) {
                String src = formatDisplayName(buff.buffId());
                StatModifierCategory cat = "soulcry_ferocity".equals(buff.buffId())
                        ? StatModifierCategory.ITEM_ABILITY
                        : StatModifierCategory.POTION_EFFECT;
                switch (buff.type()) {
                    case FLAT -> acc.addFlat(buff.stat(), buff.value(), src, cat);
                    case ADDITIVE_PERCENT -> acc.addAdditivePercent(buff.stat(), buff.value(), src, cat);
                    case MULTIPLICATIVE -> acc.addMultiplicative(buff.stat(), buff.value(), src, cat);
                }
            }
        }
    }

    public static void tick(MinecraftServer server) {
        long now = server.getTickCount();

        for (Map.Entry<UUID, List<StatBuff>> entry : STAT_BUFFS.entrySet()) {
            List<StatBuff> buffs = entry.getValue();
            if (buffs.removeIf(b -> now >= b.expiresAtTick())) {
                StatPipeline.invalidate(entry.getKey());
            }
        }

        for (Map.Entry<UUID, List<HealOverTimeBuff>> entry : HOT_BUFFS.entrySet()) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null) {
                continue;
            }
            List<HealOverTimeBuff> list = entry.getValue();
            List<HealOverTimeBuff> updated = new ArrayList<>(list.size());
            Iterator<HealOverTimeBuff> it = list.iterator();
            while (it.hasNext()) {
                HealOverTimeBuff hot = it.next();
                if (now >= hot.expiresAtTick()) {
                    it.remove();
                    continue;
                }
                if (now >= hot.nextHealTick()) {
                    StatBlock stats = StatPipeline.getStats(player);
                    PlayerVitals.getOrCreate(player, stats).heal(hot.healPerSecond(), stats);
                    updated.add(new HealOverTimeBuff(hot.buffId(), hot.healPerSecond(), hot.expiresAtTick(), now + 20L));
                    it.remove();
                }
            }
            list.addAll(updated);
        }
    }

    public static boolean hasActiveEffect(SkyblockProfile profile, SkyblockPotionEffect effect) {
        return profile != null && effect != null && profile.hasGodPotionActive() && profile.isPotionEffectEnabled(effect);
    }

    public static double getBowDamageBonusPercent(SkyblockProfile profile) {
        return hasActiveEffect(profile, SkyblockPotionEffect.ARCHERY) ? 80.0 : 0.0;
    }

    public static double getBonusManaRegenPerSecond(SkyblockProfile profile) {
        return hasActiveEffect(profile, SkyblockPotionEffect.MANA) ? 9.6 : 0.0;
    }

    public static double computeDodgeChance(SkyblockProfile profile) {
        double missMultiplier = 1.0;
        if (hasActiveEffect(profile, SkyblockPotionEffect.DODGE)) {
            missMultiplier *= 0.6;
        }
        if (hasActiveEffect(profile, SkyblockPotionEffect.AGILITY)) {
            missMultiplier *= 0.6;
        }
        return 1.0 - missMultiplier;
    }

    public static double getConsumeAbsorptionAmount(SkyblockProfile profile) {
        if (profile == null) {
            return 0.0;
        }
        if (profile.isPotionEffectEnabled(SkyblockPotionEffect.ABSORPTION)
                || profile.isPotionEffectEnabled(SkyblockPotionEffect.ADRENALINE)) {
            return 375.0;
        }
        return 0.0;
    }

    /**
     * Returns the vanilla {@link MobEffects#JUMP_BOOST} amplifier to apply:
     * {@code 3} (Jump Boost IV) when {@link SkyblockPotionEffect#JUMP_BOOST} is active &amp; enabled,
     * {@code 2} (Jump Boost III) when only {@link SkyblockPotionEffect#RABBIT} is active &amp; enabled,
     * or {@code -1} when neither is active/enabled.
     */
    public static int computeTargetJumpBoostAmplifier(SkyblockProfile profile) {
        if (hasActiveEffect(profile, SkyblockPotionEffect.JUMP_BOOST)) {
            return 3;
        }
        if (hasActiveEffect(profile, SkyblockPotionEffect.RABBIT)) {
            return 2;
        }
        return -1;
    }

    public static void syncVanillaEffects(ServerPlayer player, SkyblockProfile profile) {
        if (player == null) {
            return;
        }
        syncSingleVanillaEffect(player, MobEffects.JUMP_BOOST, computeTargetJumpBoostAmplifier(profile));
        syncSingleVanillaEffect(player, MobEffects.HASTE,
                hasActiveEffect(profile, SkyblockPotionEffect.HASTE) ? 3 : -1);
        syncSingleVanillaEffect(player, MobEffects.FIRE_RESISTANCE,
                hasActiveEffect(profile, SkyblockPotionEffect.FIRE_RESISTANCE) ? 0 : -1);
        syncSingleVanillaEffect(player, MobEffects.NIGHT_VISION,
                hasActiveEffect(profile, SkyblockPotionEffect.NIGHT_VISION) ? 0 : -1);
        syncSingleVanillaEffect(player, MobEffects.WATER_BREATHING,
                hasActiveEffect(profile, SkyblockPotionEffect.WATER_BREATHING) ? 0 : -1);
    }

    private static void syncSingleVanillaEffect(ServerPlayer player, Holder<MobEffect> effect, int targetAmplifier) {
        MobEffectInstance existing = player.getEffect(effect);
        if (targetAmplifier < 0) {
            if (existing != null) {
                player.removeEffect(effect);
            }
            return;
        }
        // Vanilla addEffect ignores a lower amplifier if a higher amplifier is still active;
        // remove first whenever the amplifier changes (e.g., Jump Boost IV -> Rabbit VI).
        if (existing != null && existing.getAmplifier() != targetAmplifier) {
            player.removeEffect(effect);
        }
        player.addEffect(new MobEffectInstance(effect, VANILLA_EFFECT_REFRESH_TICKS, targetAmplifier, true, false, false));
    }

    public static String formatDisplayName(String buffId) {
        if (buffId == null || buffId.isBlank()) {
            return "Unknown Effect";
        }
        SkyblockPotionEffect potion = SkyblockPotionEffect.fromId(buffId);
        if (potion != null) {
            return potion.getDisplayName();
        }
        return switch (buffId) {
            case "soulcry_ferocity" -> "Soulcry";
            case "wand_heal" -> "Huge Heal";
            case "god_potion" -> "God Potion";
            default -> {
                String[] parts = buffId.split("_");
                StringBuilder sb = new StringBuilder();
                for (String part : parts) {
                    if (part.isEmpty()) {
                        continue;
                    }
                    if (!sb.isEmpty()) {
                        sb.append(' ');
                    }
                    sb.append(Character.toUpperCase(part.charAt(0)));
                    if (part.length() > 1) {
                        sb.append(part.substring(1).toLowerCase(Locale.ROOT));
                    }
                }
                yield sb.isEmpty() ? "Unknown Effect" : sb.toString();
            }
        };
    }

    /**
     * Returns all unexpired active effects for {@code playerId}, sorted by remaining ticks descending
     * and then display name ascending.
     */
    public static List<ActiveEffect> getActiveEffects(UUID playerId, long currentTick) {
        return getActiveEffects(playerId, currentTick, null);
    }

    /**
     * Returns all unexpired active effects for {@code playerId} (including each individual
     * {@link SkyblockPotionEffect} when God Potion is active on {@code profile}), sorted by
     * remaining ticks descending and then display name ascending.
     */
    public static List<ActiveEffect> getActiveEffects(UUID playerId, long currentTick, SkyblockProfile profile) {
        if (playerId == null && (profile == null || !profile.hasGodPotionActive())) {
            return List.of();
        }
        Map<String, Long> tempRemainingById = new LinkedHashMap<>();
        if (playerId != null) {
            List<StatBuff> statBuffs = STAT_BUFFS.get(playerId);
            if (statBuffs != null) {
                for (StatBuff buff : statBuffs) {
                    if (currentTick < buff.expiresAtTick()) {
                        long remaining = buff.expiresAtTick() - currentTick;
                        tempRemainingById.merge(buff.buffId(), remaining, Math::max);
                    }
                }
            }
            List<HealOverTimeBuff> hotBuffs = HOT_BUFFS.get(playerId);
            if (hotBuffs != null) {
                for (HealOverTimeBuff hot : hotBuffs) {
                    if (currentTick < hot.expiresAtTick()) {
                        long remaining = hot.expiresAtTick() - currentTick;
                        tempRemainingById.merge(hot.buffId(), remaining, Math::max);
                    }
                }
            }
        }

        List<ActiveEffect> effects = new ArrayList<>();
        for (Map.Entry<String, Long> entry : tempRemainingById.entrySet()) {
            String id = entry.getKey();
            effects.add(new ActiveEffect(
                    id,
                    formatDisplayName(id),
                    entry.getValue(),
                    null,
                    true,
                    ChatFormatting.LIGHT_PURPLE,
                    temporaryDescriptionLines(id)
            ));
        }

        if (profile != null && profile.hasGodPotionActive()) {
            long godTicks = profile.getGodPotionRemainingTicks();
            for (SkyblockPotionEffect pe : SkyblockPotionEffect.values()) {
                effects.add(new ActiveEffect(
                        pe.getId(),
                        pe.getDisplayName(),
                        godTicks,
                        pe,
                        profile.isPotionEffectEnabled(pe),
                        pe.getNameColor(),
                        pe.getDescriptionLines()
                ));
            }
        }

        if (effects.isEmpty()) {
            return List.of();
        }
        effects.sort(Comparator.comparingLong(ActiveEffect::remainingTicks).reversed()
                .thenComparing(ActiveEffect::displayName));
        return List.copyOf(effects);
    }

    private static List<Component> temporaryDescriptionLines(String buffId) {
        return switch (buffId) {
            case "soulcry_ferocity" -> List.of(
                    MenuIcons.plain("Active item ability buff from", ChatFormatting.GRAY),
                    MenuIcons.plain("Voidedge / Vorpal / Atomsplit Katana.", ChatFormatting.GRAY)
            );
            case "wand_heal" -> List.of(
                    MenuIcons.plain("Restores Health every second.", ChatFormatting.GRAY)
            );
            default -> List.of();
        };
    }

    public static void clearPlayer(UUID playerId) {
        STAT_BUFFS.remove(playerId);
        HOT_BUFFS.remove(playerId);
    }

    public static void clearAll() {
        STAT_BUFFS.clear();
        HOT_BUFFS.clear();
    }
}
