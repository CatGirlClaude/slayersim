package catgirlclaude.slayersim.collection;

import catgirlclaude.slayersim.stats.SkillType;

/**
 * A single reward unlocked by reaching a {@link CollectionTier}.
 */
public record CollectionReward(
        String label,
        RewardType type,
        String recipeId,
        SkillType skillType,
        double skillXp
) {
    public enum RewardType {
        RECIPE,
        TRADE,
        SKILL_XP,
        EXP_DISCOUNT,
        ITEM,
        OTHER
    }
}
