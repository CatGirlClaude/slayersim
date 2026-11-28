package catgirlclaude.slayersim.stats;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;

/**
 * Immutable vector of {@link Stat} values with fluent builder and arithmetic helpers.
 */
public final class StatBlock {

    private static final int COUNT = Stat.values().length;
    private static final StatBlock EMPTY = new StatBlock(new double[COUNT]);
    private static final StatBlock BASE_PLAYER = buildBasePlayerStats();

    private final double[] values;

    private StatBlock(double[] values) {
        this.values = values;
    }

    private static StatBlock buildBasePlayerStats() {
        double[] vals = new double[COUNT];
        for (Stat stat : Stat.values()) {
            vals[stat.ordinal()] = stat.getBaseValue();
        }
        return new StatBlock(vals);
    }

    public static StatBlock empty() {
        return EMPTY;
    }

    public static StatBlock basePlayerStats() {
        return BASE_PLAYER;
    }

    public static Builder builder() {
        return new Builder();
    }

    public double get(Stat stat) {
        return values[stat.ordinal()];
    }

    public StatBlock add(StatBlock other) {
        double[] result = new double[COUNT];
        for (int i = 0; i < COUNT; i++) {
            result[i] = this.values[i] + other.values[i];
        }
        return new StatBlock(result);
    }

    public StatBlock scale(double factor) {
        double[] result = new double[COUNT];
        for (int i = 0; i < COUNT; i++) {
            result[i] = this.values[i] * factor;
        }
        return new StatBlock(result);
    }

    public StatBlock with(Stat stat, double value) {
        double[] copy = Arrays.copyOf(values, COUNT);
        copy[stat.ordinal()] = value;
        return new StatBlock(copy);
    }

    public Map<Stat, Double> toMap() {
        EnumMap<Stat, Double> map = new EnumMap<>(Stat.class);
        for (Stat stat : Stat.values()) {
            map.put(stat, values[stat.ordinal()]);
        }
        return map;
    }

    public static final class Builder {
        private final double[] values = new double[COUNT];

        public Builder add(Stat stat, double delta) {
            values[stat.ordinal()] += delta;
            return this;
        }

        public Builder set(Stat stat, double value) {
            values[stat.ordinal()] = value;
            return this;
        }

        public Builder addAll(StatBlock block) {
            for (int i = 0; i < COUNT; i++) {
                values[i] += block.values[i];
            }
            return this;
        }

        public StatBlock build() {
            return new StatBlock(Arrays.copyOf(values, COUNT));
        }
    }
}
