package catgirlclaude.slayersim.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.item.component.ResolvableProfile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Exposes {@link Mannequin}'s private profile, immovability, and subtitle setters
 * for server-side SkyBlock NPC spawning.
 */
@Mixin(Mannequin.class)
public interface MannequinAccessor {

    @Invoker("setProfile")
    void slayersim$setProfile(ResolvableProfile profile);

    @Invoker("setImmovable")
    void slayersim$setImmovable(boolean immovable);

    @Invoker("setDescription")
    void slayersim$setDescription(Component description);

    @Invoker("setHideDescription")
    void slayersim$setHideDescription(boolean hide);
}
