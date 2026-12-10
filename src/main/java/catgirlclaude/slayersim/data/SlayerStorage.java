package catgirlclaude.slayersim.data;

import catgirlclaude.slayersim.slayer.SlayerType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Persistent per-player Slayer state: Auto-Slayer toggle, highest slain tier per boss,
 * RNG Meter stored XP &amp; selected drops, and active quest progress.
 */
public final class SlayerStorage {

    public enum SlayerQuestPhase {
        GATHERING_XP("gathering_xp"),
        BOSS_ACTIVE("boss_active"),
        BOSS_SLAIN("boss_slain"),
        FAILED("failed");

        public static final Codec<SlayerQuestPhase> CODEC = Codec.STRING.comapFlatMap(
                SlayerQuestPhase::fromIdResult,
                SlayerQuestPhase::getId
        );

        private final String id;

        SlayerQuestPhase(String id) {
            this.id = id;
        }

        public String getId() {
            return id;
        }

        public static SlayerQuestPhase fromId(String id) {
            if (id == null) {
                return null;
            }
            for (SlayerQuestPhase phase : values()) {
                if (phase.id.equalsIgnoreCase(id) || phase.name().equalsIgnoreCase(id)) {
                    return phase;
                }
            }
            return null;
        }

        private static DataResult<SlayerQuestPhase> fromIdResult(String id) {
            SlayerQuestPhase phase = fromId(id);
            if (phase == null) {
                return DataResult.error(() -> "Unknown SlayerQuestPhase '" + id + "'");
            }
            return DataResult.success(phase);
        }
    }

    public record ActiveQuest(
            SlayerType type,
            int tier,
            double combatXpProgress,
            SlayerQuestPhase phase
    ) {
        public static final Codec<ActiveQuest> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                SlayerType.CODEC.fieldOf("type").forGetter(ActiveQuest::type),
                Codec.INT.fieldOf("tier").forGetter(ActiveQuest::tier),
                Codec.DOUBLE.optionalFieldOf("combat_xp_progress", 0.0).forGetter(ActiveQuest::combatXpProgress),
                SlayerQuestPhase.CODEC.optionalFieldOf("phase", SlayerQuestPhase.GATHERING_XP).forGetter(ActiveQuest::phase)
        ).apply(instance, ActiveQuest::new));

        public ActiveQuest {
            tier = Math.clamp(tier, 1, 5);
            combatXpProgress = Math.max(0.0, combatXpProgress);
            phase = phase == null ? SlayerQuestPhase.GATHERING_XP : phase;
        }

        public ActiveQuest withCombatXpProgress(double nextProgress) {
            return new ActiveQuest(type, tier, Math.max(0.0, nextProgress), phase);
        }

        public ActiveQuest withPhase(SlayerQuestPhase nextPhase) {
            return new ActiveQuest(type, tier, combatXpProgress, nextPhase);
        }
    }

    public static final Codec<SlayerStorage> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("auto_slayer_enabled", false).forGetter(SlayerStorage::isAutoSlayerEnabled),
            Codec.unboundedMap(SlayerType.CODEC, Codec.INT).optionalFieldOf("highest_slain_tier", Map.of())
                    .forGetter(SlayerStorage::getHighestSlainTierMap),
            Codec.unboundedMap(SlayerType.CODEC, Codec.LONG).optionalFieldOf("rng_meter_xp", Map.of())
                    .forGetter(SlayerStorage::getRngMeterXpMap),
            Codec.unboundedMap(SlayerType.CODEC, Codec.STRING).optionalFieldOf("selected_rng_drop", Map.of())
                    .forGetter(SlayerStorage::getSelectedRngDropMap),
            ActiveQuest.CODEC.optionalFieldOf("active_quest").forGetter(s -> Optional.ofNullable(s.activeQuest))
    ).apply(instance, SlayerStorage::new));

    private boolean autoSlayerEnabled;
    private final EnumMap<SlayerType, Integer> highestSlainTier;
    private final EnumMap<SlayerType, Long> rngMeterXp;
    private final EnumMap<SlayerType, String> selectedRngDrop;
    private ActiveQuest activeQuest;

    public SlayerStorage(
            boolean autoSlayerEnabled,
            Map<SlayerType, Integer> highestSlainTier,
            Map<SlayerType, Long> rngMeterXp,
            Map<SlayerType, String> selectedRngDrop,
            Optional<ActiveQuest> activeQuest
    ) {
        this.autoSlayerEnabled = autoSlayerEnabled;
        this.highestSlainTier = new EnumMap<>(SlayerType.class);
        if (highestSlainTier != null) {
            highestSlainTier.forEach((k, v) -> {
                if (k != null && v != null && v > 0) {
                    this.highestSlainTier.put(k, Math.clamp(v, 0, 5));
                }
            });
        }
        this.rngMeterXp = new EnumMap<>(SlayerType.class);
        if (rngMeterXp != null) {
            rngMeterXp.forEach((k, v) -> {
                if (k != null && v != null && v > 0L) {
                    this.rngMeterXp.put(k, v);
                }
            });
        }
        this.selectedRngDrop = new EnumMap<>(SlayerType.class);
        if (selectedRngDrop != null) {
            selectedRngDrop.forEach((k, v) -> {
                if (k != null && v != null && !v.isBlank()) {
                    this.selectedRngDrop.put(k, v.trim().toUpperCase(Locale.ROOT));
                }
            });
        }
        this.activeQuest = activeQuest != null ? activeQuest.orElse(null) : null;
    }

    public static SlayerStorage empty() {
        return new SlayerStorage(false, Map.of(), Map.of(), Map.of(), Optional.empty());
    }

    public boolean isAutoSlayerEnabled() {
        return autoSlayerEnabled;
    }

    public void setAutoSlayerEnabled(boolean autoSlayerEnabled) {
        this.autoSlayerEnabled = autoSlayerEnabled;
    }

    public Map<SlayerType, Integer> getHighestSlainTierMap() {
        return Collections.unmodifiableMap(highestSlainTier);
    }

    public int getHighestSlainTier(SlayerType type) {
        if (type == null) {
            return 0;
        }
        return highestSlainTier.getOrDefault(type, 0);
    }

    public void recordSlainTier(SlayerType type, int tier) {
        if (type == null || tier <= 0) {
            return;
        }
        int clamped = Math.clamp(tier, 1, 5);
        highestSlainTier.merge(type, clamped, Math::max);
    }

    public void setHighestSlainTier(SlayerType type, int tier) {
        if (type == null) {
            return;
        }
        int clamped = Math.clamp(tier, 0, 5);
        if (clamped <= 0) {
            highestSlainTier.remove(type);
        } else {
            highestSlainTier.put(type, clamped);
        }
    }

    public Map<SlayerType, Long> getRngMeterXpMap() {
        return Collections.unmodifiableMap(rngMeterXp);
    }

    public long getRngMeterXp(SlayerType type) {
        if (type == null) {
            return 0L;
        }
        return rngMeterXp.getOrDefault(type, 0L);
    }

    public void setRngMeterXp(SlayerType type, long xp) {
        if (type == null) {
            return;
        }
        long clamped = Math.max(0L, xp);
        if (clamped == 0L) {
            rngMeterXp.remove(type);
        } else {
            rngMeterXp.put(type, clamped);
        }
    }

    public void addRngMeterXp(SlayerType type, long delta) {
        if (type == null || delta <= 0L) {
            return;
        }
        setRngMeterXp(type, getRngMeterXp(type) + delta);
    }

    public Map<SlayerType, String> getSelectedRngDropMap() {
        return Collections.unmodifiableMap(selectedRngDrop);
    }

    public String getSelectedRngDrop(SlayerType type) {
        if (type == null) {
            return "";
        }
        return selectedRngDrop.getOrDefault(type, "");
    }

    public void setSelectedRngDrop(SlayerType type, String dropId) {
        if (type == null) {
            return;
        }
        if (dropId == null || dropId.isBlank()) {
            selectedRngDrop.remove(type);
        } else {
            selectedRngDrop.put(type, dropId.trim().toUpperCase(Locale.ROOT));
        }
    }

    public ActiveQuest getActiveQuest() {
        return activeQuest;
    }

    public void setActiveQuest(ActiveQuest activeQuest) {
        this.activeQuest = activeQuest;
    }

    public void clearActiveQuest() {
        this.activeQuest = null;
    }
}
