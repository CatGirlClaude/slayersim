package catgirlclaude.slayersim.data;

import catgirlclaude.slayersim.stats.TuningStat;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Persistent storage for a player's Accessory Bag, selected Maxwell Power Stone,
 * Tuning Points, and optional sandbox Magical Power override.
 */
public final class AccessoryBag {

    public static final Codec<AccessoryBag> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.listOf().optionalFieldOf("accessories", List.of()).forGetter(AccessoryBag::getAccessoryIds),
            Codec.INT.optionalFieldOf("sandbox_mp_override").forGetter(AccessoryBag::getSandboxMagicalPowerOverride),
            Codec.STRING.optionalFieldOf("power_stone", "hurtful").forGetter(AccessoryBag::getSelectedPowerStone),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("tuning_points", Map.of()).forGetter(AccessoryBag::getTuningPoints),
            Codec.unboundedMap(Codec.STRING, Codec.unboundedMap(Codec.STRING, Codec.INT))
                    .optionalFieldOf("tuning_templates", Map.of())
                    .forGetter(AccessoryBag::getTuningTemplates)
    ).apply(instance, AccessoryBag::new));

    private final List<String> accessoryIds;
    private Optional<Integer> sandboxMagicalPowerOverride;
    private String selectedPowerStone;
    private final Map<String, Integer> tuningPoints;
    private final Map<String, Map<String, Integer>> tuningTemplates;

    public AccessoryBag(
            List<String> accessoryIds,
            Optional<Integer> sandboxMagicalPowerOverride,
            String selectedPowerStone,
            Map<String, Integer> tuningPoints
    ) {
        this(accessoryIds, sandboxMagicalPowerOverride, selectedPowerStone, tuningPoints, Map.of());
    }

    public AccessoryBag(
            List<String> accessoryIds,
            Optional<Integer> sandboxMagicalPowerOverride,
            String selectedPowerStone,
            Map<String, Integer> tuningPoints,
            Map<String, Map<String, Integer>> tuningTemplates
    ) {
        this.accessoryIds = new ArrayList<>(accessoryIds);
        this.sandboxMagicalPowerOverride = sandboxMagicalPowerOverride == null ? Optional.empty() : sandboxMagicalPowerOverride;
        this.selectedPowerStone = selectedPowerStone == null ? "none" : selectedPowerStone;
        this.tuningPoints = new LinkedHashMap<>(tuningPoints);
        this.tuningTemplates = new LinkedHashMap<>();
        if (tuningTemplates != null) {
            tuningTemplates.forEach((slotKey, map) -> {
                if (map != null) {
                    this.tuningTemplates.put(slotKey, new LinkedHashMap<>(map));
                }
            });
        }
    }

    public static AccessoryBag empty() {
        return new AccessoryBag(List.of(), Optional.empty(), "hurtful", Map.of(), Map.of());
    }

    public List<String> getAccessoryIds() {
        return Collections.unmodifiableList(accessoryIds);
    }

    public void addAccessory(String id) {
        if (!accessoryIds.contains(id)) {
            accessoryIds.add(id);
        }
    }

    public void removeAccessory(String id) {
        accessoryIds.remove(id);
    }

    public Optional<Integer> getSandboxMagicalPowerOverride() {
        return sandboxMagicalPowerOverride;
    }

    public void setSandboxMagicalPowerOverride(Integer mp) {
        this.sandboxMagicalPowerOverride = mp == null ? Optional.empty() : Optional.of(Math.max(0, mp));
    }

    public String getSelectedPowerStone() {
        return selectedPowerStone;
    }

    public void setSelectedPowerStone(String selectedPowerStone) {
        this.selectedPowerStone = selectedPowerStone == null ? "none" : selectedPowerStone;
    }

    public Map<String, Integer> getTuningPoints() {
        return Collections.unmodifiableMap(tuningPoints);
    }

    public int getTuningPoints(TuningStat stat) {
        return Math.max(0, tuningPoints.getOrDefault(stat.getId(), 0));
    }

    public int getAllocatedTuningPointsTotal() {
        int sum = 0;
        for (int v : tuningPoints.values()) {
            sum += Math.max(0, v);
        }
        return sum;
    }

    public void setTuningPoints(String statKey, int points) {
        if (points <= 0) {
            tuningPoints.remove(statKey);
        } else {
            tuningPoints.put(statKey, points);
        }
    }

    public void adjustTuningPoints(TuningStat stat, int delta, int maxTotalPoints) {
        int current = getTuningPoints(stat);
        if (delta > 0) {
            int available = Math.max(0, maxTotalPoints - getAllocatedTuningPointsTotal());
            int add = Math.min(delta, available);
            if (add > 0) {
                setTuningPoints(stat.getId(), current + add);
            }
        } else if (delta < 0) {
            setTuningPoints(stat.getId(), Math.max(0, current + delta));
        }
    }

    public void resetTuningPoints() {
        tuningPoints.clear();
    }

    public void replaceTuningPoints(Map<String, Integer> replacement) {
        tuningPoints.clear();
        if (replacement != null) {
            replacement.forEach(this::setTuningPoints);
        }
    }

    public Map<String, Map<String, Integer>> getTuningTemplates() {
        Map<String, Map<String, Integer>> copy = new LinkedHashMap<>();
        tuningTemplates.forEach((k, v) -> copy.put(k, Collections.unmodifiableMap(v)));
        return Collections.unmodifiableMap(copy);
    }

    public Map<String, Integer> getTuningTemplate(int templateIndex) {
        Map<String, Integer> found = tuningTemplates.get(Integer.toString(templateIndex));
        return found == null ? Map.of() : Collections.unmodifiableMap(found);
    }

    public void saveTuningTemplate(int templateIndex, Map<String, Integer> points) {
        Map<String, Integer> copy = new LinkedHashMap<>();
        if (points != null) {
            points.forEach((k, v) -> {
                if (v != null && v > 0) {
                    copy.put(k, v);
                }
            });
        }
        tuningTemplates.put(Integer.toString(templateIndex), copy);
    }
}
