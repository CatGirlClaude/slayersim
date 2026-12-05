package catgirlclaude.slayersim.mixin;

import catgirlclaude.slayersim.world.IslandProtectionManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Prevents unwatered farmland from drying out, turning back into dirt, or being trampled
 * on islands without {@link catgirlclaude.slayersim.world.IslandTag#ALLOW_FARMLAND_DECAY}.
 */
@Mixin(FarmlandBlock.class)
public abstract class FarmlandBlockMixin {

    @Shadow
    private static boolean isNearWater(LevelReader level, BlockPos pos) {
        throw new AssertionError();
    }

    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void slayersim$preventDryFarmlandDecay(
            BlockState state,
            ServerLevel level,
            BlockPos pos,
            RandomSource random,
            CallbackInfo ci
    ) {
        if (IslandProtectionManager.shouldPreventFarmlandDecay(level)
                && !isNearWater(level, pos)
                && !level.isRainingAt(pos.above())) {
            ci.cancel();
        }
    }

    @Redirect(
            method = "fallOn",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/FarmlandBlock;turnToDirt(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V"
            )
    )
    private void slayersim$preventFarmlandTrample(
            Entity entity,
            BlockState state,
            Level level,
            BlockPos pos
    ) {
        if (!IslandProtectionManager.shouldPreventFarmlandDecay(level)) {
            FarmlandBlock.turnToDirt(entity, state, level, pos);
        }
    }
}
