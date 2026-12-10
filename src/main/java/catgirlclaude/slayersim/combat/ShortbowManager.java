package catgirlclaude.slayersim.combat;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.QuiverStorage;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ArrowType;
import catgirlclaude.slayersim.items.BowItem;
import catgirlclaude.slayersim.items.Enchant;
import catgirlclaude.slayersim.items.InteractionGuards;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.ItemDef;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.ItemRequirement;
import catgirlclaude.slayersim.items.weapons.JujuShortbowItem;
import catgirlclaude.slayersim.npc.NpcManager;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Handles instant Shortbow firing, Bonus Attack Speed cooldown scaling, Quiver arrow
 * consumption, Duplex extra arrows, Juju Shortbow multi-target hits, and arrow passives.
 */
public final class ShortbowManager {

    private record ShotMetadata(
            UUID shooterId,
            ItemDef bowDef,
            ArrowType arrowType,
            Vec3 spawnPos,
            double damageScale
    ) {
    }

    private static final Map<UUID, Long> LAST_CLICK_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> NEXT_SHOT_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> SUPPRESSED_SWING_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, ShotMetadata> ACTIVE_ARROWS = new ConcurrentHashMap<>();

    private ShortbowManager() {
    }

    public static int computeShortbowCooldownTicks(int baseCooldownTicks, double bonusAttackSpeed) {
        double clampedAs = Math.clamp(bonusAttackSpeed, 0.0, 100.0);
        return Math.max(4, (int) Math.round(Math.max(1, baseCooldownTicks) / (1.0 + clampedAs / 100.0)));
    }

    public static boolean isShortbow(ItemStack stack) {
        return isShortbow(ItemRegistry.resolve(stack));
    }

    public static boolean isShortbow(ItemDef def) {
        return def != null && def.item() instanceof BowItem bowItem && bowItem.isShortbow();
    }

    public static boolean shouldAllowLeftClickEntity(Entity entity) {
        return entity == null
                || NpcManager.isNpc(entity)
                || entity instanceof Mannequin
                || entity instanceof ArmorStand
                || !(entity instanceof LivingEntity);
    }

    public static void suppressSwingThisTick(ServerPlayer player) {
        if (player != null && player.level().getServer() != null) {
            SUPPRESSED_SWING_TICK.put(player.getUUID(), (long) player.level().getServer().getTickCount());
        }
    }

    public static boolean isSwingSuppressedThisTick(ServerPlayer player) {
        if (player == null || player.level().getServer() == null) {
            return false;
        }
        return isTickSuppressed(SUPPRESSED_SWING_TICK.get(player.getUUID()), player.level().getServer().getTickCount());
    }

    static boolean isTickSuppressed(Long suppressedTick, long currentTick) {
        return suppressedTick != null && suppressedTick == currentTick;
    }

    public static void onPlayerSwing(ServerPlayer player) {
        if (player == null
                || player.isSpectator()
                || player.containerMenu != player.inventoryMenu
                || NpcManager.wasInteractedThisTick(player)
                || isSwingSuppressedThisTick(player)) {
            return;
        }
        tryHandleShortbowClick(player, player.getMainHandItem());
    }

    public static void register() {
        UseItemCallback.EVENT.register((player, level, hand) -> {
            // Keep client PASS so MultiPlayerGameModeMixin.interactItem sends ServerboundUseItemPacket
            if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer sp)) {
                return InteractionResult.PASS;
            }
            ItemStack stack = sp.getItemInHand(hand);
            if (NpcManager.wasInteractedThisTick(sp) || sp.containerMenu != sp.inventoryMenu) {
                return isShortbow(stack) ? InteractionResult.CONSUME : InteractionResult.PASS;
            }
            if (tryHandleShortbowClick(sp, stack)) {
                return InteractionResult.CONSUME;
            }
            return blockUnusableRegularBow(sp, stack) ? InteractionResult.CONSUME : InteractionResult.PASS;
        });

        UseBlockCallback.EVENT.register((player, level, hand, hitResult) -> {
            if (hand != InteractionHand.MAIN_HAND) {
                return InteractionResult.PASS;
            }
            if (!player.isShiftKeyDown() && InteractionGuards.isRightClickInteractiveBlock(level, hitResult.getBlockPos())) {
                return InteractionResult.PASS;
            }
            ItemStack stack = player.getItemInHand(hand);
            if (level.isClientSide()) {
                return isShortbow(stack) ? InteractionResult.CONSUME : InteractionResult.PASS;
            }
            if (!(player instanceof ServerPlayer sp)) {
                return InteractionResult.PASS;
            }
            if (NpcManager.wasInteractedThisTick(sp) || sp.containerMenu != sp.inventoryMenu) {
                return isShortbow(stack) ? InteractionResult.CONSUME : InteractionResult.PASS;
            }
            if (tryHandleShortbowClick(sp, stack)) {
                return InteractionResult.CONSUME;
            }
            return blockUnusableRegularBow(sp, stack) ? InteractionResult.CONSUME : InteractionResult.PASS;
        });

        AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> {
            if (hand != InteractionHand.MAIN_HAND || !isShortbow(player.getItemInHand(hand))) {
                return InteractionResult.PASS;
            }
            if (InteractionGuards.isLeftClickInteractiveBlock(level.getBlockState(pos).getBlock())) {
                if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                    suppressSwingThisTick(sp);
                }
                return InteractionResult.PASS;
            }
            if (level.isClientSide()) {
                return InteractionResult.CONSUME;
            }
            if (player instanceof ServerPlayer sp) {
                tryHandleShortbowClick(sp, sp.getItemInHand(hand));
                return InteractionResult.CONSUME;
            }
            return InteractionResult.PASS;
        });

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
            if (hand != InteractionHand.MAIN_HAND || !isShortbow(player.getItemInHand(hand))) {
                return InteractionResult.PASS;
            }
            if (shouldAllowLeftClickEntity(entity)) {
                if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                    suppressSwingThisTick(sp);
                }
                return InteractionResult.PASS;
            }
            if (level.isClientSide()) {
                // SUCCESS sends ServerboundAttackPacket while cancelling local client melee prediction
                return InteractionResult.SUCCESS;
            }
            if (player instanceof ServerPlayer sp) {
                tryHandleShortbowClick(sp, sp.getItemInHand(hand));
                return InteractionResult.CONSUME;
            }
            return InteractionResult.PASS;
        });
    }

    private static boolean blockUnusableRegularBow(ServerPlayer player, ItemStack stack) {
        ItemDef def = ItemRegistry.resolve(stack);
        if (def == null || !def.item().getCategory().isBow()) {
            return false;
        }
        ItemRequirement unmet = def.firstUnmetRequirement(ProfileManager.getProfile(player));
        if (unmet != null) {
            ItemRequirement.notifyCannotUse(player, unmet);
            return true;
        }
        return false;
    }

    private static boolean tryHandleShortbowClick(ServerPlayer player, ItemStack stack) {
        ItemDef def = ItemRegistry.resolve(stack);
        if (def == null || !(def.item() instanceof BowItem bowItem) || !bowItem.isShortbow()) {
            return false;
        }
        long now = player.level().getServer().getTickCount();
        Long lastClick = LAST_CLICK_TICK.get(player.getUUID());
        if (lastClick != null && lastClick == now) {
            return true;
        }
        LAST_CLICK_TICK.put(player.getUUID(), now);

        SkyblockProfile profile = ProfileManager.getProfile(player);
        ItemRequirement unmet = def.firstUnmetRequirement(profile);
        if (unmet != null) {
            ItemRequirement.notifyCannotUse(player, unmet);
            return true;
        }

        Long nextAllowed = NEXT_SHOT_TICK.get(player.getUUID());
        if (nextAllowed != null && now < nextAllowed) {
            return true;
        }

        QuiverStorage quiver = profile.getQuiverStorage();
        double saveChance = Enchant.INFINITE_QUIVER.getInfiniteQuiverSaveChance(
                def.data().getEnchantLevel(Enchant.INFINITE_QUIVER)
        );
        ArrowType firedArrow = quiver.consumeOneArrow(saveChance, ThreadLocalRandom.current()::nextDouble);
        if (firedArrow == null) {
            // why would this be a thing ???
            //player.sendSystemMessage(Component.literal("You don't have any arrows in your Quiver! Visit Jax in the Hub (/jax).")
            //        .withStyle(ChatFormatting.RED));
            return true;
        }
        profile.markDirty();

        StatBlock stats = StatPipeline.getStats(player);
        int cdTicks = computeShortbowCooldownTicks(bowItem.getShotCooldownTicks(), stats.get(Stat.BONUS_ATTACK_SPEED));
        NEXT_SHOT_TICK.put(player.getUUID(), now + cdTicks);

        ServerLevel level = (ServerLevel) player.level();
        spawnSkyblockArrow(player, level, stack, def, firedArrow, 1.0, 0.5f);

        int duplexLvl = def.data().getEnchantLevel(Enchant.DUPLEX);
        if (duplexLvl > 0) {
            double duplexScale = Enchant.DUPLEX.getDuplexArrowMultiplier(duplexLvl);
            spawnSkyblockArrow(player, level, stack, def, firedArrow, duplexScale, 2.5f);
        }

        level.playSound(
                null,
                player.getX(), player.getY(), player.getZ(),
                SoundEvents.ARROW_SHOOT,
                SoundSource.PLAYERS,
                0.75f, 1.25f
        );
        return true;
    }

    private static void spawnSkyblockArrow(
            ServerPlayer shooter,
            ServerLevel level,
            ItemStack bowStack,
            ItemDef bowDef,
            ArrowType arrowType,
            double damageScale,
            float inaccuracy
    ) {
        Arrow arrow = new Arrow(level, shooter, new ItemStack(Items.ARROW), bowStack);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        arrow.setCritArrow(true);
        arrow.shootFromRotation(shooter, shooter.getXRot(), shooter.getYRot(), 0.0f, 3.0f, inaccuracy);
        if (level.addFreshEntity(arrow)) {
            ACTIVE_ARROWS.put(arrow.getUUID(), new ShotMetadata(
                    shooter.getUUID(),
                    bowDef,
                    arrowType,
                    shooter.position(),
                    damageScale
            ));
        }
    }

    public static boolean handleArrowHit(AbstractArrow arrow, EntityHitResult hitResult) {
        ShotMetadata meta = ACTIVE_ARROWS.remove(arrow.getUUID());
        if (meta == null) {
            return false;
        }
        arrow.discard();

        if (!(arrow.level() instanceof ServerLevel level)) {
            return true;
        }
        if (!(hitResult.getEntity() instanceof LivingEntity target)
                || NpcManager.isNpc(target)
                || target.getUUID().equals(meta.shooterId())
                || DamageEngine.isTargetDead(target)) {
            return true;
        }

        ServerPlayer shooter = level.getServer().getPlayerList().getPlayer(meta.shooterId());
        if (shooter == null) {
            return true;
        }

        double distance = meta.spawnPos().distanceTo(target.position());
        DamageResult primaryResult = DamageEngine.handleBowHit(shooter, target, meta.bowDef(), meta.arrowType(), distance, meta.damageScale());
        if (primaryResult == null) {
            return true;
        }
        applyArrowPassive(shooter, target, level, meta, distance);

        // Juju Shortbow hits up to 3 mobs on impact (primary target + 2 nearby within 3 blocks)
        if (meta.bowDef() != null
                && meta.bowDef().item() instanceof JujuShortbowItem
                && meta.bowDef().meetsRequirements(ProfileManager.getProfile(shooter))) {
            List<LivingEntity> extraTargets = findNearbyTargets(level, target, shooter, 3.0, 2);
            for (LivingEntity extra : extraTargets) {
                DamageEngine.handleBowHit(shooter, extra, meta.bowDef(), meta.arrowType(), distance, meta.damageScale());
                applyArrowPassive(shooter, extra, level, meta, distance);
            }
        }
        return true;
    }

    public static void handleArrowHitBlock(AbstractArrow arrow) {
        ShotMetadata meta = ACTIVE_ARROWS.remove(arrow.getUUID());
        if (meta == null) {
            return;
        }
        if (meta.arrowType() == ArrowType.EXPLOSIVE && arrow.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.EXPLOSION, arrow.getX(), arrow.getY(), arrow.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        }
        arrow.discard();
    }

    private static void applyArrowPassive(
            ServerPlayer shooter,
            LivingEntity target,
            ServerLevel level,
            ShotMetadata meta,
            double distance
    ) {
        switch (meta.arrowType()) {
            case ICY -> {
                if (!DamageEngine.isTargetDead(target)) {
                    target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 0));
                }
            }
            case EXPLOSIVE -> {
                level.sendParticles(
                        ParticleTypes.EXPLOSION,
                        target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                        2, 0.3, 0.3, 0.3, 0.0
                );
                List<LivingEntity> splashTargets = findNearbyTargets(level, target, shooter, 2.5, 4);
                for (LivingEntity splash : splashTargets) {
                    DamageEngine.handleBowHit(shooter, splash, meta.bowDef(), meta.arrowType(), distance, meta.damageScale() * 0.5);
                }
            }
            case BOUNCY -> {
                if (ThreadLocalRandom.current().nextDouble() < 0.5) {
                    List<LivingEntity> bounceTargets = findNearbyTargets(level, target, shooter, 5.0, 1);
                    for (LivingEntity bounced : bounceTargets) {
                        DamageEngine.handleBowHit(shooter, bounced, meta.bowDef(), meta.arrowType(), distance, meta.damageScale() * 0.85);
                    }
                }
            }
            default -> {
            }
        }
    }

    private static List<LivingEntity> findNearbyTargets(
            ServerLevel level,
            LivingEntity primary,
            ServerPlayer shooter,
            double radius,
            int maxCount
    ) {
        List<LivingEntity> candidates = level.getEntitiesOfClass(
                LivingEntity.class,
                primary.getBoundingBox().inflate(radius),
                e -> e != primary
                        && e != shooter
                        && !(e instanceof Player)
                        && !NpcManager.isNpc(e)
                        && !DamageEngine.isTargetDead(e)
                        && e.isAttackable()
        );
        candidates.sort(Comparator.comparingDouble(e -> e.distanceToSqr(primary)));
        return candidates.size() <= maxCount ? candidates : candidates.subList(0, maxCount);
    }

    public static void clearPlayer(UUID playerId) {
        LAST_CLICK_TICK.remove(playerId);
        NEXT_SHOT_TICK.remove(playerId);
        SUPPRESSED_SWING_TICK.remove(playerId);
    }

    public static void clearAll() {
        LAST_CLICK_TICK.clear();
        NEXT_SHOT_TICK.clear();
        SUPPRESSED_SWING_TICK.clear();
        ACTIVE_ARROWS.clear();
    }
}
