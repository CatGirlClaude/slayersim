package catgirlclaude.slayersim.stats;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks temporary stat buffs (e.g., Soulcry Ferocity) and heal-over-time effects
 * (e.g., Wand of Atonement) per player.
 */
public final class PlayerBuffManager {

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

    public static void clearPlayer(UUID playerId) {
        STAT_BUFFS.remove(playerId);
        HOT_BUFFS.remove(playerId);
    }

    public static void clearAll() {
        STAT_BUFFS.clear();
        HOT_BUFFS.clear();
    }
}
