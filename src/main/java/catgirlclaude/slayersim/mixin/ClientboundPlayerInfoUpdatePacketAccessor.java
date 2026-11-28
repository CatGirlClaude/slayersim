package catgirlclaude.slayersim.mixin;

import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

/**
 * Allows populating fake 80-slot Tab List entries on {@link ClientboundPlayerInfoUpdatePacket}.
 */
@Mixin(ClientboundPlayerInfoUpdatePacket.class)
public interface ClientboundPlayerInfoUpdatePacketAccessor {

    @Mutable
    @Accessor("entries")
    void slayersim$setEntries(List<ClientboundPlayerInfoUpdatePacket.Entry> entries);
}
