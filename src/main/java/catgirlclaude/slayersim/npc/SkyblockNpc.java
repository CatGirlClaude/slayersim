package catgirlclaude.slayersim.npc;

import catgirlclaude.slayersim.world.IslandId;
import net.minecraft.ChatFormatting;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.PlayerModelType;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * Definition of a server-side SkyBlock NPC rendered via a native MC 26.1 {@code Mannequin}.
 */
public record SkyblockNpc(
        String id,
        String displayName,
        ChatFormatting nameColor,
        String subtitle,
        Identifier skinTextureAsset,
        PlayerModelType modelType,
        IslandId island,
        double x,
        double y,
        double z,
        float yaw,
        Consumer<ServerPlayer> onInteract
) {
    public SkyblockNpc {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(displayName, "displayName");
        Objects.requireNonNull(nameColor, "nameColor");
        Objects.requireNonNull(subtitle, "subtitle");
        Objects.requireNonNull(skinTextureAsset, "skinTextureAsset");
        Objects.requireNonNull(modelType, "modelType");
        Objects.requireNonNull(island, "island");
        Objects.requireNonNull(onInteract, "onInteract");
    }
}
