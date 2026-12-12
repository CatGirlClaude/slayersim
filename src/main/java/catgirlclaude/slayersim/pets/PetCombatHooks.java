package catgirlclaude.slayersim.pets;

import catgirlclaude.slayersim.combat.DamageContext;
import catgirlclaude.slayersim.combat.DamageEngine;
import catgirlclaude.slayersim.combat.DamageResult;
import catgirlclaude.slayersim.combat.MobHealthManager;
import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.stats.PlayerBuffManager;
import catgirlclaude.slayersim.stats.PlayerVitals;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatModifier;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.world.IslandId;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.EnderMan;

import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Combat, utility, and passive perk hooks for active pets and held Pet Items.
 */
public final class PetCombatHooks {

    private static final long PHOENIX_REKINDLE_COOLDOWN_TICKS = 1200L; // 60s
    private static final Map<UUID, Long> PHOENIX_REKINDLE_READY_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> PHOENIX_STRIKE_COUNTER = new ConcurrentHashMap<>();
    private static final List<FourthFlareBurn> ACTIVE_BURNS = new LinkedList<>();

    private record FourthFlareBurn(
            UUID attackerId,
            UUID targetId,
            ServerLevel level,
            double damagePerSecond,
            long nextTick,
            int remainingTicks
    ) {
    }

    private PetCombatHooks() {
    }

    private record ActivePetInfo(PetStorage.PetRecord record, PetType type, Rarity effectiveRarity, int level) {
    }

    private static ActivePetInfo resolveActive(SkyblockProfile profile) {
        if (profile == null || profile.getPetStorage() == null) {
            return null;
        }
        Optional<PetStorage.PetRecord> activeOpt = profile.getPetStorage().getActivePet();
        if (activeOpt.isEmpty()) {
            return null;
        }
        PetStorage.PetRecord record = activeOpt.get();
        PetType type = PetRegistry.get(record.petTypeId());
        if (type == null) {
            return null;
        }
        Rarity base = Optional.ofNullable(Rarity.fromName(record.rarity())).orElse(type.lowestRarity());
        Rarity effective = PetStatCalculator.computeEffectiveRarity(record);
        int level = PetLeveling.getLevelForXp(type, base, record.xp());
        return new ActivePetInfo(record, type, effective, level);
    }

    public static double getAdditiveDamageBonus(ServerPlayer attacker, LivingEntity target, SkyblockProfile profile) {
        ActivePetInfo info = resolveActive(profile);
        if (info == null) {
            return 0.0;
        }
        double bonus = 0.0;
        switch (info.type().id()) {
            case "ENDER_DRAGON" -> {
                if (target instanceof EnderMan) {
                    bonus += 2.0 * info.level();
                }
            }
            case "GOLDEN_DRAGON" -> {
                if (info.level() >= 101 && profile != null) {
                    int t = info.level() - 100;
                    double perMillion = 0.125 + 0.00125 * t;
                    double maxPct = 125.0 + 1.25 * t;
                    double millions = Math.max(0.0, profile.getPurse()) / 1_000_000.0;
                    bonus += Math.min(maxPct, millions * perMillion);
                }
            }
            default -> {
            }
        }
        return bonus;
    }

    public static double getIncomingDamageMultiplier(ServerPlayer target, Entity attacker, SkyblockProfile profile) {
        ActivePetInfo info = resolveActive(profile);
        if (info == null) {
            return 1.0;
        }
        if ("ENDERMAN".equals(info.type().id()) && attacker instanceof EnderMan) {
            double mult = switch (info.effectiveRarity()) {
                case COMMON -> 0.1;
                case UNCOMMON, RARE -> 0.2;
                default -> 0.3;
            };
            double reductionPct = mult * info.level();
            return Math.max(0.0, 1.0 - reductionPct / 100.0);
        }
        return 1.0;
    }

    public static boolean tryTriggerPhoenixRekindle(
            ServerPlayer target,
            SkyblockProfile profile,
            StatBlock stats,
            PlayerVitals.State vitals,
            long nowTick
    ) {
        ActivePetInfo info = resolveActive(profile);
        if (info == null || !"PHOENIX".equals(info.type().id())) {
            return false;
        }
        Long readyAt = PHOENIX_REKINDLE_READY_TICK.get(target.getUUID());
        if (readyAt != null && nowTick < readyAt) {
            return false;
        }

        double maxHp = Math.max(1.0, stats.get(Stat.HEALTH));
        vitals.heal(Math.max(1.0, maxHp * 0.05), stats.with(Stat.VITALITY, 100.0));
        long immuneTicks = Math.round((2.0 + 0.02 * info.level()) * 20.0);
        vitals.grantInvulnerability(nowTick, immuneTicks);

        double bonusStrength = 10.0 + 0.1 * info.level();
        PlayerBuffManager.addStatBuff(
                target.getUUID(),
                "phoenix_rekindle",
                Stat.STRENGTH,
                bonusStrength,
                StatModifier.ModifierType.FLAT,
                nowTick + immuneTicks
        );
        StatPipeline.invalidate(target.getUUID());

        PHOENIX_REKINDLE_READY_TICK.put(target.getUUID(), nowTick + PHOENIX_REKINDLE_COOLDOWN_TICKS);

        target.level().playSound(
                null,
                target.getX(), target.getY(), target.getZ(),
                SoundEvents.TOTEM_USE,
                SoundSource.PLAYERS,
                0.8f, 1.2f
        );
        target.sendSystemMessage(Component.literal("Your ")
                .withStyle(ChatFormatting.RED)
                .append(Component.literal("Phoenix Pet").withStyle(ChatFormatting.RED, ChatFormatting.BOLD))
                .append(Component.literal(" saved you from certain death!").withStyle(ChatFormatting.YELLOW)));
        return true;
    }

    public static void onPlayerMeleeHit(
            ServerPlayer attacker,
            LivingEntity target,
            SkyblockProfile profile,
            StatBlock stats,
            long nowTick
    ) {
        ActivePetInfo info = resolveActive(profile);
        if (info == null || !"PHOENIX".equals(info.type().id())) {
            return;
        }
        int hits = PHOENIX_STRIKE_COUNTER.merge(attacker.getUUID(), 1, Integer::sum);
        if (hits % 4 != 0) {
            return;
        }
        int seconds = Math.max(1, (int) Math.round(2.0 + 0.02 * info.level()));
        double mult = 1.0 + 0.12 * info.level();
        double dps = Math.max(1.0, stats.get(Stat.CRIT_DAMAGE) * mult);
        if (target.level() instanceof ServerLevel level) {
            ACTIVE_BURNS.add(new FourthFlareBurn(
                    attacker.getUUID(),
                    target.getUUID(),
                    level,
                    dps,
                    nowTick + 20L,
                    seconds
            ));
        }
    }

    public static void onMobKilled(ServerPlayer attacker, LivingEntity target, SkyblockProfile profile) {
        if (attacker == null || profile == null || profile.getPetStorage() == null) {
            return;
        }
        PetStorage storage = profile.getPetStorage();
        boolean ownsLvl200Gdrag = storage.getOwnedPets().stream().anyMatch(p -> {
            PetType t = PetRegistry.get(p.petTypeId());
            if (t == null || !"GOLDEN_DRAGON".equals(t.id())) {
                return false;
            }
            Rarity r = Optional.ofNullable(Rarity.fromName(p.rarity())).orElse(t.lowestRarity());
            return PetLeveling.getLevelForXp(t, r, p.xp()) >= 200;
        });
        if (ownsLvl200Gdrag) {
            long maxedOtherCombatPets = storage.getOwnedPets().stream()
                    .filter(p -> {
                        PetType t = PetRegistry.get(p.petTypeId());
                        if (t == null || "GOLDEN_DRAGON".equals(t.id())) return false;
                        if (t.favoriteSkill() != catgirlclaude.slayersim.stats.SkillType.COMBAT) return false;
                        Rarity r = Optional.ofNullable(Rarity.fromName(p.rarity())).orElse(t.lowestRarity());
                        return PetLeveling.getLevelForXp(t, r, p.xp()) >= t.maxLevel();
                    })
                    .map(p -> PetRegistry.get(p.petTypeId()).id())
                    .distinct()
                    .count();
            if (maxedOtherCombatPets > 0L) {
                profile.addPurse(5.0 * maxedOtherCombatPets);
            }
        }
    }

    public static double getBonusCombatWisdomForMob(SkyblockProfile profile, LivingEntity target) {
        ActivePetInfo info = resolveActive(profile);
        if (info == null || target == null) {
            return 0.0;
        }
        if ("ENDERMAN".equals(info.type().id())
                && info.effectiveRarity().ordinal() >= Rarity.MYTHIC.ordinal()
                && target instanceof EnderMan) {
            return 0.5 * info.level();
        }
        if ("SUBZERO_WISP".equals(info.type().id()) && target instanceof Blaze) {
            return 0.5 * info.level();
        }
        return 0.0;
    }

    public static boolean hasKnockbackImmunity(SkyblockProfile profile) {
        ActivePetInfo info = resolveActive(profile);
        if (info == null) {
            return false;
        }
        return info.record().heldItemId()
                .map(PetItemRegistry::get)
                .map(PetItemType::isKnockbackImmune)
                .orElse(false);
    }

    public static double getManaRegenMultiplier(SkyblockProfile profile) {
        ActivePetInfo info = resolveActive(profile);
        if (info != null && "SUBZERO_WISP".equals(info.type().id())) {
            return 1.4;
        }
        return 1.0;
    }

    public static boolean hasPrivateIslandFlight(SkyblockProfile profile) {
        ActivePetInfo info = resolveActive(profile);
        return info != null
                && "PHOENIX".equals(info.type().id())
                && info.effectiveRarity().ordinal() >= Rarity.VERY_SPECIAL.ordinal();
    }

    public static boolean keepsCoinsOnDeath(SkyblockProfile profile) {
        return hasPrivateIslandFlight(profile);
    }

    public static double getCollectionDropMultiplier(SkyblockProfile profile) {
        ActivePetInfo info = resolveActive(profile);
        if (info != null
                && "BLACK_CAT".equals(info.type().id())
                && info.effectiveRarity().ordinal() >= Rarity.MYTHIC.ordinal()) {
            return 1.0 + (0.15 * info.level()) / 100.0;
        }
        return 1.0;
    }

    public static double getDeployableDurationMultiplier(SkyblockProfile profile) {
        ActivePetInfo info = resolveActive(profile);
        if (info != null && info.record().heldItemId()
                .map(PetItemRegistry::get)
                .map(PetItemType::isDoubleDeployableDuration)
                .orElse(false)) {
            return 2.0;
        }
        return 1.0;
    }

    public static void tickBurnEffects(MinecraftServer server) {
        if (ACTIVE_BURNS.isEmpty()) {
            return;
        }
        long now = server.getTickCount();
        List<FourthFlareBurn> nextQueue = new LinkedList<>();
        Iterator<FourthFlareBurn> it = ACTIVE_BURNS.iterator();
        while (it.hasNext()) {
            FourthFlareBurn burn = it.next();
            if (now < burn.nextTick()) {
                continue;
            }
            it.remove();
            ServerPlayer attacker = server.getPlayerList().getPlayer(burn.attackerId());
            Entity targetEntity = burn.level().getEntity(burn.targetId());
            if (attacker == null || !(targetEntity instanceof LivingEntity target) || DamageEngine.isTargetDead(target)) {
                continue;
            }
            MobHealthManager.SkyblockMobState state = MobHealthManager.getState(target.getUUID());
            if (state == null || state.getCurrentHealth() <= 0.0) {
                continue;
            }
            StatBlock stats = StatPipeline.getStats(attacker);
            SkyblockProfile profile = ProfileManager.getProfile(attacker);
            DamageEngine.applyPlayerHitToMob(
                    attacker,
                    target,
                    burn.level(),
                    stats,
                    profile,
                    state,
                    DamageContext.ability(burn.damagePerSecond(), 0.0, 0.0, 1.0, state.getDefense())
            );
            if (burn.remainingTicks() > 1) {
                nextQueue.add(new FourthFlareBurn(
                        burn.attackerId(),
                        burn.targetId(),
                        burn.level(),
                        burn.damagePerSecond(),
                        now + 20L,
                        burn.remainingTicks() - 1
                ));
            }
        }
        ACTIVE_BURNS.addAll(nextQueue);
    }

    public static void clearPlayer(UUID playerId) {
        if (playerId != null) {
            PHOENIX_REKINDLE_READY_TICK.remove(playerId);
            PHOENIX_STRIKE_COUNTER.remove(playerId);
            ACTIVE_BURNS.removeIf(b -> b.attackerId().equals(playerId));
        }
    }

    public static void clearAll() {
        PHOENIX_REKINDLE_READY_TICK.clear();
        PHOENIX_STRIKE_COUNTER.clear();
        ACTIVE_BURNS.clear();
    }
}
