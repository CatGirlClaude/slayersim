package catgirlclaude.slayersim.stats;

import catgirlclaude.slayersim.data.SkyblockProfile;
import net.minecraft.server.level.ServerPlayer;

/**
 * Contributes stat modifiers for a player into {@link StatPipeline}.
 */
@FunctionalInterface
public interface StatSource {
    void contribute(ServerPlayer player, SkyblockProfile profile, StatPipeline.Accumulator accumulator);
}
