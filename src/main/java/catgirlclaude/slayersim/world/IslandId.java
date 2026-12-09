package catgirlclaude.slayersim.world;

import catgirlclaude.slayersim.Slayersim;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * SkyBlock island dimensions registered by SlayerSim.
 */
public enum IslandId {
    HUB("hub", "Hub", "Stillmap - Hub", IslandTag.OPTIMISTIC_BLOCK_BREAKING),
    PRIVATE_ISLAND("private_island", "Private Island", "Stillmap - Private Island", IslandTag.ALLOW_BLOCK_EDITING),
    THE_END("the_end", "The End", "Stillmap - The End"),
    CRIMSON_ISLE("crimson_isle", "Crimson Isle", "Stillmap - crimson island");

    private final String id;
    private final String displayName;
    private final String stillmapSaveName;
    private final ResourceKey<Level> dimensionKey;
    private final Set<IslandTag> tags;

    IslandId(String id, String displayName, String stillmapSaveName, IslandTag... tags) {
        this.id = id;
        this.displayName = displayName;
        this.stillmapSaveName = stillmapSaveName;
        this.dimensionKey = ResourceKey.create(Registries.DIMENSION, Slayersim.id(id));
        EnumSet<IslandTag> tagSet = EnumSet.noneOf(IslandTag.class);
        if (tags != null) {
            Collections.addAll(tagSet, tags);
        }
        this.tags = Collections.unmodifiableSet(tagSet);
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getStillmapSaveName() {
        return stillmapSaveName;
    }

    /**
     * Resolved lazily so unit tests can inspect {@link IslandId} without triggering
     * Minecraft block registry bootstrap.
     */
    public Block getPlatformBlock() {
        return switch (this) {
            case HUB -> Blocks.STONE_BRICKS;
            case PRIVATE_ISLAND -> Blocks.OAK_PLANKS;
            case THE_END -> Blocks.END_STONE;
            case CRIMSON_ISLE -> Blocks.POLISHED_BLACKSTONE;
        };
    }

    public ResourceKey<Level> getDimensionKey() {
        return dimensionKey;
    }

    public Set<IslandTag> getTags() {
        return tags;
    }

    public boolean hasTag(IslandTag tag) {
        return tag != null && tags.contains(tag);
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
