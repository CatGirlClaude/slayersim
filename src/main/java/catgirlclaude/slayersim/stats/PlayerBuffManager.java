package catgirlclaude.slayersim.stats;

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

    public static void contributeToStats(UUID playerId, long currentTick, StatPipeline.Accumulator acc) {
        List<StatBuff> list = STAT_BUFFS.get(playerId);
        if (list == null || list.isEmpty()) {
            return;
        }
        for (StatBuff buff : list) {
            if (currentTick < buff.expiresAtTick()) {
                switch (buff.type()) {
                    case FLAT -> acc.addFlat(buff.stat(), buff.value(), "Buff:" + buff.buffId());
                    case ADDITIVE_PERCENT -> acc.addAdditivePercent(buff.stat(), buff.value(), "Buff:" + buff.buffId());
                    case MULTIPLICATIVE -> acc.addMultiplicative(buff.stat(), buff.value(), "Buff:" + buff.buffId());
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
        if (playerId == null) {
            return List.of();
        }
        Map<String, Long> remainingById = new LinkedHashMap<>();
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
