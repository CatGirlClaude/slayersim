package catgirlclaude.slayersim.slayer;

import catgirlclaude.slayersim.combat.DamageContext;
import catgirlclaude.slayersim.combat.DamageEngine;
import catgirlclaude.slayersim.combat.MobHealthManager;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.data.SlayerStorage;
import catgirlclaude.slayersim.data.SlayerStorage.ActiveQuest;
import catgirlclaude.slayersim.data.SlayerStorage.SlayerQuestPhase;
import catgirlclaude.slayersim.logging.SlayerSimLogger;
import catgirlclaude.slayersim.stats.PlayerVitals;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ScoreboardManager;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import catgirlclaude.slayersim.world.DropDelivery;
import catgirlclaude.slayersim.world.IslandId;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Coordinates the Slayer quest loop, miniboss spawning, active boss controllers,
 * healing reduction debuffs, Auto-Slayer chaining, and sidebar scoreboard status.
 */
public final class SlayerQuestManager {

    private static final long RADIATION_DURATION_TICKS = 1800L; // 90 seconds

    private static final Map<UUID, SlayerBossController> ACTIVE_BOSSES_BY_ENTITY = new ConcurrentHashMap<>();
    private static final Map<UUID, SlayerBossController> ACTIVE_BOSSES_BY_OWNER = new ConcurrentHashMap<>();
    private static final Set<UUID> MINIBOSS_ENTITIES = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, List<Long>> RADIATION_STACKS = new ConcurrentHashMap<>();

    private SlayerQuestManager() {
    }

    // -------------------------------------------------------------------------
    // Sidebar Status Formatting (pure, unit-tested)
    // -------------------------------------------------------------------------

    public static ScoreboardManager.SlayerSidebarStatus getSidebarStatus(ServerPlayer player) {
        if (player == null) {
            return null;
        }
        SkyblockProfile profile = ProfileManager.getProfile(player);
        return buildSidebarStatus(profile.getSlayerStorage().getActiveQuest());
    }

    public static ScoreboardManager.SlayerSidebarStatus buildSidebarStatus(ActiveQuest quest) {
        if (quest == null) {
            return null;
        }
        SlayerTierDef tierDef = SlayerTierDef.get(quest.type(), quest.tier());
        String header = tierDef != null ? tierDef.bossTitle() : quest.type().getBossName();
        String progress = switch (quest.phase()) {
            case GATHERING_XP -> {
                double req = tierDef != null ? tierDef.combatXpRequired() : 0.0;
                yield String.format(Locale.ROOT, "(%,.0f/%,.0f) Combat XP", quest.combatXpProgress(), req);
            }
            case BOSS_ACTIVE -> "Slay the boss!";
            case BOSS_SLAIN -> "Boss slain!";
            case FAILED -> "Quest failed!";
        };
        return new ScoreboardManager.SlayerSidebarStatus(header, progress);
    }

    // -------------------------------------------------------------------------
    // Quest Lifecycle Actions
    // -------------------------------------------------------------------------

    public static boolean startQuest(ServerPlayer player, SlayerType type, int tier) {
        if (player == null || type == null) {
            return false;
        }
        SlayerTierDef tierDef = SlayerTierDef.get(type, tier);
        if (tierDef == null) {
            player.sendSystemMessage(MenuIcons.plain("Unsupported Slayer tier.", ChatFormatting.RED));
            return false;
        }

        SkyblockProfile profile = ProfileManager.getProfile(player);
        SlayerStorage storage = profile.getSlayerStorage();
        ActiveQuest existing = storage.getActiveQuest();
        if (existing != null) {
            if (existing.phase() == SlayerQuestPhase.BOSS_SLAIN) {
                player.sendSystemMessage(MenuIcons.plain("Claim your completed Slayer quest first! (/slayer claim)", ChatFormatting.RED));
                return false;
            }
            if (existing.phase() == SlayerQuestPhase.GATHERING_XP || existing.phase() == SlayerQuestPhase.BOSS_ACTIVE) {
                player.sendSystemMessage(MenuIcons.plain("You already have an active Slayer quest! Use /slayer cancel to abandon it.", ChatFormatting.RED));
                return false;
            }
            // Clear FAILED quest automatically when starting a new one
            storage.clearActiveQuest();
        }

        long cost = tierDef.computeStartCost(profile);
        if (profile.getPurse() >= cost) {
            profile.addPurse(-cost);
        } else if (!profile.isSandboxMode()) {
            player.sendSystemMessage(MenuIcons.plain(
                    String.format(Locale.ROOT, "You need %,d Coins to start this Slayer quest!", cost),
                    ChatFormatting.RED));
            return false;
        }

        storage.setActiveQuest(new ActiveQuest(type, tier, 0.0, SlayerQuestPhase.GATHERING_XP));
        profile.markDirty();
        ScoreboardManager.updatePlayer(player);

        player.sendSystemMessage(MenuIcons.line(
                MenuIcons.text("  ", ChatFormatting.DARK_PURPLE),
                MenuIcons.bold("SLAYER QUEST STARTED!", ChatFormatting.DARK_PURPLE)
        ));
        player.sendSystemMessage(MenuIcons.line(
                MenuIcons.text("   " + SkyblockIcons.ARROW_RIGHT + " ", ChatFormatting.DARK_PURPLE),
                MenuIcons.text("Slay ", ChatFormatting.GRAY),
                MenuIcons.text(String.format(Locale.ROOT, "%,.0f Combat XP", tierDef.combatXpRequired()), ChatFormatting.LIGHT_PURPLE),
                MenuIcons.text(" worth of ", ChatFormatting.GRAY),
                MenuIcons.text(type == SlayerType.ENDERMAN ? "Endermen" : "Blazes", ChatFormatting.WHITE),
                MenuIcons.text("!", ChatFormatting.GRAY)
        ));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7f, 1.1f);
        SlayerSimLogger.info(SlayerSimLogger.Category.MOB,
                player.getName().getString() + " started " + tierDef.bossTitle());
        return true;
    }

    public static boolean spawnBossDirect(ServerPlayer player, SlayerType type, int tier) {
        if (player == null || type == null) {
            return false;
        }
        SlayerTierDef tierDef = SlayerTierDef.get(type, tier);
        if (tierDef == null) {
            player.sendSystemMessage(MenuIcons.plain("Unsupported Slayer tier.", ChatFormatting.RED));
            return false;
        }
        despawnOwnerBoss(player.getUUID(), player.level().getServer());

        SkyblockProfile profile = ProfileManager.getProfile(player);
        SlayerStorage storage = profile.getSlayerStorage();
        storage.setActiveQuest(new ActiveQuest(type, tier, tierDef.combatXpRequired(), SlayerQuestPhase.BOSS_ACTIVE));
        profile.markDirty();

        Vec3 look = player.getLookAngle();
        double horiz = Math.hypot(look.x, look.z);
        double dx = horiz > 1e-4 ? (look.x / horiz) * 3.0 : 0.0;
        double dz = horiz > 1e-4 ? (look.z / horiz) * 3.0 : 3.0;

        ServerLevel level = (ServerLevel) player.level();
        SlayerBossController boss = spawnBossController(player, tierDef, level,
                player.getX() + dx, player.getY(), player.getZ() + dz);
        if (boss == null) {
            storage.clearActiveQuest();
            profile.markDirty();
            ScoreboardManager.updatePlayer(player);
            player.sendSystemMessage(MenuIcons.plain("Failed to spawn Slayer boss.", ChatFormatting.RED));
            return false;
        }
        announceBossSpawn(player, tierDef, level);
        ScoreboardManager.updatePlayer(player);
        return true;
    }

    public static boolean claimQuest(ServerPlayer player) {
        if (player == null) {
            return false;
        }
        SkyblockProfile profile = ProfileManager.getProfile(player);
        SlayerStorage storage = profile.getSlayerStorage();
        ActiveQuest quest = storage.getActiveQuest();
        if (quest == null) {
            player.sendSystemMessage(MenuIcons.plain("You do not have an active Slayer quest.", ChatFormatting.RED));
            return false;
        }
        if (quest.phase() == SlayerQuestPhase.BOSS_SLAIN) {
            storage.clearActiveQuest();
            profile.markDirty();
            ScoreboardManager.updatePlayer(player);
            player.sendSystemMessage(MenuIcons.plain("Claimed Slayer quest completion!", ChatFormatting.GREEN));
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, 1.3f);
            return true;
        }
        if (quest.phase() == SlayerQuestPhase.FAILED) {
            storage.clearActiveQuest();
            profile.markDirty();
            ScoreboardManager.updatePlayer(player);
            player.sendSystemMessage(MenuIcons.plain("Cleared failed Slayer quest.", ChatFormatting.YELLOW));
            return true;
        }
        player.sendSystemMessage(MenuIcons.plain("Defeat your Slayer boss before claiming! Use /slayer cancel to abandon.", ChatFormatting.RED));
        return false;
    }

    public static boolean cancelQuest(ServerPlayer player) {
        if (player == null) {
            return false;
        }
        SkyblockProfile profile = ProfileManager.getProfile(player);
        SlayerStorage storage = profile.getSlayerStorage();
        ActiveQuest quest = storage.getActiveQuest();
        despawnOwnerBoss(player.getUUID(), player.level().getServer());
        clearRadiation(player.getUUID());
        if (quest == null) {
            player.sendSystemMessage(MenuIcons.plain("No active Slayer quest to cancel.", ChatFormatting.RED));
            return false;
        }
        storage.clearActiveQuest();
        profile.markDirty();
        ScoreboardManager.updatePlayer(player);
        player.sendSystemMessage(MenuIcons.plain("Your Slayer quest has been cancelled.", ChatFormatting.YELLOW));
        return true;
    }

    // -------------------------------------------------------------------------
    // Combat & Tick Integration
    // -------------------------------------------------------------------------

    public static SlayerBossController.HitInterceptResult interceptBossHit(
            ServerPlayer attacker,
            LivingEntity target,
            ServerLevel level,
            StatBlock stats,
            SkyblockProfile profile,
            DamageContext ctx
    ) {
        if (target == null) {
            return SlayerBossController.HitInterceptResult.allow(stats, ctx);
        }
        SlayerBossController boss = ACTIVE_BOSSES_BY_ENTITY.get(target.getUUID());
        if (boss == null) {
            return SlayerBossController.HitInterceptResult.allow(stats, ctx);
        }
        return boss.interceptPlayerHit(attacker, ctx, stats, profile, level.getServer().getTickCount());
    }

    public static void onBossDamaged(
            ServerPlayer attacker,
            LivingEntity target,
            double finalDamage,
            MobHealthManager.SkyblockMobState mobState
    ) {
        if (target == null || mobState == null || !(target.level() instanceof ServerLevel level)) {
            return;
        }
        SlayerBossController boss = ACTIVE_BOSSES_BY_ENTITY.get(target.getUUID());
        if (boss != null) {
            boss.onDamageApplied(
                    attacker,
                    finalDamage,
                    mobState.getCurrentHealth(),
                    mobState.getMaxHealth(),
                    level.getServer().getTickCount()
            );
        }
    }

    public static void onMobKilled(
            ServerPlayer killer,
            LivingEntity killed,
            MobHealthManager.SkyblockMobState mobState,
            double combatXpAwarded
    ) {
        if (killed == null) {
            return;
        }
        SlayerBossController boss = ACTIVE_BOSSES_BY_ENTITY.remove(killed.getUUID());
        if (boss != null) {
            ACTIVE_BOSSES_BY_OWNER.remove(boss.getOwnerId(), boss);
            boss.onKilled(killer);
            clearRadiation(boss.getOwnerId());
            ServerPlayer owner = killed.level().getServer().getPlayerList().getPlayer(boss.getOwnerId());
            ServerPlayer beneficiary = owner != null ? owner : killer;
            if (beneficiary != null) {
                ServerLevel dropLevel = killed.level() instanceof ServerLevel sl ? sl : beneficiary.level();
                Vec3 dropOrigin = new Vec3(killed.getX(), killed.getY() + killed.getBbHeight() * 0.5, killed.getZ());
                completeBossSlain(beneficiary, boss.getType(), boss.getTier(), dropLevel, dropOrigin);
            }
            return;
        }

        boolean wasMiniboss = MINIBOSS_ENTITIES.remove(killed.getUUID());
        if (killer == null) {
            return;
        }
        SkyblockProfile profile = ProfileManager.getProfile(killer);
        SlayerStorage storage = profile.getSlayerStorage();
        ActiveQuest quest = storage.getActiveQuest();
        if (quest == null || quest.phase() != SlayerQuestPhase.GATHERING_XP) {
            return;
        }
        if (!matchesQuestMob(quest.type(), killed)) {
            return;
        }

        SlayerTierDef tierDef = SlayerTierDef.get(quest.type(), quest.tier());
        if (tierDef == null) {
            return;
        }
        double nextXp = quest.combatXpProgress() + Math.max(0.0, combatXpAwarded);
        if (nextXp >= tierDef.combatXpRequired()) {
            storage.setActiveQuest(quest.withCombatXpProgress(tierDef.combatXpRequired()).withPhase(SlayerQuestPhase.BOSS_ACTIVE));
            profile.markDirty();
            ServerLevel level = (ServerLevel) killed.level();
            SlayerBossController spawned = spawnBossController(
                    killer, tierDef, level, killed.getX(), killed.getY(), killed.getZ());
            if (spawned != null) {
                announceBossSpawn(killer, tierDef, level);
            }
        } else {
            storage.setActiveQuest(quest.withCombatXpProgress(nextXp));
            profile.markDirty();
            if (!wasMiniboss && quest.type() == SlayerType.ENDERMAN && killed.level() instanceof ServerLevel level) {
                maybeSpawnEndermanMiniboss(killer, quest.tier(), level, killed.getX(), killed.getY(), killed.getZ());
            }
        }
        ScoreboardManager.updatePlayer(killer);
    }

    private static void completeBossSlain(
            ServerPlayer player,
            SlayerType type,
            int tier,
            ServerLevel dropLevel,
            Vec3 dropOrigin
    ) {
        SlayerTierDef tierDef = SlayerTierDef.get(type, tier);
        if (tierDef == null) {
            return;
        }
        SkyblockProfile profile = ProfileManager.getProfile(player);
        SlayerStorage storage = profile.getSlayerStorage();

        int oldLevel = profile.getSlayerLevel(type);
        profile.addSlayerXp(type, tierDef.slayerXpReward());
        int newLevel = profile.getSlayerLevel(type);

        storage.recordSlainTier(type, tier);
        if (tier >= 3) {
            storage.addRngMeterXp(type, tierDef.slayerXpReward());
        }

        StatPipeline.invalidate(player.getUUID());
        StatBlock stats = StatPipeline.getStats(player);
        double totalMagicFind = stats.get(Stat.MAGIC_FIND) + SlayerRewards.getBossMagicFindBonus(type, newLevel);

        SlayerDropTable.RollOutcome outcome = SlayerDropTable.rollDrops(
                type,
                tier,
                newLevel,
                totalMagicFind,
                storage,
                () -> ThreadLocalRandom.current().nextDouble()
        );

        for (SlayerDropTable.RolledDrop drop : outcome.drops()) {
            DropDelivery.deliverMobDrop(
                    dropLevel,
                    dropOrigin,
                    player,
                    () -> SlayerDropTable.createDropStack(drop.drop(), 1),
                    drop.amount(),
                    drop.drop().skyblockId()
            );
            if (drop.drop().category().getAnnouncePrefix() != null) {
                String prefix = drop.drop().category().getAnnouncePrefix();
                ChatFormatting prefixColor = drop.drop().category().getColor();
                String mfStr = String.format(Locale.ROOT, "(+%.0f%% %s Magic Find)", totalMagicFind, SkyblockIcons.MAGIC_FIND);
                player.sendSystemMessage(MenuIcons.line(
                        MenuIcons.bold(prefix + " ", prefixColor),
                        MenuIcons.text(drop.drop().displayName() + " ", drop.drop().nameColor()),
                        MenuIcons.text(mfStr, ChatFormatting.AQUA)
                ));
                if (drop.fromRngMeter()) {
                    player.sendSystemMessage(MenuIcons.plain("  Guaranteed via RNG Meter!", ChatFormatting.LIGHT_PURPLE));
                }
            }
        }

        player.sendSystemMessage(MenuIcons.line(
                MenuIcons.text("  ", ChatFormatting.GREEN),
                MenuIcons.bold("NICE! SLAYER BOSS SLAIN!", ChatFormatting.GREEN)
        ));
        player.sendSystemMessage(MenuIcons.line(
                MenuIcons.text("   " + SkyblockIcons.ARROW_RIGHT + " ", ChatFormatting.DARK_PURPLE),
                MenuIcons.text("+" + tierDef.slayerXpReward() + " " + type.getDisplayName() + " XP", ChatFormatting.LIGHT_PURPLE)
        ));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8f, 1.2f);

        if (newLevel > oldLevel) {
            SlayerLevelUpNotifier.onSlayerLevelUp(player, profile, type, oldLevel, newLevel);
        }

        storage.setActiveQuest(new ActiveQuest(type, tier, tierDef.combatXpRequired(), SlayerQuestPhase.BOSS_SLAIN));
        profile.markDirty();
        ScoreboardManager.updatePlayer(player);

        SlayerSimLogger.info(SlayerSimLogger.Category.MOB,
                player.getName().getString() + " defeated " + tierDef.bossTitle());

        if (storage.isAutoSlayerEnabled() && SlayerRewards.isAutoSlayerUnlocked(profile)) {
            long nextCost = tierDef.computeStartCost(profile);
            if (profile.isSandboxMode() || profile.getPurse() >= nextCost) {
                storage.clearActiveQuest();
                startQuest(player, type, tier);
            } else {
                player.sendSystemMessage(MenuIcons.plain(
                        "Auto-Slayer paused: insufficient coins for the next quest.", ChatFormatting.RED));
            }
        }
    }

    private static void maybeSpawnEndermanMiniboss(
            ServerPlayer player,
            int tier,
            ServerLevel level,
            double x,
            double y,
            double z
    ) {
        double roll = ThreadLocalRandom.current().nextDouble();
        String name;
        int lvl;
        double hp;
        double dmg;
        double xp;

        if (tier == 3 && roll < 0.10) {
            name = "Voidling Devotee";
            lvl = 140;
            hp = 7_500_000.0;
            dmg = 3_000.0;
            xp = 800.0;
        } else if (tier >= 4 && roll < 0.02) {
            name = "Voidcrazed Maniac";
            lvl = 280;
            hp = 30_000_000.0;
            dmg = 9_000.0;
            xp = 5_000.0;
        } else if (tier >= 4 && roll < 0.10) {
            name = "Voidling Radical";
            lvl = 210;
            hp = 15_000_000.0;
            dmg = 5_000.0;
            xp = 2_000.0;
        } else {
            return;
        }

        EnderMan mini = EntityTypes.ENDERMAN.create(level, EntitySpawnReason.SPAWNER);
        if (mini == null) {
            return;
        }
        mini.setPos(x, y, z);
        mini.setPersistenceRequired();
        mini.setTarget(player);
        MobHealthManager.SkyblockMobState miniState = new MobHealthManager.SkyblockMobState(
                name, lvl, hp, 0.0, 0.0, xp, dmg);
        miniState.setSuppressVanillaDrops(true);
        MobHealthManager.registerMob(mini, miniState);
        if (level.addFreshEntity(mini)) {
            MINIBOSS_ENTITIES.add(mini.getUUID());
            player.sendSystemMessage(MenuIcons.line(
                    MenuIcons.bold("SLAYER MINI-BOSS SPAWNED! ", ChatFormatting.RED),
                    MenuIcons.text(name, ChatFormatting.DARK_PURPLE)
            ));
            level.playSound(null, x, y, z, SoundEvents.ENDERMAN_SCREAM, SoundSource.HOSTILE, 0.9f, 0.9f);
        } else {
            MobHealthManager.remove(mini.getUUID());
        }
    }

    private static boolean matchesQuestMob(SlayerType type, LivingEntity entity) {
        return switch (type) {
            case ENDERMAN -> entity instanceof EnderMan;
            case BLAZE -> entity instanceof Blaze;
            default -> false;
        };
    }

    private static SlayerBossController spawnBossController(
            ServerPlayer owner,
            SlayerTierDef tierDef,
            ServerLevel level,
            double x,
            double y,
            double z
    ) {
        long now = level.getServer().getTickCount();
        SlayerBossController controller = switch (tierDef.type()) {
            case ENDERMAN -> VoidgloomSeraphBoss.spawn(level, owner, tierDef, x, y, z, now);
            case BLAZE -> SimpleBlazeBoss.spawn(level, owner, tierDef, x, y, z, now);
            default -> null;
        };
        if (controller != null) {
            ACTIVE_BOSSES_BY_ENTITY.put(controller.getEntityId(), controller);
            ACTIVE_BOSSES_BY_OWNER.put(owner.getUUID(), controller);
        }
        return controller;
    }

    private static void announceBossSpawn(ServerPlayer player, SlayerTierDef tierDef, ServerLevel level) {
        player.sendSystemMessage(MenuIcons.line(
                MenuIcons.text("  ", ChatFormatting.DARK_PURPLE),
                MenuIcons.bold("SLAYER BOSS SPAWNED! ", ChatFormatting.DARK_PURPLE),
                MenuIcons.text(tierDef.bossTitle(), tierDef.color())
        ));
        level.sendParticles(ParticleTypes.EXPLOSION, player.getX(), player.getY() + 1.0, player.getZ(),
                4, 0.5, 0.5, 0.5, 0.05);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.7f, 1.1f);
    }

    // -------------------------------------------------------------------------
    // Broken Heart Radiation Healing Reduction Stacks
    // -------------------------------------------------------------------------

    public static void addHealingReductionStack(UUID playerId, long currentTick) {
        if (playerId == null) {
            return;
        }
        List<Long> stacks = RADIATION_STACKS.computeIfAbsent(playerId, k -> new ArrayList<>());
        synchronized (stacks) {
            stacks.add(currentTick + RADIATION_DURATION_TICKS);
        }
    }

    public static int getHealingReductionStacks(UUID playerId, long currentTick) {
        List<Long> stacks = RADIATION_STACKS.get(playerId);
        if (stacks == null) {
            return 0;
        }
        synchronized (stacks) {
            stacks.removeIf(expiry -> currentTick >= expiry);
            return stacks.size();
        }
    }

    public static void clearRadiation(UUID playerId) {
        if (playerId != null) {
            RADIATION_STACKS.remove(playerId);
        }
    }

    // -------------------------------------------------------------------------
    // Server Tick, Death, Island Change, Disconnect, Shutdown
    // -------------------------------------------------------------------------

    public static void tick(MinecraftServer server) {
        long now = server.getTickCount();
        Iterator<Map.Entry<UUID, SlayerBossController>> it = ACTIVE_BOSSES_BY_ENTITY.entrySet().iterator();
        while (it.hasNext()) {
            SlayerBossController boss = it.next().getValue();
            if (boss.isTimedOut(now)) {
                it.remove();
                ACTIVE_BOSSES_BY_OWNER.remove(boss.getOwnerId(), boss);
                boss.despawn(server);
                ServerPlayer owner = server.getPlayerList().getPlayer(boss.getOwnerId());
                if (owner != null) {
                    markQuestFailed(owner, "Time ran out!");
                }
                continue;
            }
            boss.tick(server, now);
        }

        // Sync Broken Heart Radiation healing multipliers onto PlayerVitals
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            int stacks = getHealingReductionStacks(player.getUUID(), now);
            double mult = VoidgloomSeraphBoss.BossState.computeHealingMultiplier(stacks);
            StatBlock stats = StatPipeline.getStats(player);
            PlayerVitals.State vitals = PlayerVitals.getOrCreate(player, stats);
            if (Math.abs(vitals.getHealMultiplier() - mult) > 1e-6) {
                vitals.setHealMultiplier(mult);
            }
        }
    }

    public static void onPlayerDeath(ServerPlayer player) {
        if (player == null) {
            return;
        }
        clearRadiation(player.getUUID());
        SlayerBossController boss = ACTIVE_BOSSES_BY_OWNER.remove(player.getUUID());
        if (boss != null) {
            ACTIVE_BOSSES_BY_ENTITY.remove(boss.getEntityId());
            boss.despawn(player.level().getServer());
            markQuestFailed(player, "You died!");
        }
    }

    public static void onIslandChanged(ServerPlayer player, IslandId newIsland) {
        if (player == null) {
            return;
        }
        SlayerBossController boss = ACTIVE_BOSSES_BY_OWNER.remove(player.getUUID());
        if (boss != null) {
            ACTIVE_BOSSES_BY_ENTITY.remove(boss.getEntityId());
            boss.despawn(player.level().getServer());
            clearRadiation(player.getUUID());
            markQuestFailed(player, "You left the island!");
        }
    }

    /**
     * Fails any active boss on the outgoing profile before {@code activeSlot} changes.
     */
    public static void onProfileSwitch(ServerPlayer player) {
        if (player == null) {
            return;
        }
        clearRadiation(player.getUUID());
        SlayerBossController boss = ACTIVE_BOSSES_BY_OWNER.remove(player.getUUID());
        if (boss != null) {
            ACTIVE_BOSSES_BY_ENTITY.remove(boss.getEntityId());
            boss.despawn(player.level().getServer());
            markQuestFailed(player, "You switched profiles!");
        }
    }

    public static void onPlayerDisconnect(ServerPlayer player) {
        if (player == null) {
            return;
        }
        clearRadiation(player.getUUID());
        despawnOwnerBoss(player.getUUID(), player.level().getServer());
    }

    public static void clearAll(MinecraftServer server) {
        for (SlayerBossController boss : ACTIVE_BOSSES_BY_ENTITY.values()) {
            if (server != null) {
                boss.despawn(server);
            }
        }
        ACTIVE_BOSSES_BY_ENTITY.clear();
        ACTIVE_BOSSES_BY_OWNER.clear();
        MINIBOSS_ENTITIES.clear();
        RADIATION_STACKS.clear();
    }

    private static void despawnOwnerBoss(UUID ownerId, MinecraftServer server) {
        SlayerBossController boss = ACTIVE_BOSSES_BY_OWNER.remove(ownerId);
        if (boss != null) {
            ACTIVE_BOSSES_BY_ENTITY.remove(boss.getEntityId());
            if (server != null) {
                boss.despawn(server);
            }
        }
    }

    private static void markQuestFailed(ServerPlayer player, String reason) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        SlayerStorage storage = profile.getSlayerStorage();
        ActiveQuest quest = storage.getActiveQuest();
        if (quest != null && quest.phase() != SlayerQuestPhase.BOSS_SLAIN) {
            storage.setActiveQuest(quest.withPhase(SlayerQuestPhase.FAILED));
            profile.markDirty();
            ScoreboardManager.updatePlayer(player);
        }
        player.sendSystemMessage(MenuIcons.line(
                MenuIcons.bold("  SLAYER QUEST FAILED! ", ChatFormatting.RED),
                MenuIcons.text(reason, ChatFormatting.GRAY)
        ));
    }

    /**
     * Lightweight fallback controller for Blaze Slayer tiers until the full Inferno Demonlord
     * phase controller is implemented.
     */
    private static final class SimpleBlazeBoss implements SlayerBossController {
        private final UUID entityId;
        private final UUID ownerId;
        private final ServerLevel level;
        private final SlayerTierDef tierDef;
        private final long expiresAtTick;

        private SimpleBlazeBoss(UUID entityId, UUID ownerId, ServerLevel level, SlayerTierDef tierDef, long spawnTick) {
            this.entityId = entityId;
            this.ownerId = ownerId;
            this.level = level;
            this.tierDef = tierDef;
            this.expiresAtTick = spawnTick + (long) tierDef.timeLimitSeconds() * 20L;
        }

        static SimpleBlazeBoss spawn(
                ServerLevel level,
                ServerPlayer owner,
                SlayerTierDef tierDef,
                double x,
                double y,
                double z,
                long currentTick
        ) {
            Blaze entity = EntityTypes.BLAZE.create(level, EntitySpawnReason.SPAWNER);
            if (entity == null) {
                return null;
            }
            entity.setPos(x, y, z);
            entity.setPersistenceRequired();
            entity.setTarget(owner);
            MobHealthManager.SkyblockMobState bossState = new MobHealthManager.SkyblockMobState(
                    tierDef.bossTitle(),
                    tierDef.tier() * 100,
                    tierDef.maxHealth(),
                    0.0,
                    0.0,
                    0.0,
                    tierDef.dps() * 0.5
            );
            bossState.setSuppressVanillaDrops(true);
            MobHealthManager.registerMob(entity, bossState);
            if (!level.addFreshEntity(entity)) {
                MobHealthManager.remove(entity.getUUID());
                return null;
            }
            return new SimpleBlazeBoss(entity.getUUID(), owner.getUUID(), level, tierDef, currentTick);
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
            return tierDef.type();
        }

        @Override
        public int getTier() {
            return tierDef.tier();
        }

        @Override
        public void tick(MinecraftServer server, long currentTick) {
            Entity e = level.getEntity(entityId);
            if (e instanceof Blaze blaze && blaze.isAlive() && currentTick % 20L == 0L) {
                ServerPlayer owner = server.getPlayerList().getPlayer(ownerId);
                if (owner != null && owner.level() == level && !owner.isDeadOrDying()
                        && blaze.distanceToSqr(owner) <= 144.0) {
                    DamageEngine.handleMobAttackPlayer(blaze, owner, level, tierDef.dps() * 0.5, false);
                }
            }
        }

        @Override
        public HitInterceptResult interceptPlayerHit(
                ServerPlayer attacker, DamageContext ctx, StatBlock stats, SkyblockProfile profile, long currentTick) {
            return HitInterceptResult.allow(stats, ctx);
        }

        @Override
        public void onDamageApplied(
                ServerPlayer attacker, double finalDamage, double currentHealth, double maxHealth, long currentTick) {
        }

        @Override
        public void onKilled(ServerPlayer killer) {
        }

        @Override
        public void despawn(MinecraftServer server) {
            Entity e = level.getEntity(entityId);
            if (e != null && !e.isRemoved()) {
                MobHealthManager.remove(entityId);
                e.discard();
            }
        }

        @Override
        public int getRemainingSeconds(long currentTick) {
            return (int) ((Math.max(0L, expiresAtTick - currentTick) + 19L) / 20L);
        }

        @Override
        public boolean isTimedOut(long currentTick) {
            return currentTick >= expiresAtTick;
        }
    }
}
