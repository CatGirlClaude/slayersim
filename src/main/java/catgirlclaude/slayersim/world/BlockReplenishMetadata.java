package catgirlclaude.slayersim.world;

import catgirlclaude.slayersim.stats.SkillType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Customizable multi-stage metadata describing what happens to a breakable island block
 * when broken and how it replenishes over time.
 */
public record BlockReplenishMetadata(List<Stage> stages) {

    /**
     * Defines what block state a depleted stage restores into when its replenish timer expires.
     */
    public enum ReplenishTarget {
        /**
         * Restores directly back to the original untouched {@link BlockState}.
         */
        ORIGINAL,
        /**
         * Steps back one stage (e.g. {@code BEDROCK -> COBBLESTONE -> STONE}), running each
         * stage's replenish timer until returning to the original {@link BlockState}.
         */
        PREVIOUS_STAGE
    }

    /**
     * One breakable stage in a block's depletion/replenishment chain.
     */
    public record Stage(
            int breakTicks,
            Supplier<BlockState> interimState,
            int replenishTicks,
            ReplenishTarget replenishTarget,
            List<BreakableBlockRule.BlockDrop> drops,
            SkillType skillType,
            double skillXp
    ) {
        public Stage {
            breakTicks = Math.max(0, breakTicks);
            Objects.requireNonNull(interimState, "interimState");
            replenishTicks = Math.max(0, replenishTicks);
            replenishTarget = replenishTarget == null ? ReplenishTarget.ORIGINAL : replenishTarget;
            drops = drops == null ? List.of() : List.copyOf(drops);
            skillXp = Math.max(0.0, skillXp);
        }

        public boolean isInstantBreak() {
            return breakTicks <= 0;
        }

        public Stage withReplenishTicks(int ticks) {
            return new Stage(breakTicks, interimState, ticks, replenishTarget, drops, skillType, skillXp);
        }

        public Stage withInterimState(Supplier<BlockState> nextInterimState) {
            return new Stage(breakTicks, nextInterimState, replenishTicks, replenishTarget, drops, skillType, skillXp);
        }
    }

    public BlockReplenishMetadata {
        if (stages == null || stages.isEmpty()) {
            throw new IllegalArgumentException("BlockReplenishMetadata requires at least one stage");
        }
        stages = List.copyOf(stages);
    }

    public int stageCount() {
        return stages.size();
    }

    public boolean hasStage(int index) {
        return index >= 0 && index < stages.size();
    }

    public Stage stage(int index) {
        return hasStage(index) ? stages.get(index) : null;
    }

    public Stage firstStage() {
        return stages.getFirst();
    }

    public BlockReplenishMetadata withReplenishTicks(int ticks) {
        List<Stage> updated = new ArrayList<>(stages.size());
        for (Stage stage : stages) {
            updated.add(stage.withReplenishTicks(ticks));
        }
        return new BlockReplenishMetadata(updated);
    }

    public BlockReplenishMetadata withStageReplenishTicks(int stageIndex, int ticks) {
        validateStageIndex(stageIndex);
        List<Stage> updated = new ArrayList<>(stages);
        updated.set(stageIndex, updated.get(stageIndex).withReplenishTicks(ticks));
        return new BlockReplenishMetadata(updated);
    }

    public BlockReplenishMetadata withStageInterimState(int stageIndex, Supplier<BlockState> interimState) {
        validateStageIndex(stageIndex);
        List<Stage> updated = new ArrayList<>(stages);
        updated.set(stageIndex, updated.get(stageIndex).withInterimState(interimState));
        return new BlockReplenishMetadata(updated);
    }

    private void validateStageIndex(int stageIndex) {
        if (!hasStage(stageIndex)) {
            throw new IndexOutOfBoundsException("Stage index " + stageIndex + " out of bounds for " + stages.size() + " stage(s)");
        }
    }

    public static BlockReplenishMetadata singleStage(
            int breakTicks,
            Supplier<BlockState> interimState,
            int replenishTicks,
            List<BreakableBlockRule.BlockDrop> drops,
            SkillType skillType,
            double skillXp
    ) {
        return new BlockReplenishMetadata(List.of(
                new Stage(breakTicks, interimState, replenishTicks, ReplenishTarget.ORIGINAL, drops, skillType, skillXp)
        ));
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private final List<Stage> stages = new ArrayList<>();

        private Builder() {
        }

        public Builder addStage(
                int breakTicks,
                Supplier<BlockState> interimState,
                int replenishTicks,
                ReplenishTarget replenishTarget,
                List<BreakableBlockRule.BlockDrop> drops,
                SkillType skillType,
                double skillXp
        ) {
            stages.add(new Stage(breakTicks, interimState, replenishTicks, replenishTarget, drops, skillType, skillXp));
            return this;
        }

        public Builder addStage(Stage stage) {
            stages.add(Objects.requireNonNull(stage, "stage"));
            return this;
        }

        public BlockReplenishMetadata build() {
            return new BlockReplenishMetadata(stages);
        }
    }
}
