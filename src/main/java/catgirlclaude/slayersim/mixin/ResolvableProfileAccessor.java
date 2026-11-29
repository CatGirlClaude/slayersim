package catgirlclaude.slayersim.mixin;

import com.mojang.authlib.GameProfile;
import com.mojang.datafixers.util.Either;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.component.ResolvableProfile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Exposes {@link ResolvableProfile#create} so server-side NPCs can attach bundled
 * {@link PlayerSkin.Patch} textures without Mojang CDN lookups or signature checks.
 */
@Mixin(ResolvableProfile.class)
public interface ResolvableProfileAccessor {

    @Invoker("create")
    static ResolvableProfile slayersim$create(
            Either<GameProfile, ?> contents,
            PlayerSkin.Patch skinPatch
    ) {
        throw new AssertionError();
    }
}
