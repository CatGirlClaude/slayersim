package catgirlclaude.slayersim.npc;

import catgirlclaude.slayersim.world.IslandId;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.PlayerModelType;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Definition of a server-side SkyBlock NPC rendered via a native MC 26.2 {@code Mannequin}
 * with multi-line {@code Display.TextDisplay} nametags.
 */
public record SkyblockNpc(
        String id,
        Component profession,
        String displayName,
        ChatFormatting nameColor,
        boolean showClick,
        Identifier skinTextureAsset,
        PlayerModelType modelType,
        IslandId island,
        double x,
        double y,
        double z,
        float yaw,
        Consumer<ServerPlayer> onInteract
) {
    public static final Component CLICK_LINE =
            Component.literal("CLICK").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD);

    public SkyblockNpc {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(displayName, "displayName");
        Objects.requireNonNull(nameColor, "nameColor");
        Objects.requireNonNull(skinTextureAsset, "skinTextureAsset");
        Objects.requireNonNull(modelType, "modelType");
        Objects.requireNonNull(island, "island");
        Objects.requireNonNull(onInteract, "onInteract");
    }

    public boolean hasProfession() {
        return profession != null;
    }

    /**
     * Returns the ordered nametag lines from bottom to top:
     * optional {@code CLICK}, NPC name, and optional profession.
     */
    public List<Component> nametagLinesBottomUp() {
        List<Component> lines = new ArrayList<>(3);
        if (showClick) {
            lines.add(CLICK_LINE);
        }
        lines.add(Component.literal(displayName).withStyle(nameColor));
        if (profession != null) {
            lines.add(profession);
        }
        return List.copyOf(lines);
    }
}
