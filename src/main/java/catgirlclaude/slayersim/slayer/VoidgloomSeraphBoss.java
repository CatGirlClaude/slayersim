package catgirlclaude.slayersim.slayer;

import catgirlclaude.slayersim.combat.DamageContext;
import catgirlclaude.slayersim.combat.DamageEngine;
import catgirlclaude.slayersim.combat.DamageType;
import catgirlclaude.slayersim.combat.MobHealthManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import com.mojang.math.Transformation;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Enderman Slayer boss controller: Voidgloom Seraph (Tiers I–IV) with
 * Malevolent Hitshield, Dissonance aura/teleport, Yang Glyphs, Nukekubi Fixations,
 * and Broken Heart Radiation (Tier IV lasers).
 */
public final class VoidgloomSeraphBoss implements SlayerBossController {

    public enum Phase {
        HITSHIELD,
        NORMAL,
        LASER
    }

    private static final String TEX_NUKEKUBI_HEAD =
            "8fff41e1afc597b14f77b8e44e2a134dabe161a1526ade80e6290f2df331dc11";

    public static final int LASER_DURATION_TICKS = 150;
    public static final int SHIELD_RAMP_INTERVAL_TICKS = 60;
    public static final double SHIELD_RAMP_DPS = 3_000.0;
    public static final int YANG_GLYPH_INTERVAL_TICKS = 240;
    public static final int YANG_GLYPH_FUSE_TICKS = 100;
    public static final int NUKEKUBI_INTERVAL_TICKS = 160;
    public static final int NUKEKUBI_MAX_HEADS = 4;
    public static final int NUKEKUBI_STARE_TICKS = 10;

    /**
     * Pure deterministic boss state machine separated from Minecraft entities for unit testing.
     */
    public static final class BossState {
        private final SlayerTierDef tierDef;
        private Phase phase;
        private int hitsRemaining;
        private boolean triggered66;
        private boolean triggered33;
        private boolean laser83;
        private boolean laser50;
        private boolean laser17;
        private final long spawnTick;
        private final long expiresAtTick;
        private long phaseEndTick;
        private long lastShieldRampTick;
        private double shieldBonusDps;

        public BossState(SlayerTierDef tierDef, long spawnTick) {
            this.tierDef = tierDef;
            this.spawnTick = spawnTick;
            this.expiresAtTick = spawnTick + (long) tierDef.timeLimitSeconds() * 20L;
            enterHitshield(spawnTick);
        }

        private void enterHitshield(long currentTick) {
            this.phase = Phase.HITSHIELD;
            this.hitsRemaining = tierDef.hitshieldHits();
            this.lastShieldRampTick = currentTick;
            this.shieldBonusDps = 0.0;
        }

        public SlayerTierDef getTierDef() {
            return tierDef;
        }

        public Phase getPhase() {
            return phase;
        }

        public int getHitsRemaining() {
            return hitsRemaining;
        }

        public double getShieldBonusDps() {
            return shieldBonusDps;
        }

        public long getSpawnTick() {
            return spawnTick;
        }

        public long getExpiresAtTick() {
            return expiresAtTick;
        }

        public long getPhaseEndTick() {
            return phaseEndTick;
        }

        public boolean isHitshieldActive() {
            return phase == Phase.HITSHIELD;
        }

        public boolean isLaserActive() {
            return phase == Phase.LASER;
        }

        public double getEffectiveDps() {
            return tierDef.dps() + (phase == Phase.HITSHIELD ? shieldBonusDps : 0.0);
        }

        /**
         * Voidgloom receives -75% Ferocity while Malevolent Hitshield is NOT active.
         */
        public double getEffectiveFerocity(double playerFerocity) {
            return phase == Phase.HITSHIELD ? playerFerocity : Math.max(0.0, playerFerocity * 0.25);
        }

        /**
         * Consumes 1 Hitshield layer; returns {@code true} if the shield just broke.
         */
        public boolean onHitDuringShield() {
            if (phase != Phase.HITSHIELD) {
                return false;
            }
            hitsRemaining = Math.max(0, hitsRemaining - 1);
            if (hitsRemaining <= 0) {
                phase = Phase.NORMAL;
                shieldBonusDps = 0.0;
                return true;
            }
            return false;
        }

        public void onHpUpdated(double currentHealth, double maxHealth, long currentTick) {
            if (maxHealth <= 0.0 || currentHealth <= 0.0) {
                return;
            }
            double ratio = currentHealth / maxHealth;

            if (!triggered66 && ratio <= 0.66) {
                triggered66 = true;
                enterHitshield(currentTick);
                return;
            }
            if (!triggered33 && ratio <= 0.33) {
                triggered33 = true;
                enterHitshield(currentTick);
                return;
            }

            if (tierDef.tier() >= 4 && phase == Phase.NORMAL) {
                if (!laser83 && ratio <= 0.83) {
                    laser83 = true;
                    phase = Phase.LASER;
                    phaseEndTick = currentTick + LASER_DURATION_TICKS;
                } else if (!laser50 && ratio <= 0.50) {
                    laser50 = true;
                    phase = Phase.LASER;
                    phaseEndTick = currentTick + LASER_DURATION_TICKS;
                } else if (!laser17 && ratio <= 0.17) {
                    laser17 = true;
                    phase = Phase.LASER;
                    phaseEndTick = currentTick + LASER_DURATION_TICKS;
                }
            }
        }

        public void tickTimers(long currentTick) {
            if (phase == Phase.HITSHIELD && tierDef.tier() >= 3) {
                while (currentTick - lastShieldRampTick >= SHIELD_RAMP_INTERVAL_TICKS) {
                    lastShieldRampTick += SHIELD_RAMP_INTERVAL_TICKS;
                    shieldBonusDps += SHIELD_RAMP_DPS;
                }
            }
            if (phase == Phase.LASER && currentTick >= phaseEndTick) {
                phase = Phase.NORMAL;
            }
        }

        public boolean isYangGlyphEligible(double hpRatio) {
            if (phase != Phase.NORMAL) {
                return false;
            }
            if (tierDef.tier() == 2) {
                return hpRatio <= 0.50;
            }
            return tierDef.tier() >= 3 && hpRatio <= 0.66;
        }

        public boolean isNukekubiEligible(double hpRatio) {
            return phase == Phase.NORMAL && tierDef.tier() >= 3 && hpRatio <= 0.33;
        }

        public static double computeNukekubiDps(int tier, int activeHeads) {
            if (activeHeads <= 0) {
                return 0.0;
            }
            double base = tier >= 4 ? 2_000.0 : 800.0;
            return base * (1 << Math.min(10, activeHeads - 1));
        }

        public static double computeHealingMultiplier(int stacks) {
            return Math.max(0.0, 1.0 - 0.12 * Math.max(0, stacks));
        }

        public boolean isTimedOut(long currentTick) {
            return currentTick >= expiresAtTick;
        }

        public int getRemainingSeconds(long currentTick) {
            long ticksLeft = Math.max(0L, expiresAtTick - currentTick);
            return (int) ((ticksLeft + 19L) / 20L);
        }
    }

    private static final class ActiveGlyph {
        final double x;
        final double y;
        final double z;
        final long expiresAtTick;
        final Display.BlockDisplay blockDisplay;
        final Display.TextDisplay labelDisplay;

        ActiveGlyph(double x, double y, double z, long expiresAtTick,
                    Display.BlockDisplay blockDisplay, Display.TextDisplay labelDisplay) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.expiresAtTick = expiresAtTick;
            this.blockDisplay = blockDisplay;
            this.labelDisplay = labelDisplay;
        }

        void discard() {
            if (blockDisplay != null && !blockDisplay.isRemoved()) {
                blockDisplay.discard();
            }
            if (labelDisplay != null && !labelDisplay.isRemoved()) {
                labelDisplay.discard();
            }
        }
    }

    private static final class ActiveNukekubi {
        double x;
        double y;
        double z;
        int stareTicks;
        final Display.ItemDisplay display;

        ActiveNukekubi(double x, double y, double z, Display.ItemDisplay display) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.display = display;
        }

        void discard() {
            if (display != null && !display.isRemoved()) {
                display.discard();
            }
        }
    }

    private final UUID entityId;
    private final UUID ownerId;
    private final ServerLevel level;
    private final BossState state;
    private final double baseMoveSpeed;

    private long nextTeleportTick;
    private long nextAuraDamageTick;
    private long nextGlyphTick;
    private long nextNukekubiTick;
    private long nextNukekubiDamageTick;
    private long nextLaserBeamHitTick;
    private long nextLaserProximityTick;
    private double laserAngleRad;

    private ActiveGlyph activeGlyph;
    private final List<ActiveNukekubi> activeHeads = new ArrayList<>();

    private VoidgloomSeraphBoss(
            UUID entityId,
            UUID ownerId,
            ServerLevel level,
            BossState state,
            double baseMoveSpeed,
            long spawnTick
    ) {
        this.entityId = entityId;
        this.ownerId = ownerId;
        this.level = level;
        this.state = state;
        this.baseMoveSpeed = baseMoveSpeed;
        this.nextTeleportTick = spawnTick + 100L;
        this.nextAuraDamageTick = spawnTick + 20L;
        this.nextGlyphTick = spawnTick + YANG_GLYPH_INTERVAL_TICKS;
        this.nextNukekubiTick = spawnTick + NUKEKUBI_INTERVAL_TICKS;
        this.nextNukekubiDamageTick = spawnTick + 20L;
    }

    public static VoidgloomSeraphBoss spawn(
            ServerLevel level,
            ServerPlayer owner,
            SlayerTierDef tierDef,
            double x,
            double y,
            double z,
            long currentTick
    ) {
        EnderMan entity = EntityTypes.ENDERMAN.create(level, EntitySpawnReason.SPAWNER);
        if (entity == null) {
            return null;
        }
        entity.setPos(x, y, z);
        entity.setPersistenceRequired();
        entity.setTarget(owner);

        AttributeInstance speedAttr = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        double baseSpeed = speedAttr != null ? speedAttr.getBaseValue() : 0.3;

        MobHealthManager.SkyblockMobState mobState = new MobHealthManager.SkyblockMobState(
                tierDef.bossTitle(),
                tierDef.tier() * 100,
                tierDef.maxHealth(),
                0.0,
                0.0,
                0.0,
                tierDef.dps() * 0.5
        );
        mobState.setSuppressVanillaDrops(true);
        MobHealthManager.registerMob(entity, mobState);

        if (!level.addFreshEntity(entity)) {
            MobHealthManager.remove(entity.getUUID());
            return null;
        }

        BossState state = new BossState(tierDef, currentTick);
        VoidgloomSeraphBoss boss = new VoidgloomSeraphBoss(
                entity.getUUID(), owner.getUUID(), level, state, baseSpeed, currentTick);
        boss.syncBossNameplate(entity, mobState, currentTick);
        return boss;
    }

    @Override
    public UUID getEntityId() {
        return entityId;
    }

    @Override
    public UUID getOwnerId() {
        return ownerId;
    }

    @Override
    public SlayerType getType() {
        return SlayerType.ENDERMAN;
    }

    @Override
    public int getTier() {
        return state.getTierDef().tier();
    }

    public BossState getState() {
        return state;
    }

    @Override
    public boolean isTimedOut(long currentTick) {
        return state.isTimedOut(currentTick);
    }

    @Override
    public int getRemainingSeconds(long currentTick) {
        return state.getRemainingSeconds(currentTick);
    }

    @Override
    public HitInterceptResult interceptPlayerHit(
            ServerPlayer attacker,
            DamageContext ctx,
            StatBlock stats,
            SkyblockProfile profile,
            long currentTick
    ) {
        Entity e = level.getEntity(entityId);
        if (!(e instanceof EnderMan bossEntity)) {
            return HitInterceptResult.allow(stats, ctx);
        }
        MobHealthManager.SkyblockMobState mobState = MobHealthManager.getState(entityId);

        if (state.isLaserActive()) {
            level.playSound(null, bossEntity.getX(), bossEntity.getY(), bossEntity.getZ(),
                    SoundEvents.IRON_GOLEM_HURT, SoundSource.HOSTILE, 0.7f, 1.8f);
            return HitInterceptResult.consume(stats, ctx);
        }

        if (state.isHitshieldActive()) {
            boolean broke = state.onHitDuringShield();
            level.sendParticles(ParticleTypes.WITCH,
                    bossEntity.getX(), bossEntity.getY() + 1.4, bossEntity.getZ(),
                    6, 0.4, 0.6, 0.4, 0.05);
            if (broke) {
                level.playSound(null, bossEntity.getX(), bossEntity.getY(), bossEntity.getZ(),
                        SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.0f, 1.2f);
            } else {
                level.playSound(null, bossEntity.getX(), bossEntity.getY(), bossEntity.getZ(),
                        SoundEvents.ENDERMAN_HURT, SoundSource.HOSTILE, 0.6f, 1.6f);
            }

            // Queue Ferocity strikes during Hitshield so Ferocity shreds hitshield hits like Hypixel
            if (ctx.allowFerocity() && ctx.type() != DamageType.FEROCITY && !broke) {
                int extraHits = DamageEngine.rollFerocityExtraHits(
                        stats.get(Stat.FEROCITY),
                        () -> ThreadLocalRandom.current().nextDouble()
                );
                if (extraHits > 0) {
                    DamageEngine.queueFerocityHits(attacker, bossEntity, level, ctx, extraHits, currentTick);
                }
            }

            if (mobState != null) {
                mobState.setAttackDamage(state.getEffectiveDps() * 0.5);
                syncBossNameplate(bossEntity, mobState, currentTick);
            }
            return HitInterceptResult.consume(stats, ctx);
        }

        // Outside Hitshield: Voidgloom receives -75% Ferocity
        double effectiveFerocity = state.getEffectiveFerocity(stats.get(Stat.FEROCITY));
        StatBlock adjusted = stats.with(Stat.FEROCITY, effectiveFerocity);
        return HitInterceptResult.allow(adjusted, ctx);
    }

    @Override
    public void onDamageApplied(
            ServerPlayer attacker,
            double finalDamage,
            double currentHealth,
            double maxHealth,
            long currentTick
    ) {
        Phase before = state.getPhase();
        state.onHpUpdated(currentHealth, maxHealth, currentTick);
        Entity e = level.getEntity(entityId);
        if (e instanceof EnderMan bossEntity) {
            MobHealthManager.SkyblockMobState mobState = MobHealthManager.getState(entityId);
            if (state.getPhase() != before) {
                if (state.isHitshieldActive()) {
                    level.playSound(null, bossEntity.getX(), bossEntity.getY(), bossEntity.getZ(),
                            SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.7f, 1.4f);
                } else if (state.isLaserActive()) {
                    level.playSound(null, bossEntity.getX(), bossEntity.getY(), bossEntity.getZ(),
                            SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.7f, 1.5f);
                }
            }
            if (mobState != null) {
                mobState.setAttackDamage(state.getEffectiveDps() * 0.5);
                syncBossNameplate(bossEntity, mobState, currentTick);
            }
        }
    }

    @Override
    public void tick(MinecraftServer server, long currentTick) {
        Entity e = level.getEntity(entityId);
        if (!(e instanceof EnderMan bossEntity) || !bossEntity.isAlive()) {
            cleanupChildren();
            return;
        }
        MobHealthManager.SkyblockMobState mobState = MobHealthManager.getState(entityId);
        if (mobState == null || mobState.getCurrentHealth() <= 0.0) {
            cleanupChildren();
            return;
        }

        state.tickTimers(currentTick);
        ServerPlayer owner = server.getPlayerList().getPlayer(ownerId);

        // Lock movement during LASER phase
        AttributeInstance speedAttr = bossEntity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttr != null) {
            double desiredSpeed = state.isLaserActive() ? 0.0 : baseMoveSpeed;
            if (Math.abs(speedAttr.getBaseValue() - desiredSpeed) > 1e-4) {
                speedAttr.setBaseValue(desiredSpeed);
            }
        }
        if (state.isLaserActive()) {
            bossEntity.setDeltaMovement(0.0, bossEntity.getDeltaMovement().y, 0.0);
        } else if (owner != null && owner.level() == level && bossEntity.getTarget() != owner) {
            bossEntity.setTarget(owner);
        }

        mobState.setAttackDamage(state.getEffectiveDps() * 0.5);

        if (owner != null && owner.level() == level && !owner.isDeadOrDying()) {
            double hpRatio = mobState.getMaxHealth() > 0.0
                    ? mobState.getCurrentHealth() / mobState.getMaxHealth()
                    : 1.0;

            tickDissonance(bossEntity, owner, currentTick);
            tickLaserPhase(bossEntity, owner, currentTick);
            tickYangGlyph(bossEntity, owner, hpRatio, currentTick);
            tickNukekubiFixations(bossEntity, owner, hpRatio, currentTick);
        }

        if (currentTick % 10L == 0L) {
            syncBossNameplate(bossEntity, mobState, currentTick);
        }
    }

    private void tickDissonance(EnderMan boss, ServerPlayer owner, long currentTick) {
        if (state.isLaserActive()) {
            return;
        }
        // Periodic Dissonance AoE aura (half DPS) when within 12 blocks
        if (currentTick >= nextAuraDamageTick) {
            nextAuraDamageTick = currentTick + 20L;
            if (boss.distanceToSqr(owner) <= 144.0) {
                DamageEngine.handleMobAttackPlayer(boss, owner, level, state.getEffectiveDps() * 0.5, false);
            }
        }
        // Periodic Dissonance teleport behind/beside player (only outside Hitshield)
        if (state.getPhase() == Phase.NORMAL && currentTick >= nextTeleportTick) {
            nextTeleportTick = currentTick + 100L;
            Vec3 look = owner.getLookAngle();
            double angle = Math.atan2(look.z, look.x) + Math.PI + (ThreadLocalRandom.current().nextDouble() - 0.5) * 1.2;
            double tx = owner.getX() + Math.cos(angle) * 2.5;
            double tz = owner.getZ() + Math.sin(angle) * 2.5;
            double ty = owner.getY();
            BlockPos targetPos = BlockPos.containing(tx, ty, tz);
            if (level.getBlockState(targetPos).getCollisionShape(level, targetPos).isEmpty()) {
                level.sendParticles(ParticleTypes.PORTAL, boss.getX(), boss.getY() + 1.0, boss.getZ(),
                        12, 0.3, 0.6, 0.3, 0.1);
                boss.teleportTo(level, tx, ty, tz, Set.of(), boss.getYRot(), boss.getXRot(), false);
                level.playSound(null, tx, ty, tz, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.8f, 1.0f);
            }
        }
    }

    private void tickLaserPhase(EnderMan boss, ServerPlayer owner, long currentTick) {
        if (!state.isLaserActive()) {
            return;
        }
        laserAngleRad += 0.032; // ~1.83 deg/tick
        double originX = boss.getX();
        double originY = boss.getY() + 1.5;
        double originZ = boss.getZ();
        double beamLength = 14.0;

        if (currentTick % 2L == 0L) {
            for (int b = 0; b < 3; b++) {
                double theta = laserAngleRad + (b * (2.0 * Math.PI / 3.0));
                double dx = Math.cos(theta);
                double dz = Math.sin(theta);
                for (double d = 1.5; d <= beamLength; d += 1.0) {
                    level.sendParticles(
                            ParticleTypes.WITCH,
                            originX + dx * d,
                            originY,
                            originZ + dz * d,
                            1, 0.02, 0.02, 0.02, 0.0
                    );
                }
            }
        }

        // Proximity punish within 2.5 blocks (10% Max HP True Damage every 10 ticks)
        double distSq = boss.distanceToSqr(owner);
        if (distSq <= 2.5 * 2.5 && currentTick >= nextLaserProximityTick) {
            nextLaserProximityTick = currentTick + 10L;
            double maxHp = StatPipeline.getStats(owner).get(Stat.HEALTH);
            DamageEngine.handleMobAttackPlayer(boss, owner, level, maxHp * 0.10, true);
            return;
        }

        // Beam hit check (25% Max HP True Damage + Broken Heart Radiation stack)
        if (currentTick >= nextLaserBeamHitTick && Math.abs(owner.getY() + 0.8 - originY) <= 2.2) {
            double px = owner.getX() - originX;
            double pz = owner.getZ() - originZ;
            for (int b = 0; b < 3; b++) {
                double theta = laserAngleRad + (b * (2.0 * Math.PI / 3.0));
                double dx = Math.cos(theta);
                double dz = Math.sin(theta);
                double proj = px * dx + pz * dz;
                if (proj >= 0.5 && proj <= beamLength) {
                    double perp = Math.abs(px * dz - pz * dx);
                    if (perp <= 0.9) {
                        nextLaserBeamHitTick = currentTick + 10L;
                        double maxHp = StatPipeline.getStats(owner).get(Stat.HEALTH);
                        DamageEngine.handleMobAttackPlayer(boss, owner, level, maxHp * 0.25, true);
                        SlayerQuestManager.addHealingReductionStack(owner.getUUID(), currentTick);
                        break;
                    }
                }
            }
        }
    }

    private void tickYangGlyph(EnderMan boss, ServerPlayer owner, double hpRatio, long currentTick) {
        if (activeGlyph != null) {
            double dx = owner.getX() - activeGlyph.x;
            double dy = owner.getY() - activeGlyph.y;
            double dz = owner.getZ() - activeGlyph.z;
            if (dx * dx + dy * dy + dz * dz <= 2.2 * 2.2) {
                level.playSound(null, activeGlyph.x, activeGlyph.y, activeGlyph.z,
                        SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0f, 1.3f);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                        activeGlyph.x, activeGlyph.y + 0.7, activeGlyph.z,
                        12, 0.3, 0.3, 0.3, 0.05);
                activeGlyph.discard();
                activeGlyph = null;
                return;
            }
            if (currentTick >= activeGlyph.expiresAtTick) {
                level.sendParticles(ParticleTypes.EXPLOSION_EMITTER,
                        activeGlyph.x, activeGlyph.y + 0.5, activeGlyph.z,
                        1, 0.0, 0.0, 0.0, 0.0);
                level.playSound(null, activeGlyph.x, activeGlyph.y, activeGlyph.z,
                        SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.2f, 0.8f);
                activeGlyph.discard();
                activeGlyph = null;
                double maxHp = StatPipeline.getStats(owner).get(Stat.HEALTH);
                DamageEngine.handleMobAttackPlayer(boss, owner, level, maxHp * 1000.0, true);
                return;
            }
            if (activeGlyph.labelDisplay != null && !activeGlyph.labelDisplay.isRemoved()) {
                double secs = Math.max(0.0, (activeGlyph.expiresAtTick - currentTick) / 20.0);
                activeGlyph.labelDisplay.setText(Component.literal(String.format(Locale.ROOT, "✦ %.1fs", secs))
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            }
            return;
        }

        if (state.isYangGlyphEligible(hpRatio) && currentTick >= nextGlyphTick) {
            nextGlyphTick = currentTick + YANG_GLYPH_INTERVAL_TICKS;
            BlockPos pos = findSafeGroundNearby(boss.getX(), boss.getY(), boss.getZ(), 4.0, 8.0);
            if (pos != null) {
                double gx = pos.getX() + 0.5;
                double gy = pos.getY();
                double gz = pos.getZ() + 0.5;

                Display.BlockDisplay blockDisplay = new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY, level);
                blockDisplay.setPos(gx - 0.5, gy, gz - 0.5);
                blockDisplay.setBlockState(Blocks.BEACON.defaultBlockState());
                blockDisplay.setBrightnessOverride(Brightness.FULL_BRIGHT);
                level.addFreshEntity(blockDisplay);

                Display.TextDisplay label = new Display.TextDisplay(EntityTypes.TEXT_DISPLAY, level);
                label.setPos(gx, gy + 1.4, gz);
                label.setBillboardConstraints(Display.BillboardConstraints.CENTER);
                label.setBrightnessOverride(Brightness.FULL_BRIGHT);
                label.setText(Component.literal("✦ 5.0s").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                level.addFreshEntity(label);

                activeGlyph = new ActiveGlyph(gx, gy, gz, currentTick + YANG_GLYPH_FUSE_TICKS, blockDisplay, label);
                level.playSound(null, gx, gy, gz, SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 0.9f, 1.4f);
            }
        }
    }

    private void tickNukekubiFixations(EnderMan boss, ServerPlayer owner, double hpRatio, long currentTick) {
        if (state.isNukekubiEligible(hpRatio)
                && activeHeads.size() < NUKEKUBI_MAX_HEADS
                && currentTick >= nextNukekubiTick) {
            nextNukekubiTick = currentTick + NUKEKUBI_INTERVAL_TICKS;
            double angle = ThreadLocalRandom.current().nextDouble() * Math.PI * 2.0;
            double dist = 3.0 + ThreadLocalRandom.current().nextDouble() * 3.0;
            double hx = boss.getX() + Math.cos(angle) * dist;
            double hy = boss.getY() + 1.6;
            double hz = boss.getZ() + Math.sin(angle) * dist;

            Display.ItemDisplay head = new Display.ItemDisplay(EntityTypes.ITEM_DISPLAY, level);
            head.setPos(hx, hy, hz);
            head.setBillboardConstraints(Display.BillboardConstraints.CENTER);
            head.setBrightnessOverride(Brightness.FULL_BRIGHT);
            ItemStack skullStack = MenuIcons.texturedHead(TEX_NUKEKUBI_HEAD, "", ChatFormatting.DARK_PURPLE, List.of());
            head.setItemStack(skullStack);
            head.setItemTransform(ItemDisplayContext.HEAD);
            head.setTransformation(new Transformation(null, null, new Vector3f(1.25f, 1.25f, 1.25f), null));
            if (level.addFreshEntity(head)) {
                activeHeads.add(new ActiveNukekubi(hx, hy, hz, head));
                level.playSound(null, hx, hy, hz, SoundEvents.ENDERMAN_STARE, SoundSource.HOSTILE, 0.7f, 1.5f);
            }
        }

        if (activeHeads.isEmpty()) {
            return;
        }

        Vec3 eye = owner.getEyePosition();
        Vec3 look = owner.getLookAngle().normalize();
        Iterator<ActiveNukekubi> it = activeHeads.iterator();
        while (it.hasNext()) {
            ActiveNukekubi head = it.next();
            if (head.display == null || head.display.isRemoved()) {
                it.remove();
                continue;
            }
            Vec3 toHead = new Vec3(head.x - eye.x, head.y - eye.y, head.z - eye.z);
            double dist = toHead.length();
            if (dist <= 22.0 && dist > 1e-4 && look.dot(toHead.scale(1.0 / dist)) >= 0.965) {
                head.stareTicks++;
                if (head.stareTicks >= NUKEKUBI_STARE_TICKS) {
                    level.sendParticles(ParticleTypes.PORTAL, head.x, head.y, head.z, 10, 0.2, 0.2, 0.2, 0.1);
                    level.playSound(null, head.x, head.y, head.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.7f, 1.6f);
                    head.discard();
                    it.remove();
                }
            } else {
                head.stareTicks = Math.max(0, head.stareTicks - 1);
            }
        }

        if (!activeHeads.isEmpty() && currentTick >= nextNukekubiDamageTick) {
            nextNukekubiDamageTick = currentTick + 20L;
            double dmg = BossState.computeNukekubiDps(state.getTierDef().tier(), activeHeads.size());
            DamageEngine.handleMobAttackPlayer(boss, owner, level, dmg, false);
        }
    }

    private BlockPos findSafeGroundNearby(double cx, double cy, double cz, double minR, double maxR) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        for (int attempt = 0; attempt < 10; attempt++) {
            double angle = rng.nextDouble() * Math.PI * 2.0;
            double r = minR + rng.nextDouble() * (maxR - minR);
            int x = (int) Math.floor(cx + Math.cos(angle) * r);
            int z = (int) Math.floor(cz + Math.sin(angle) * r);
            int baseY = (int) Math.floor(cy);
            for (int dy = 3; dy >= -4; dy--) {
                BlockPos feet = new BlockPos(x, baseY + dy, z);
                if (!level.getBlockState(feet.below()).getCollisionShape(level, feet.below()).isEmpty()
                        && level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()) {
                    return feet;
                }
            }
        }
        return null;
    }

    private void syncBossNameplate(EnderMan boss, MobHealthManager.SkyblockMobState mobState, long currentTick) {
        int secsLeft = getRemainingSeconds(currentTick);
        String timerStr = String.format(Locale.ROOT, "%02d:%02d", secsLeft / 60, secsLeft % 60);

        Component statusPart;
        if (state.isHitshieldActive()) {
            statusPart = Component.literal("Hits: ").withStyle(ChatFormatting.LIGHT_PURPLE)
                    .append(Component.literal(Integer.toString(state.getHitsRemaining())).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD));
        } else if (state.isLaserActive()) {
            statusPart = Component.literal("IMMUNE").withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
        } else {
            double ratio = mobState.getMaxHealth() > 0.0
                    ? mobState.getCurrentHealth() / mobState.getMaxHealth()
                    : 0.0;
            ChatFormatting hpColor = ratio > 0.5 ? ChatFormatting.GREEN : ChatFormatting.YELLOW;
            statusPart = Component.literal(MobHealthManager.formatCompact(mobState.getCurrentHealth())).withStyle(hpColor)
                    .append(Component.literal("/").withStyle(ChatFormatting.WHITE))
                    .append(Component.literal(MobHealthManager.formatCompact(mobState.getMaxHealth())).withStyle(ChatFormatting.GREEN))
                    .append(Component.literal(SkyblockIcons.HEALTH).withStyle(ChatFormatting.RED));
        }

        Component nameplate = Component.literal(SkyblockIcons.SKULL + " ").withStyle(ChatFormatting.RED)
                .append(Component.literal(state.getTierDef().bossTitle() + " ").withStyle(ChatFormatting.DARK_PURPLE))
                .append(statusPart)
                .append(Component.literal("  " + timerStr).withStyle(ChatFormatting.RED));
        boss.setCustomName(nameplate);
        boss.setCustomNameVisible(true);
    }

    @Override
    public void onKilled(ServerPlayer killer) {
        cleanupChildren();
    }

    @Override
    public void despawn(MinecraftServer server) {
        cleanupChildren();
        Entity e = level.getEntity(entityId);
        if (e != null && !e.isRemoved()) {
            MobHealthManager.remove(entityId);
            e.discard();
        }
    }

    private void cleanupChildren() {
        if (activeGlyph != null) {
            activeGlyph.discard();
            activeGlyph = null;
        }
        for (ActiveNukekubi head : activeHeads) {
            head.discard();
        }
        activeHeads.clear();
    }
}
