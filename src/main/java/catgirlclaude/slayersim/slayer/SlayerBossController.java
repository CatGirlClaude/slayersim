package catgirlclaude.slayersim.slayer;

import catgirlclaude.slayersim.combat.DamageContext;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.stats.StatBlock;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/**
 * Lifecycle and combat hook contract for an active Slayer boss entity.
 */
public interface SlayerBossController {

    record HitInterceptResult(boolean consumed, StatBlock effectiveStats, DamageContext effectiveContext) {
        public static HitInterceptResult allow(StatBlock stats, DamageContext ctx) {
            return new HitInterceptResult(false, stats, ctx);
        }

        public static HitInterceptResult consume(StatBlock stats, DamageContext ctx) {
            return new HitInterceptResult(true, stats, ctx);
        }
    }

    UUID getEntityId();

    UUID getOwnerId();

    SlayerType getType();

    int getTier();

    void tick(MinecraftServer server, long currentTick);

    HitInterceptResult interceptPlayerHit(
            ServerPlayer attacker,
            DamageContext ctx,
            StatBlock stats,
            SkyblockProfile profile,
            long currentTick
    );

    void onDamageApplied(
            ServerPlayer attacker,
            double finalDamage,
            double currentHealth,
            double maxHealth,
            long currentTick
    );

    void onKilled(ServerPlayer killer);

    void despawn(MinecraftServer server);

    int getRemainingSeconds(long currentTick);

    boolean isTimedOut(long currentTick);
}
