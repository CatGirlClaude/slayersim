package catgirlclaude.slayersim.collection;

import java.util.List;

/**
 * Single milestone tier inside a {@link CollectionDef}.
 */
public record CollectionTier(
        int tier,
        long amountRequired,
        int skyblockXp,
        List<CollectionReward> rewards
) {
    public CollectionTier {
        rewards = rewards == null ? List.of() : List.copyOf(rewards);
    }

    public boolean hasViewableRecipe() {
        for (CollectionReward reward : rewards) {
            if (reward.recipeId() != null && !reward.recipeId().isBlank()) {
                return true;
            }
        }
        return false;
    }
}
