package catgirlclaude.slayersim.items.weapons;

import catgirlclaude.slayersim.items.AbilityItem;
import catgirlclaude.slayersim.items.ItemCategory;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Set;

/**
 * Aspect of the Void (AOTV) — Instant Transmission teleport weapon.
 */
public final class AspectOfTheVoidItem implements SkyblockItem, AbilityItem {

    public static final String ID = "ASPECT_OF_THE_VOID";
    private static final double TELEPORT_RANGE = 8.0;

    private static final StatBlock BASE_STATS = StatBlock.builder()
            .set(Stat.DAMAGE, 120.0)
            .set(Stat.STRENGTH, 100.0)
            .build();

    private static final AbilityDefinition INSTANT_TRANSMISSION = new AbilityDefinition(
            "Instant Transmission",
            AbilityTrigger.RIGHT_CLICK,
            50.0,
            0,
            0,
            List.of(
                    "Teleport 8 blocks ahead of you and",
                    "gain +50 Speed for 3 seconds."
            )
    );

    @Override
    public String getSkyblockId() {
        return ID;
    }

    @Override
    public String getDisplayName() {
        return "Aspect of the Void";
    }

    @Override
    public Item getVanillaItem() {
        return Items.DIAMOND_SHOVEL;
    }

    @Override
    public Rarity getBaseRarity() {
        return Rarity.EPIC;
    }

    @Override
    public ItemCategory getCategory() {
        return ItemCategory.SWORD;
    }

    @Override
    public StatBlock getBaseStats() {
        return BASE_STATS;
    }

    @Override
    public List<AbilityDefinition> getAbilities(ItemData data) {
        return List.of(INSTANT_TRANSMISSION);
    }

    @Override
    public boolean onAbilityUse(ServerPlayer player, ItemStack stack, ItemData data, AbilityDefinition ability) {
        ServerLevel level = (ServerLevel) player.level();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(TELEPORT_RANGE));

        BlockHitResult hit = level.clip(new ClipContext(
                eye,
                end,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                player
        ));

        Vec3 target = hit.getType() == HitResult.Type.BLOCK
                ? hit.getLocation().subtract(look.scale(0.6))
                : end;

        // Avoid placing the player's head inside a solid block
        BlockPos feetPos = BlockPos.containing(target.x, target.y, target.z);
        if (!level.getBlockState(feetPos).getCollisionShape(level, feetPos).isEmpty()) {
            target = target.add(0.0, 1.0, 0.0);
        }

        player.teleportTo(level, target.x, target.y, target.z, Set.of(), player.getYRot(), player.getXRot(), false);
        player.resetFallDistance();
        level.playSound(null, target.x, target.y, target.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8f, 1.0f);
        return true;
    }
}
