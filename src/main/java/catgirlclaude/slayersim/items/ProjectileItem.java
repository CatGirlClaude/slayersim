package catgirlclaude.slayersim.items;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * Capability interface for items firing tagged projectiles.
 */
public interface ProjectileItem {

    void onProjectileHit(ServerPlayer shooter, LivingEntity target, ItemData data);
}
