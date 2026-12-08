package catgirlclaude.slayersim.world;

import catgirlclaude.slayersim.collection.CollectionManager;
import catgirlclaude.slayersim.combat.CombatXpManager;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.stats.SkillLevelUpNotifier;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ActionBarManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockDestructionPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Manages selectively breakable blocks (instant-break harvestables and server-driven timed
 * mineables), direct SkyBlock drops, skill XP awards, and automatic block regeneration on
 * protected islands.
 */
public final class BreakableBlockManager {

    private record MiningSession(
            ResourceKey<Level> dimension,
            BlockPos pos,
            BlockState targetState,
            BreakableBlockRule rule,
            int selectedSlot,
            int requiredTicks,
            int elapsedTicks,
            int lastSentStage,
            int breakerEntityId
    ) {
        MiningSession withProgress(int nextElapsedTicks, int nextStage) {
            return new MiningSession(
                    dimension, pos, targetState, rule, selectedSlot,
                    requiredTicks, nextElapsedTicks, nextStage, breakerEntityId
            );
        }
    }

    private record BlockKey(ResourceKey<Level> dimension, BlockPos pos) {
    }

    private record PendingRespawn(BlockState originalState, long respawnAtTick) {
    }

    private static final List<BreakableBlockRule> RULES = new CopyOnWriteArrayList<>();
    private static final Map<UUID, MiningSession> ACTIVE_MINING = new ConcurrentHashMap<>();
    private static final Map<BlockKey, PendingRespawn> PENDING_RESPAWNS = new ConcurrentHashMap<>();

    static {
        registerDefaults();
    }

    private BreakableBlockManager() {
    }

    public static void registerDefaults() {
        RULES.clear();
        register(new BreakableBlockRule(
                "hub_wheat",
                IslandId.HUB,
                null,
                state -> state.is(Blocks.WHEAT),
                0,
                Blocks.AIR::defaultBlockState,
                200,
                List.of(new BreakableBlockRule.BlockDrop("WHEAT", 1, 1, 1.0)),
                SkillType.FARMING,
                4.0
        ));
    }

    public static void resetDefaults() {
        registerDefaults();
    }

    public static void register(BreakableBlockRule rule) {
        if (rule == null) {
            return;
        }
        RULES.removeIf(existing -> existing.id().equalsIgnoreCase(rule.id()));
        RULES.add(rule);
    }

    public static List<BreakableBlockRule> getRules() {
        return Collections.unmodifiableList(RULES);
    }

    public static BreakableBlockRule findRule(IslandId island, double x, double y, double z, BlockState state) {
        if (island == null || state == null) {
            return null;
        }
        SubArea sub = IslandRegistry.findSubArea(island, x, y, z);
        String activeSubAreaId = sub != null ? sub.id() : null;
        for (BreakableBlockRule rule : RULES) {
            if (rule.matches(island, activeSubAreaId, state)) {
                return rule;
            }
        }
        return null;
    }

    /**
     * Handles {@code START_DESTROY_BLOCK} on a protected island. Returns {@code true} if the
     * target block matches a {@link BreakableBlockRule} and was handled (either broken
     * immediately or started a server-side timed mining session).
     */
    public static boolean onStartDestroyBlock(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (player == null || level == null || pos == null) {
            return false;
        }
        IslandId island = IslandId.fromDimension(level.dimension());
        BlockState state = level.getBlockState(pos);
        BreakableBlockRule rule = findRule(island, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, state);
        if (rule == null) {
            onAbortDestroyBlock(player);
            return false;
        }

        if (rule.isInstantBreak()) {
            onAbortDestroyBlock(player);
            completeBreak(player, level, pos, state, rule);
            return true;
        }

        float toolSpeed = player.getMainHandItem().getDestroySpeed(state);
        int requiredTicks = BreakableBlockRule.computeEffectiveBreakTicks(rule.breakTicks(), toolSpeed);
        if (requiredTicks <= 1) {
            onAbortDestroyBlock(player);
            completeBreak(player, level, pos, state, rule);
            return true;
        }

        onAbortDestroyBlock(player);
        int breakerId = breakerIdFor(player);
        MiningSession session = new MiningSession(
                level.dimension(),
                pos.immutable(),
                state,
                rule,
                player.getInventory().getSelectedSlot(),
                requiredTicks,
                0,
                0,
                breakerId
        );
        ACTIVE_MINING.put(player.getUUID(), session);
        sendBreakStage(player, breakerId, pos, 0);
        return true;
    }

    public static void onAbortDestroyBlock(ServerPlayer player) {
        if (player == null) {
            return;
        }
        MiningSession removed = ACTIVE_MINING.remove(player.getUUID());
        if (removed != null && !player.hasDisconnected()) {
            sendBreakStage(player, removed.breakerEntityId(), removed.pos(), -1);
        }
    }

    public static void tick(MinecraftServer server) {
        if (server == null) {
            return;
        }
        tickMiningSessions(server);
        tickPendingRespawns(server);
    }

    private static void tickMiningSessions(MinecraftServer server) {
        Iterator<Map.Entry<UUID, MiningSession>> it = ACTIVE_MINING.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, MiningSession> entry = it.next();
            UUID playerId = entry.getKey();
            MiningSession session = entry.getValue();

            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            if (player == null || player.hasDisconnected() || !player.isAlive()) {
                it.remove();
                continue;
            }
            ServerLevel level = player.level();
            if (!level.dimension().equals(session.dimension())
                    || player.getInventory().getSelectedSlot() != session.selectedSlot()
                    || !player.isWithinBlockInteractionRange(session.pos(), 1.0)
                    || !level.getBlockState(session.pos()).equals(session.targetState())) {
                it.remove();
                sendBreakStage(player, session.breakerEntityId(), session.pos(), -1);
                continue;
            }

            int nextElapsed = session.elapsedTicks() + 1;
            if (nextElapsed >= session.requiredTicks()) {
                it.remove();
                sendBreakStage(player, session.breakerEntityId(), session.pos(), -1);
                completeBreak(player, level, session.pos(), session.targetState(), session.rule());
                continue;
            }

            int stage = BreakableBlockRule.computeBreakStage(nextElapsed, session.requiredTicks());
            if (stage != session.lastSentStage()) {
                sendBreakStage(player, session.breakerEntityId(), session.pos(), stage);
            }
            entry.setValue(session.withProgress(nextElapsed, stage));
        }
    }

    private static void tickPendingRespawns(MinecraftServer server) {
        long now = server.getTickCount();
        Iterator<Map.Entry<BlockKey, PendingRespawn>> it = PENDING_RESPAWNS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockKey, PendingRespawn> entry = it.next();
            PendingRespawn respawn = entry.getValue();
            if (now < respawn.respawnAtTick()) {
                continue;
            }
            BlockKey key = entry.getKey();
            ServerLevel level = server.getLevel(key.dimension());
            if (level != null && level.isLoaded(key.pos())) {
                level.setBlock(key.pos(), respawn.originalState(), 3);
            }
            it.remove();
        }
    }

    private static void completeBreak(
            ServerPlayer player,
            ServerLevel level,
            BlockPos pos,
            BlockState brokenState,
            BreakableBlockRule rule
    ) {
        BlockState depleted = rule.depletedState().get();
        level.setBlock(pos, depleted, 3);
        level.levelEvent(null, LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(brokenState));

        if (rule.respawnTicks() > 0 && level.getServer() != null) {
            BlockKey key = new BlockKey(level.dimension(), pos.immutable());
            PENDING_RESPAWNS.putIfAbsent(
                    key,
                    new PendingRespawn(brokenState, level.getServer().getTickCount() + rule.respawnTicks())
            );
        }

        grantDrops(player, rule.drops(), rule.skillType());
        awardSkillXp(player, rule.skillType(), rule.skillXp());
    }

    /**
     * Computes the drop count multiplier from a gathering Fortune stat and a uniform random roll in {@code [0, 1)}.
     */
    public static int computeFortuneMultiplier(double fortune, double roll01) {
        double clamped = Math.max(0.0, fortune);
        int guaranteed = 1 + (int) Math.floor(clamped / 100.0);
        double extraChance = (clamped % 100.0) / 100.0;
        return guaranteed + (roll01 < extraChance ? 1 : 0);
    }

    private static double getFortuneForSkill(StatBlock stats, SkillType skillType) {
        if (stats == null || skillType == null) {
            return 0.0;
        }
        return switch (skillType) {
            case FARMING -> stats.get(Stat.FARMING_FORTUNE);
            case MINING -> stats.get(Stat.MINING_FORTUNE);
            case FORAGING -> stats.get(Stat.FORAGING_FORTUNE);
            default -> 0.0;
        };
    }

    private static void grantDrops(ServerPlayer player, List<BreakableBlockRule.BlockDrop> drops, SkillType skillType) {
        if (drops == null || drops.isEmpty()) {
            return;
        }
        StatBlock stats = StatPipeline.getStats(player);
        double fortune = getFortuneForSkill(stats, skillType);
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        for (BreakableBlockRule.BlockDrop drop : drops) {
            if (drop.chance() < 1.0 && rng.nextDouble() >= drop.chance()) {
                continue;
            }
            int baseCount = drop.minCount() == drop.maxCount()
                    ? drop.minCount()
                    : rng.nextInt(drop.minCount(), drop.maxCount() + 1);
            if (baseCount <= 0) {
                continue;
            }
            int count = baseCount * computeFortuneMultiplier(fortune, rng.nextDouble());
            SkyblockItem item = ItemRegistry.get(drop.skyblockItemId());
            if (item == null) {
                continue;
            }
            int remaining = count;
            while (remaining > 0) {
                ItemStack stack = item.createItemStack();
                int give = Math.min(remaining, stack.getMaxStackSize());
                stack.setCount(give);
                if (!player.getInventory().add(stack)) {
                    player.drop(stack, false);
                }
                remaining -= give;
            }
            CollectionManager.onItemCollected(player, drop.skyblockItemId(), count);
        }
    }

    private static void awardSkillXp(ServerPlayer player, SkillType skill, double xp) {
        if (skill == null || xp <= 0.0) {
            return;
        }
        if (skill == SkillType.COMBAT) {
            CombatXpManager.awardCombatXp(player, xp);
            return;
        }

        SkyblockProfile profile = ProfileManager.getProfile(player);
        int oldLevel = profile.getSkillLevel(skill);
        profile.addSkillXp(skill, xp);
        int newLevel = profile.getSkillLevel(skill);
        double totalSkillXp = profile.getSkillXp(skill);

        player.level().playSound(
                null,
                player.getX(), player.getY(), player.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP,
                SoundSource.PLAYERS,
                0.35f, 1.45f
        );
        ActionBarManager.showAbilityNotice(player, formatSkillXpNotice(skill, xp, totalSkillXp), 30);

        if (newLevel > oldLevel) {
            SkillLevelUpNotifier.onSkillLevelUp(player, profile, skill, oldLevel, newLevel);
        }
    }

    public static Component formatSkillXpNotice(SkillType skill, double gainedXp, double totalSkillXp) {
        int level = skill.getLevelForXp(totalSkillXp);
        if (level >= skill.getMaxLevel()) {
            return Component.literal(String.format(
                    Locale.ROOT,
                    "+%.1f %s (MAX)",
                    gainedXp,
                    skill.getDisplayName()
            )).withStyle(ChatFormatting.DARK_AQUA);
        }
        double currentLevelStart = skill.getXpForLevel(level);
        double nextLevelStart = skill.getXpForLevel(level + 1);
        double progress = Math.max(0.0, totalSkillXp - currentLevelStart);
        double required = Math.max(1.0, nextLevelStart - currentLevelStart);
        return Component.literal(String.format(
                Locale.ROOT,
                "+%.1f %s (%,.0f/%,.0f)",
                gainedXp,
                skill.getDisplayName(),
                progress,
                required
        )).withStyle(ChatFormatting.DARK_AQUA);
    }

    public static void clearPlayer(ServerPlayer player) {
        onAbortDestroyBlock(player);
    }

    public static void restoreAllAndClear(MinecraftServer server) {
        ACTIVE_MINING.clear();
        if (server != null) {
            for (Map.Entry<BlockKey, PendingRespawn> entry : PENDING_RESPAWNS.entrySet()) {
                BlockKey key = entry.getKey();
                ServerLevel level = server.getLevel(key.dimension());
                if (level != null) {
                    level.setBlock(key.pos(), entry.getValue().originalState(), 2);
                }
            }
        }
        PENDING_RESPAWNS.clear();
    }

    /**
     * Negative breaker ID distinct from {@code player.getId()} so client-side
     * {@code MultiPlayerGameMode} does not overwrite our server-driven crack progress with -1.
     */
    private static int breakerIdFor(ServerPlayer player) {
        return -(player.getId() + 1000);
    }

    private static void sendBreakStage(ServerPlayer player, int breakerId, BlockPos pos, int stage) {
        player.connection.send(new ClientboundBlockDestructionPacket(breakerId, pos, stage));
    }
}
