package catgirlclaude.slayersim.world;

import catgirlclaude.slayersim.Slayersim;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * SkyBlock island dimensions registered by SlayerSim.
 */
public enum IslandId {
    HUB("hub", "Hub"),
    THE_END("the_end", "The End"),
    CRIMSON_ISLE("crimson_isle", "Crimson Isle");

    private final String id;
    private final String displayName;
    private final ResourceKey<Level> dimensionKey;

    IslandId(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
        this.dimensionKey = ResourceKey.create(Registries.DIMENSION, Slayersim.id(id));
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * Resolved lazily so unit tests can inspect {@link IslandId} without triggering
     * Minecraft block registry bootstrap.
     */
    public Block getPlatformBlock() {
        return switch (this) {
            case HUB -> Blocks.STONE_BRICKS;
            case THE_END -> Blocks.END_STONE;
            case CRIMSON_ISLE -> Blocks.POLISHED_BLACKSTONE;
        };
    }

    public ResourceKey<Level> getDimensionKey() {
        return dimensionKey;
    }

    public static IslandId fromDimension(ResourceKey<Level> key) {
        if (key == null) {
            return null;
        }
        for (IslandId island : values()) {
            if (island.dimensionKey.equals(key)) {
                return island;
            }
        }
        return null;
    }

    public static IslandId fromId(String id) {
        if (id == null) {
            return null;
        }
        for (IslandId island : values()) {
            if (island.id.equalsIgnoreCase(id) || island.name().equalsIgnoreCase(id)) {
                return island;
            }
        }
        return null;
    }
}
