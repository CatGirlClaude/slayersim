package catgirlclaude.slayersim.items;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Capability interface for Blaze Slayer daggers supporting attunement switching.
 */
public interface AttunableItem {

    List<Attunement> getSupportedAttunements();

    Attunement cycleAttunement(ServerPlayer player, ItemStack stack, ItemData data);
}
