package catgirlclaude.slayersim.world;

import catgirlclaude.slayersim.combat.CombatXpManager;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.pets.PetXpManager;
import catgirlclaude.slayersim.stats.SkillLevelUpNotifier;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ActionBarManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockDestructionPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BiPredicate;

/**
 * Manages selectively breakable blocks (instant-break harvestables and server-driven timed
 * mineables), multi-stage block depletion/replenishing metadata, direct SkyBlock drops,
 * skill XP awards, and automatic block regeneration on protected islands.
 */
public final class BreakableBlockManager {

    public static final int COAL_MINE_REPLENISH_TICKS = 200; // 10 seconds
    public static final int HUB_CROP_REPLENISH_TICKS = 1200; // 1 minute

    @FunctionalInterface
    public interface BlockStateReader {
        BlockState get(IslandId island, BlockPos pos);
    }

    @FunctionalInterface
    public interface BlockStateWriter {
        void set(IslandId island, BlockPos pos, BlockState state);
    }

    public record IslandBlockKey(IslandId island, BlockPos pos) {
        public IslandBlockKey {
            Objects.requireNonNull(island, "island");
            pos = Objects.requireNonNull(pos, "pos").immutable();
        }
    }

    public record ActiveReplenishState(
            BlockState originalState,
            List<BlockState> stageStates,
            BlockReplenishMetadata metadata,
            int currentStage,
            long replenishAtTick
    ) {
        public ActiveReplenishState {
            Objects.requireNonNull(originalState, "originalState");
            stageStates = List.copyOf(Objects.requireNonNull(stageStates, "stageStates"));
            Objects.requireNonNull(metadata, "metadata");
            if (currentStage < 1 || currentStage >= stageStates.size()) {
                throw new IllegalArgumentException("Invalid currentStage " + currentStage + " for " + stageStates.size() + " states");
            }
        }

        public BlockState expectedCurrentState() {
            return stageStates.get(currentStage);
        }

        public boolean isTerminal() {
            return !metadata.hasStage(currentStage);
        }
    }

    public record ResolvedBreakTarget(
            String sourceRuleId,
            BlockReplenishMetadata metadata,
            int stageIndex,
            BlockReplenishMetadata.Stage stage,
            boolean fromActiveState
    ) {
    }

    public record BreakTransitionResult(
            BlockState nextWorldState,
            ResolvedBreakTarget target,
            ActiveReplenishState activeState
    ) {
    }

    private record MiningSession(
            ResourceKey<Level> dimension,
            IslandId island,
            BlockPos pos,
            BlockState targetState,
            ResolvedBreakTarget target,
            int selectedSlot,
            int requiredTicks,
            int elapsedTicks,
            int lastSentStage,
            int breakerEntityId
    ) {
        MiningSession withProgress(int nextElapsedTicks, int nextStage) {
            return new MiningSession(
                    dimension, island, pos, targetState, target, selectedSlot,
                    requiredTicks, nextElapsedTicks, nextStage, breakerEntityId
            );
        }
    }

    private record OptimisticMiningStart(
            ResourceKey<Level> dimension,
            BlockPos pos,
            BlockState targetState,
            ResolvedBreakTarget target,
            int selectedSlot,
            long startTick
    ) {
        boolean matches(ResourceKey<Level> dimension, BlockPos pos, int selectedSlot, int stageIndex) {
            return this.dimension.equals(dimension)
                    && this.pos.equals(pos)
                    && this.selectedSlot == selectedSlot
                    && this.target.stageIndex() == stageIndex;
        }
    }

    private static final List<BreakableBlockRule> RULES = new CopyOnWriteArrayList<>();
    private static final Map<IslandBlockKey, BlockReplenishMetadata> BLOCK_METADATA_OVERRIDES = new ConcurrentHashMap<>();
    private static final Map<IslandBlockKey, ActiveReplenishState> ACTIVE_REPLENISH_STATES = new ConcurrentHashMap<>();
    private static final Map<UUID, MiningSession> ACTIVE_MINING = new ConcurrentHashMap<>();
    private static final Map<UUID, OptimisticMiningStart> OPTIMISTIC_MINING = new ConcurrentHashMap<>();

    static {
        registerDefaults();
    }

    private BreakableBlockManager() {
    }

    public static void registerDefaults() {
        RULES.clear();

        // Coal Mine stone: Stone -> Cobblestone -> Bedrock, replenishing back to Stone after 10s
        register(new BreakableBlockRule(
                "hub_coal_mine_stone",
                IslandId.HUB,
                "coal_mine",
                state -> state.is(Blocks.STONE),
                BlockReplenishMetadata.builder()
                        .addStage(
                                30,
                                Blocks.COBBLESTONE::defaultBlockState,
                                COAL_MINE_REPLENISH_TICKS,
                                BlockReplenishMetadata.ReplenishTarget.ORIGINAL,
                                List.of(new BreakableBlockRule.BlockDrop("COBBLESTONE", 1, 1, 1.0)),
                                SkillType.MINING,
                                1.0
                        )
                        .addStage(
                                40,
                                Blocks.BEDROCK::defaultBlockState,
                                COAL_MINE_REPLENISH_TICKS,
                                BlockReplenishMetadata.ReplenishTarget.ORIGINAL,
                                List.of(new BreakableBlockRule.BlockDrop("COBBLESTONE", 1, 1, 1.0)),
                                SkillType.MINING,
                                1.0
                        )
                        .build()
        ));

        // Coal Mine coal ore: skips Cobblestone -> Bedrock, replenishing back to Coal Ore after 10s
        register(new BreakableBlockRule(
                "hub_coal_mine_coal_ore",
                IslandId.HUB,
                "coal_mine",
                state -> state.is(Blocks.COAL_ORE),
                BlockReplenishMetadata.builder()
                        .addStage(
                                60,
                                Blocks.BEDROCK::defaultBlockState,
                                COAL_MINE_REPLENISH_TICKS,
                                BlockReplenishMetadata.ReplenishTarget.ORIGINAL,
                                List.of(new BreakableBlockRule.BlockDrop("COAL", 1, 1, 1.0)),
                                SkillType.MINING,
                                5.0
                        )
                        .build()
        ));

        // Hub crops: instant-break -> Air, replenishing back to exact original crop state after 1 minute
        register(new BreakableBlockRule(
                "hub_wheat",
                IslandId.HUB,
                null,
                state -> state.is(Blocks.WHEAT),
                0,
                Blocks.AIR::defaultBlockState,
                HUB_CROP_REPLENISH_TICKS,
                List.of(
                        new BreakableBlockRule.BlockDrop("WHEAT", 1, 1, 1.0),
                        new BreakableBlockRule.BlockDrop("SEEDS", 1, 2, 1.0)
                ),
                SkillType.FARMING,
                4.0
        ));

        register(new BreakableBlockRule(
                "hub_carrots",
                IslandId.HUB,
                null,
                state -> state.is(Blocks.CARROTS),
                0,
                Blocks.AIR::defaultBlockState,
                HUB_CROP_REPLENISH_TICKS,
                List.of(new BreakableBlockRule.BlockDrop("CARROT_ITEM", 3, 3, 1.0)),
                SkillType.FARMING,
                4.0
        ));

        register(new BreakableBlockRule(
                "hub_nether_wart",
                IslandId.HUB,
                null,
                state -> state.is(Blocks.NETHER_WART),
                0,
                Blocks.AIR::defaultBlockState,
                HUB_CROP_REPLENISH_TICKS,
                List.of(new BreakableBlockRule.BlockDrop("NETHER_STALK", 2, 4, 1.0)),
                SkillType.FARMING,
                4.0
        ));
    }

    public static void resetDefaults() {
        clearRuntimeState();
        clearBlockMetadataOverrides();
        registerDefaults();
    }

    public static void clearRuntimeState() {
        ACTIVE_MINING.clear();
        OPTIMISTIC_MINING.clear();
        ACTIVE_REPLENISH_STATES.clear();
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

    public static BreakableBlockRule getRule(String id) {
        if (id == null) {
            return null;
        }
        for (BreakableBlockRule rule : RULES) {
            if (rule.id().equalsIgnoreCase(id)) {
                return rule;
            }
        }
        return null;
    }

    public static boolean updateRuleMetadata(String id, BlockReplenishMetadata updatedMetadata) {
        if (id == null || updatedMetadata == null) {
            return false;
        }
        for (int i = 0; i < RULES.size(); i++) {
            BreakableBlockRule existing = RULES.get(i);
            if (existing.id().equalsIgnoreCase(id)) {
                RULES.set(i, existing.withMetadata(updatedMetadata));
                return true;
            }
        }
        return false;
    }

    public static void setBlockMetadata(IslandId island, BlockPos pos, BlockReplenishMetadata metadata) {
        if (island == null || pos == null) {
            return;
        }
        IslandBlockKey key = new IslandBlockKey(island, pos);
        if (metadata == null) {
            BLOCK_METADATA_OVERRIDES.remove(key);
        } else {
            BLOCK_METADATA_OVERRIDES.put(key, metadata);
        }
    }

    public static boolean removeBlockMetadata(IslandId island, BlockPos pos) {
        if (island == null || pos == null) {
            return false;
        }
        return BLOCK_METADATA_OVERRIDES.remove(new IslandBlockKey(island, pos)) != null;
    }

    public static BlockReplenishMetadata getBlockMetadata(IslandId island, BlockPos pos) {
        if (island == null || pos == null) {
            return null;
        }
        return BLOCK_METADATA_OVERRIDES.get(new IslandBlockKey(island, pos));
    }

    public static void clearBlockMetadataOverrides() {
        BLOCK_METADATA_OVERRIDES.clear();
    }

    public static ActiveReplenishState getActiveReplenishState(IslandId island, BlockPos pos) {
        if (island == null || pos == null) {
            return null;
        }
        return ACTIVE_REPLENISH_STATES.get(new IslandBlockKey(island, pos));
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
     * Resolves the active break target at {@code (island, pos)} using:
     * <ol>
     *     <li>Active multi-stage replenish state (locks terminal interim states)</li>
     *     <li>Per-block {@link BlockReplenishMetadata} position override</li>
     *     <li>Matching island/sub-area {@link BreakableBlockRule}</li>
     * </ol>
     */
    public static ResolvedBreakTarget resolveBreakTarget(IslandId island, BlockPos pos, BlockState currentState) {
        if (island == null || pos == null || currentState == null) {
            return null;
        }
        IslandBlockKey key = new IslandBlockKey(island, pos);

        ActiveReplenishState active = ACTIVE_REPLENISH_STATES.get(key);
        if (active != null) {
            if (!active.expectedCurrentState().equals(currentState)) {
                // World state changed externally (e.g. Creative edit): drop stale active metadata
                ACTIVE_REPLENISH_STATES.remove(key, active);
            } else if (active.isTerminal()) {
                return null;
            } else {
                BlockReplenishMetadata.Stage nextStage = active.metadata().stage(active.currentStage());
                return new ResolvedBreakTarget(null, active.metadata(), active.currentStage(), nextStage, true);
            }
        }

        BlockReplenishMetadata override = BLOCK_METADATA_OVERRIDES.get(key);
        if (override != null && !currentState.isAir()) {
            return new ResolvedBreakTarget("block_override", override, 0, override.firstStage(), false);
        }

        BreakableBlockRule rule = findRule(island, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, currentState);
        if (rule != null) {
            return new ResolvedBreakTarget(rule.id(), rule.metadata(), 0, rule.metadata().firstStage(), false);
        }

        return null;
    }

    /**
     * Applies a break transition in {@link #ACTIVE_REPLENISH_STATES} and returns the next world state.
     */
    public static BreakTransitionResult applyBreakTransition(
            IslandId island,
            BlockPos pos,
            BlockState brokenState,
            ResolvedBreakTarget target,
            long currentTick
    ) {
        Objects.requireNonNull(island, "island");
        Objects.requireNonNull(pos, "pos");
        Objects.requireNonNull(brokenState, "brokenState");
        Objects.requireNonNull(target, "target");

        IslandBlockKey key = new IslandBlockKey(island, pos);
        BlockState nextState = target.stage().interimState().get();
        ActiveReplenishState nextActive = null;

        if (target.stage().replenishTicks() > 0) {
            ActiveReplenishState existing = target.fromActiveState() ? ACTIVE_REPLENISH_STATES.get(key) : null;
            BlockState originalState = existing != null ? existing.originalState() : brokenState;
            List<BlockState> nextStageStates = new ArrayList<>();
            if (existing != null) {
                nextStageStates.addAll(existing.stageStates());
            } else {
                nextStageStates.add(brokenState);
            }
            nextStageStates.add(nextState);

            int nextStageIndex = target.stageIndex() + 1;
            long replenishAtTick = currentTick + target.stage().replenishTicks();
            nextActive = new ActiveReplenishState(
                    originalState,
                    nextStageStates,
                    target.metadata(),
                    nextStageIndex,
                    replenishAtTick
            );
            ACTIVE_REPLENISH_STATES.put(key, nextActive);
        } else {
            ACTIVE_REPLENISH_STATES.remove(key);
        }

        return new BreakTransitionResult(nextState, target, nextActive);
    }

    /**
     * Advances due replenishments against an abstract world state reader/writer (enables
     * deterministic server-free unit tests as well as live {@link MinecraftServer} ticking).
     */
    public static void processReplenishments(
            long currentTick,
            BlockStateReader worldReader,
            BlockStateWriter worldWriter,
            BiPredicate<IslandId, BlockPos> isLoadedCheck
    ) {
        Iterator<Map.Entry<IslandBlockKey, ActiveReplenishState>> it = ACTIVE_REPLENISH_STATES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<IslandBlockKey, ActiveReplenishState> entry = it.next();
            IslandBlockKey key = entry.getKey();
            ActiveReplenishState active = entry.getValue();
            if (currentTick < active.replenishAtTick()) {
                continue;
            }
            if (isLoadedCheck != null && !isLoadedCheck.test(key.island(), key.pos())) {
                // Keep queued until the chunk is loaded again rather than silently losing the restoration.
                continue;
            }
            if (worldReader != null) {
                BlockState liveState = worldReader.get(key.island(), key.pos());
                if (liveState != null && !liveState.equals(active.expectedCurrentState())) {
                    ACTIVE_REPLENISH_STATES.remove(key, active);
                    continue;
                }
            }

            BlockReplenishMetadata.Stage enteredVia = active.metadata().stage(active.currentStage() - 1);
            BlockReplenishMetadata.ReplenishTarget replenishTarget = enteredVia != null
                    ? enteredVia.replenishTarget()
                    : BlockReplenishMetadata.ReplenishTarget.ORIGINAL;

            if (replenishTarget == BlockReplenishMetadata.ReplenishTarget.PREVIOUS_STAGE && active.currentStage() > 1) {
                int prevStage = active.currentStage() - 1;
                BlockState prevState = active.stageStates().get(prevStage);
                if (worldWriter != null) {
                    worldWriter.set(key.island(), key.pos(), prevState);
                }
                BlockReplenishMetadata.Stage prevEnteredVia = active.metadata().stage(prevStage - 1);
                int prevReplenishTicks = prevEnteredVia != null ? Math.max(1, prevEnteredVia.replenishTicks()) : 1;
                ActiveReplenishState steppedBack = new ActiveReplenishState(
                        active.originalState(),
                        active.stageStates().subList(0, prevStage + 1),
                        active.metadata(),
                        prevStage,
                        currentTick + prevReplenishTicks
                );
                ACTIVE_REPLENISH_STATES.replace(key, active, steppedBack);
            } else {
                if (worldWriter != null) {
                    worldWriter.set(key.island(), key.pos(), active.originalState());
                }
                ACTIVE_REPLENISH_STATES.remove(key, active);
            }
        }
    }

    /**
     * Handles {@code START_DESTROY_BLOCK} on a protected island. Returns {@code true} if the
     * target block matches a breakable stage/rule and was handled (either broken immediately
     * or started a server-side timed mining session).
     */
    public static boolean onStartDestroyBlock(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (player == null || level == null || pos == null) {
            return false;
        }
        IslandId island = IslandId.fromDimension(level.dimension());
        BlockState state = level.getBlockState(pos);
        ResolvedBreakTarget target = resolveBreakTarget(island, pos, state);
        if (target == null) {
            onAbortDestroyBlock(player);
            return false;
        }

        if (target.stage().isInstantBreak()) {
            onAbortDestroyBlock(player);
            completeBreak(player, level, island, pos, state, target, false);
            return true;
        }

        float toolSpeed = player.getMainHandItem().getDestroySpeed(state);
        int requiredTicks = BreakableBlockRule.computeEffectiveBreakTicks(target.stage().breakTicks(), toolSpeed);
        if (requiredTicks <= 1) {
            onAbortDestroyBlock(player);
            completeBreak(player, level, island, pos, state, target, false);
            return true;
        }

        onAbortDestroyBlock(player);
        int breakerId = breakerIdFor(player);
        MiningSession session = new MiningSession(
                level.dimension(),
                island,
                pos.immutable(),
                state,
                target,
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

    /**
     * Handles {@code START_DESTROY_BLOCK} on an optimistic-breaking island.
     * Instant-break targets resolve immediately; timed targets track start tick for
     * verification on {@code STOP_DESTROY_BLOCK}; protected 0-hardness instamine blocks
     * resync immediately so temporary ghost blocks snap back cleanly.
     */
    public static void onOptimisticStartDestroyBlock(
            ServerPlayer player,
            ServerLevel level,
            BlockPos pos,
            Direction direction
    ) {
        if (player == null || level == null || pos == null) {
            return;
        }
        onAbortDestroyBlock(player);
        IslandId island = IslandId.fromDimension(level.dimension());
        BlockState state = level.getBlockState(pos);
        ResolvedBreakTarget target = resolveBreakTarget(island, pos, state);
        boolean clientInstaBroke = !state.isAir() && state.getDestroyProgress(player, level, pos) >= 1.0f;

        if (target != null && (target.stage().isInstantBreak() || clientInstaBroke)) {
            completeBreak(player, level, island, pos, state, target, clientInstaBroke);
            return;
        }

        if (target != null) {
            if (state.getDestroySpeed(level, pos) < 0.0f) {
                onStartDestroyBlock(player, level, pos);
                return;
            }
            long startTick = level.getServer() != null ? level.getServer().getTickCount() : 0L;
            OPTIMISTIC_MINING.put(player.getUUID(), new OptimisticMiningStart(
                    level.dimension(),
                    pos.immutable(),
                    state,
                    target,
                    player.getInventory().getSelectedSlot(),
                    startTick
            ));
            return;
        }

        if (clientInstaBroke) {
            IslandProtectionManager.resyncProtectedBreak(player, level, pos, direction);
        }
    }

    /**
     * Handles {@code STOP_DESTROY_BLOCK} on an optimistic-breaking island, validating completed
     * breakable targets or resyncing client-created ghost blocks back to server state.
     */
    public static void onOptimisticStopDestroyBlock(
            ServerPlayer player,
            ServerLevel level,
            BlockPos pos,
            Direction direction
    ) {
        if (player == null || level == null || pos == null) {
            return;
        }
        OptimisticMiningStart start = OPTIMISTIC_MINING.remove(player.getUUID());
        onAbortDestroyBlock(player);

        IslandId island = IslandId.fromDimension(level.dimension());
        BlockState state = level.getBlockState(pos);
        ResolvedBreakTarget target = resolveBreakTarget(island, pos, state);

        if (target != null && !state.isAir()) {
            boolean valid = target.stage().isInstantBreak();
            if (!valid && start != null && start.matches(
                    level.dimension(),
                    pos,
                    player.getInventory().getSelectedSlot(),
                    target.stageIndex()
            )) {
                long now = level.getServer() != null ? level.getServer().getTickCount() : start.startTick();
                int elapsed = (int) Math.max(0L, now - start.startTick());
                float progressPerTick = state.getDestroyProgress(player, level, pos);
                int requiredTicks = BreakableBlockRule.computeEffectiveBreakTicks(
                        target.stage().breakTicks(),
                        player.getMainHandItem().getDestroySpeed(state)
                );
                valid = isOptimisticTimedBreakValid(elapsed, progressPerTick, requiredTicks);
            }
            if (valid) {
                completeBreak(player, level, island, pos, state, target, true);
                return;
            }
        }

        IslandProtectionManager.resyncProtectedBreak(player, level, pos, direction);
    }

    public static boolean isOptimisticTimedBreakValid(
            int elapsedTicks,
            float destroyProgressPerTick,
            int requiredBreakTicks
    ) {
        if (elapsedTicks < 0) {
            return false;
        }
        float vanillaProgress = Math.max(0.0f, destroyProgressPerTick) * (elapsedTicks + 1);
        if (vanillaProgress >= 0.7f) {
            return true;
        }
        return requiredBreakTicks > 0 && (elapsedTicks + 1) >= requiredBreakTicks;
    }

    public static void onAbortDestroyBlock(ServerPlayer player) {
        if (player == null) {
            return;
        }
        OPTIMISTIC_MINING.remove(player.getUUID());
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
                completeBreak(player, level, session.island(), session.pos(), session.targetState(), session.target(), false);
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
        processReplenishments(
                server.getTickCount(),
                (island, pos) -> {
                    ServerLevel level = server.getLevel(island.getDimensionKey());
                    return level != null ? level.getBlockState(pos) : null;
                },
                (island, pos, state) -> {
                    ServerLevel level = server.getLevel(island.getDimensionKey());
                    if (level != null) {
                        level.setBlock(pos, state, 3);
                    }
                },
                (island, pos) -> {
                    ServerLevel level = server.getLevel(island.getDimensionKey());
                    return level != null && level.isLoaded(pos);
                }
        );
    }

    public static boolean seedOptimisticContinuation(
            UUID playerId,
            ResourceKey<Level> dimension,
            IslandId island,
            BlockPos pos,
            BlockState nextWorldState,
            int selectedSlot,
            long currentTick,
            boolean unbreakableNextState
    ) {
        if (playerId == null || dimension == null || island == null || pos == null || nextWorldState == null || unbreakableNextState) {
            return false;
        }
        ResolvedBreakTarget nextTarget = resolveBreakTarget(island, pos, nextWorldState);
        if (nextTarget == null || nextTarget.stage().isInstantBreak()) {
            return false;
        }
        // MultiPlayerGameMode.continueDestroyBlock sets destroyDelay = 5 and re-uses sameDestroyTarget(pos)
        // without sending START_DESTROY_BLOCK when the player keeps holding DESTROY across a stage transition.
        OPTIMISTIC_MINING.put(playerId, new OptimisticMiningStart(
                dimension,
                pos.immutable(),
                nextWorldState,
                nextTarget,
                selectedSlot,
                currentTick + 5L
        ));
        return true;
    }

    public static boolean validateOptimisticContinuation(
            UUID playerId,
            ResourceKey<Level> dimension,
            BlockPos pos,
            int selectedSlot,
            int stageIndex,
            long nowTick,
            float destroyProgressPerTick,
            int requiredBreakTicks
    ) {
        if (playerId == null || dimension == null || pos == null) {
            return false;
        }
        OptimisticMiningStart start = OPTIMISTIC_MINING.remove(playerId);
        if (start == null || !start.matches(dimension, pos, selectedSlot, stageIndex)) {
            return false;
        }
        int elapsed = (int) Math.max(0L, nowTick - start.startTick());
        return isOptimisticTimedBreakValid(elapsed, destroyProgressPerTick, requiredBreakTicks);
    }

    private static void completeBreak(
            ServerPlayer player,
            ServerLevel level,
            IslandId island,
            BlockPos pos,
            BlockState brokenState,
            ResolvedBreakTarget target,
            boolean clientPredictedBreak
    ) {
        long currentTick = level.getServer() != null ? level.getServer().getTickCount() : 0L;
        BreakTransitionResult transition = applyBreakTransition(island, pos, brokenState, target, currentTick);
        BlockState nextState = transition.nextWorldState();
        level.setBlock(pos, nextState, 3);
        if (clientPredictedBreak) {
            // Update client's BlockStatePredictionHandler before ClientboundBlockChangedAckPacket arrives.
            player.connection.send(new ClientboundBlockUpdatePacket(pos, level.getBlockState(pos)));
            if (transition.activeState() != null && !transition.activeState().isTerminal()) {
                boolean unbreakable = nextState.getDestroySpeed(level, pos) < 0.0f;
                seedOptimisticContinuation(
                        player.getUUID(),
                        level.dimension(),
                        island,
                        pos,
                        nextState,
                        player.getInventory().getSelectedSlot(),
                        currentTick,
                        unbreakable
                );
            }
        }
        level.levelEvent(
                clientPredictedBreak ? player : null,
                LevelEvent.PARTICLES_DESTROY_BLOCK,
                pos,
                Block.getId(brokenState)
        );

        grantDrops(player, level, pos, target.stage().drops(), target.stage().skillType());
        awardSkillXp(player, target.stage().skillType(), target.stage().skillXp());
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

    private static void grantDrops(
            ServerPlayer player,
            ServerLevel level,
            BlockPos pos,
            List<BreakableBlockRule.BlockDrop> drops,
            SkillType skillType
    ) {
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
            DropDelivery.deliverBlockDrop(level, pos, player, item, count, true);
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
        ActionBarManager.showSkillXpNotice(player, skill, xp, totalSkillXp);

        if (newLevel > oldLevel) {
            SkillLevelUpNotifier.onSkillLevelUp(player, profile, skill, oldLevel, newLevel);
        }
        PetXpManager.awardPetXp(player, skill, xp);
    }

    public static Component formatSkillXpNotice(SkillType skill, double gainedXp, double totalSkillXp) {
        return ActionBarManager.formatSkillXpNotice(skill, gainedXp, totalSkillXp);
    }

    public static void clearPlayer(ServerPlayer player) {
        onAbortDestroyBlock(player);
    }

    public static void restoreAllAndClear(MinecraftServer server) {
        ACTIVE_MINING.clear();
        OPTIMISTIC_MINING.clear();
        if (server != null) {
            for (Map.Entry<IslandBlockKey, ActiveReplenishState> entry : ACTIVE_REPLENISH_STATES.entrySet()) {
                IslandBlockKey key = entry.getKey();
                ServerLevel level = server.getLevel(key.island().getDimensionKey());
                if (level != null) {
                    level.setBlock(key.pos(), entry.getValue().originalState(), 2);
                }
            }
        }
        ACTIVE_REPLENISH_STATES.clear();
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
