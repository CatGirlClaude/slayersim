package catgirlclaude.slayersim.stats;

import catgirlclaude.slayersim.data.SkyblockProfile;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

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
 * Tracks temporary stat buffs (e.g., Soulcry Ferocity) and heal-over-time effects
 * (e.g., Wand of Atonement) per player.
 */
public final class PlayerBuffManager {

    public record ActiveEffect(String id, String displayName, long remainingTicks) {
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
     * Applies flat stat bonuses granted by an active God Potion ({@code GOD_POTION_2}).
     */
    public static void contributeGodPotionStats(SkyblockProfile profile, StatPipeline.Accumulator acc) {
        if (profile == null || acc == null || !profile.hasGodPotionActive()) {
            return;
        }
        String src = "God Potion";
        StatModifierCategory cat = StatModifierCategory.POTION_EFFECT;
        acc.addFlat(Stat.HEALTH, 100.0, src, cat);
        acc.addFlat(Stat.DEFENSE, 66.0, src, cat);
        acc.addFlat(Stat.TRUE_DEFENSE, 20.0, src, cat);
        acc.addFlat(Stat.STRENGTH, 95.0, src, cat);
        acc.addFlat(Stat.CRIT_CHANCE, 25.0, src, cat);
        acc.addFlat(Stat.CRIT_DAMAGE, 80.0, src, cat);
        acc.addFlat(Stat.FEROCITY, 2.0, src, cat);
        acc.addFlat(Stat.INTELLIGENCE, 100.0, src, cat);
        acc.addFlat(Stat.SPEED, 220.0, src, cat);
        acc.addFlat(Stat.MAGIC_FIND, 88.0, src, cat);
        acc.addFlat(Stat.PET_GROWTH, 20.0, src, cat);
        acc.addFlat(Stat.HEALTH_REGEN, 50.0, src, cat);
        acc.addFlat(Stat.MINING_SPEED, 200.0, src, cat);
        acc.addFlat(Stat.MINING_FORTUNE, 25.0, src, cat);
        acc.addFlat(Stat.COMBAT_WISDOM, 20.0, src, cat);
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

    public static String formatDisplayName(String buffId) {
        if (buffId == null || buffId.isBlank()) {
            return "Unknown Effect";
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
     * Returns all unexpired active effects for {@code playerId} (including persistent profile effects
     * such as God Potion when {@code profile != null}), sorted by remaining ticks descending
     * and then display name ascending.
     */
    public static List<ActiveEffect> getActiveEffects(UUID playerId, long currentTick, SkyblockProfile profile) {
        if (playerId == null && (profile == null || !profile.hasGodPotionActive())) {
            return List.of();
        }
        Map<String, Long> remainingById = new LinkedHashMap<>();
        if (playerId != null) {
            List<StatBuff> statBuffs = STAT_BUFFS.get(playerId);
            if (statBuffs != null) {
                for (StatBuff buff : statBuffs) {
                    if (currentTick < buff.expiresAtTick()) {
                        long remaining = buff.expiresAtTick() - currentTick;
                        remainingById.merge(buff.buffId(), remaining, Math::max);
                    }
                }
            }
            List<HealOverTimeBuff> hotBuffs = HOT_BUFFS.get(playerId);
            if (hotBuffs != null) {
                for (HealOverTimeBuff hot : hotBuffs) {
                    if (currentTick < hot.expiresAtTick()) {
                        long remaining = hot.expiresAtTick() - currentTick;
                        remainingById.merge(hot.buffId(), remaining, Math::max);
                    }
                }
            }
        }
        if (profile != null && profile.hasGodPotionActive()) {
            remainingById.put("god_potion", profile.getGodPotionRemainingTicks());
        }
        if (remainingById.isEmpty()) {
            return List.of();
        }
        List<ActiveEffect> effects = new ArrayList<>(remainingById.size());
        for (Map.Entry<String, Long> entry : remainingById.entrySet()) {
            String id = entry.getKey();
            effects.add(new ActiveEffect(id, formatDisplayName(id), entry.getValue()));
        }
        effects.sort(Comparator.comparingLong(ActiveEffect::remainingTicks).reversed()
                .thenComparing(ActiveEffect::displayName));
        return List.copyOf(effects);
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
