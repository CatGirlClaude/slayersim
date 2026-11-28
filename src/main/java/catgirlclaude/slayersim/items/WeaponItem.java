package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.combat.DamageResult;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * Capability interface for melee weapons with target-specific bonuses or on-hit hooks.
 */
public interface WeaponItem {

    default double getBonusAdditiveDamagePercent(ServerPlayer attacker, LivingEntity target, ItemData data) {
        return 0.0;
    }

    default void onMeleeHit(ServerPlayer attacker, LivingEntity target, ItemData data, DamageResult result) {
    }
}
