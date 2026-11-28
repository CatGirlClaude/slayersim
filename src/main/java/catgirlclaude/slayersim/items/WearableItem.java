package catgirlclaude.slayersim.items;

/**
 * Capability interface for Armor and Equipment items supporting sets and passives.
 */
public interface WearableItem {

    default String getSetId() {
        return null;
    }
}
