package catgirlclaude.slayersim.items;

import java.util.List;

/**
 * Capability interface for Armor and Equipment items supporting sets and passives.
 */
public interface WearableItem {

    default String getSetId() {
        return null;
    }

    default String getBaseSetId() {
        return getSetId();
    }

    default String getSetDisplayName() {
        return null;
    }

    default boolean isFragged() {
        return false;
    }

    default boolean isDungeonMobArmor() {
        return false;
    }

    default List<DungeonFloor> getObtainableDungeonFloors() {
        return isDungeonMobArmor() ? List.of(DungeonFloor.values()) : List.of();
    }
}
