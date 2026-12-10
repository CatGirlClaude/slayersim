package catgirlclaude.slayersim.world;

import catgirlclaude.slayersim.stats.SkillType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Defines a block type on a protected SkyBlock island that players may selectively
 * break (either instantly or over a server-tracked duration) and replenish through
 * customizable {@link BlockReplenishMetadata} stages.
 */
public record BreakableBlockRule(
        String id,
        IslandId island,
        String subAreaId,
        Predicate<BlockState> matcher,
        BlockReplenishMetadata metadata
) {

    public record BlockDrop(String skyblockItemId, int minCount, int maxCount, double chance) {
        public BlockDrop {
            Objects.requireNonNull(skyblockItemId, "skyblockItemId");
            if (minCount < 0 || maxCount < minCount) {
                throw new IllegalArgumentException("Invalid drop count range: " + minCount + ".." + maxCount);
            }
            chance = Math.clamp(chance, 0.0, 1.0);
        }
    }

    public BreakableBlockRule {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(island, "island");
        Objects.requireNonNull(matcher, "matcher");
        Objects.requireNonNull(metadata, "metadata");
    }

    /**
     * Convenience constructor for single-stage breakable/replenishing rules.
     */
    public BreakableBlockRule(
            String id,
            IslandId island,
            String subAreaId,
            Predicate<BlockState> matcher,
            int breakTicks,
            Supplier<BlockState> depletedState,
            int respawnTicks,
            List<BlockDrop> drops,
            SkillType skillType,
            double skillXp
    ) {
        this(
                id,
                island,
                subAreaId,
                matcher,
                BlockReplenishMetadata.singleStage(breakTicks, depletedState, respawnTicks, drops, skillType, skillXp)
        );
    }

    public BreakableBlockRule withMetadata(BlockReplenishMetadata updated) {
        return new BreakableBlockRule(id, island, subAreaId, matcher, updated);
    }

    public int breakTicks() {
        return metadata.firstStage().breakTicks();
    }

    public Supplier<BlockState> depletedState() {
        return metadata.firstStage().interimState();
    }

    public int respawnTicks() {
        return metadata.firstStage().replenishTicks();
    }

    public List<BlockDrop> drops() {
        return metadata.firstStage().drops();
    }

    public SkillType skillType() {
        return metadata.firstStage().skillType();
    }

    public double skillXp() {
        return metadata.firstStage().skillXp();
    }

    public boolean isInstantBreak() {
        return metadata.firstStage().isInstantBreak();
    }

    public boolean matches(IslandId island, String activeSubAreaId, BlockState state) {
        if (island == null || state == null || this.island != island) {
            return false;
        }
        if (this.subAreaId != null && !this.subAreaId.equalsIgnoreCase(activeSubAreaId)) {
            return false;
        }
        return matcher.test(state);
    }

    public static int computeEffectiveBreakTicks(int baseBreakTicks, float toolDestroySpeed) {
        if (baseBreakTicks <= 0) {
            return 0;
        }
        float effectiveSpeed = Math.max(1.0f, toolDestroySpeed);
        return Math.max(1, (int) Math.ceil(baseBreakTicks / effectiveSpeed));
    }

    public static int computeBreakStage(int elapsedTicks, int requiredTicks) {
        if (elapsedTicks <= 0 || requiredTicks <= 0) {
            return -1;
        }
        return Math.clamp((elapsedTicks * 10) / requiredTicks, 0, 9);
    }
}
