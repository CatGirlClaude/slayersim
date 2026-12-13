package catgirlclaude.slayersim.world;

import catgirlclaude.slayersim.npc.NpcManager;
import catgirlclaude.slayersim.pets.PetEntityManager;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractChestBlock;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BrewingStandBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.block.DecoratedPotBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.DropperBlock;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WorldGuard-like region protection manager enforcing per-island and per-region {@link RegionFlag}s
 * for block breaking/placing, container/block/entity interactions, and PvP while preserving
 * {@link BreakableBlockManager} regeneration zones and {@link NpcManager} / item-ability workflows.
 */
public final class WorldGuardManager {

    private static final Map<String, ProtectionRegion> REGIONS = new ConcurrentHashMap<>();
    private static boolean eventsRegistered;

    static {
        resetDefaults();
    }

    private WorldGuardManager() {
    }

    public static synchronized void resetDefaults() {
        REGIONS.clear();
        registerDefaultPublicIsland("hub_global", IslandId.HUB);
        registerDefaultPublicIsland("the_end_global", IslandId.THE_END);
        registerDefaultPublicIsland("crimson_isle_global", IslandId.CRIMSON_ISLE);

        EnumMap<RegionFlag, RegionFlag.FlagState> privateFlags = new EnumMap<>(RegionFlag.class);
        privateFlags.put(RegionFlag.BLOCK_BREAK, RegionFlag.FlagState.ALLOW);
        privateFlags.put(RegionFlag.BLOCK_PLACE, RegionFlag.FlagState.ALLOW);
        privateFlags.put(RegionFlag.CONTAINER_ACCESS, RegionFlag.FlagState.ALLOW);
        privateFlags.put(RegionFlag.INTERACT_BLOCK, RegionFlag.FlagState.ALLOW);
        privateFlags.put(RegionFlag.INTERACT_ENTITY, RegionFlag.FlagState.ALLOW);
        privateFlags.put(RegionFlag.ITEM_FRAME_INTERACT, RegionFlag.FlagState.ALLOW);
        privateFlags.put(RegionFlag.ARMOR_STAND_INTERACT, RegionFlag.FlagState.ALLOW);
        privateFlags.put(RegionFlag.MOB_GRIEFING, RegionFlag.FlagState.ALLOW);
        privateFlags.put(RegionFlag.PVP, RegionFlag.FlagState.DENY);
        registerRegion(ProtectionRegion.globalRegion("private_island_global", IslandId.PRIVATE_ISLAND, 0, privateFlags));
    }

    private static void registerDefaultPublicIsland(String id, IslandId island) {
        EnumMap<RegionFlag, RegionFlag.FlagState> flags = new EnumMap<>(RegionFlag.class);
        for (RegionFlag flag : RegionFlag.values()) {
            flags.put(flag, RegionFlag.FlagState.DENY);
        }
        registerRegion(ProtectionRegion.globalRegion(id, island, 0, flags));
    }

    public static void registerRegion(ProtectionRegion region) {
        if (region != null) {
            REGIONS.put(region.getId(), region);
        }
    }

    public static ProtectionRegion unregisterRegion(String id) {
        return id == null ? null : REGIONS.remove(id);
    }

    public static List<ProtectionRegion> getRegionsAt(IslandId island, BlockPos pos) {
        if (island == null) {
            return List.of();
        }
        List<ProtectionRegion> matching = new ArrayList<>();
        for (ProtectionRegion region : REGIONS.values()) {
            if (region.contains(island, pos)) {
                matching.add(region);
            }
        }
        matching.sort(Comparator.comparingInt(ProtectionRegion::getPriority).reversed()
                .thenComparing(ProtectionRegion::getId));
        return List.copyOf(matching);
    }

    public static RegionFlag.FlagState evaluateFlag(IslandId island, BlockPos pos, RegionFlag flag) {
        if (island == null || flag == null) {
            return RegionFlag.FlagState.ALLOW;
        }
        for (ProtectionRegion region : getRegionsAt(island, pos)) {
            RegionFlag.FlagState state = region.getFlag(flag);
            if (state != null) {
                return state;
            }
        }
        return RegionFlag.FlagState.ALLOW;
    }

    public static boolean isBypassing(ServerPlayer player) {
        return !SkyblockWorldScope.isActive()
                || player == null
                || player.isCreative()
                || player.isSpectator();
    }

    public static boolean isAllowed(ServerPlayer player, Level level, BlockPos pos, RegionFlag flag) {
        if (isBypassing(player) || level == null || flag == null) {
            return true;
        }
        IslandId island = IslandId.fromDimension(level.dimension());
        if (island == null) {
            return true;
        }
        if (flag == RegionFlag.BLOCK_BREAK && pos != null) {
            BlockState state = level.getBlockState(pos);
            if (BreakableBlockManager.resolveBreakTarget(island, pos, state) != null) {
                return true;
            }
        }
        return evaluateFlag(island, pos, flag) == RegionFlag.FlagState.ALLOW;
    }

    public static RegionFlag classifyBlockInteraction(Level level, BlockPos pos, BlockState state) {
        if (state == null) {
            return null;
        }
        RegionFlag byBlock = classifyBlockInteraction(state.getBlock());
        if (byBlock != null) {
            return byBlock;
        }
        if (level != null && pos != null && state.getMenuProvider(level, pos) != null) {
            return RegionFlag.CONTAINER_ACCESS;
        }
        return null;
    }

    public static RegionFlag classifyBlockInteraction(Block block) {
        if (block == null) {
            return null;
        }
        if (isContainerBlock(block)) {
            return RegionFlag.CONTAINER_ACCESS;
        }
        if (IslandProtectionManager.isProtectedInteractiveBlock(block)
                || IslandProtectionManager.isMutatingInteractiveBlock(block)) {
            return RegionFlag.INTERACT_BLOCK;
        }
        return null;
    }

    public static boolean isContainerBlock(Block block) {
        return block instanceof AbstractChestBlock<?>
                || block instanceof ChestBlock
                || block instanceof EnderChestBlock
                || block instanceof BarrelBlock
                || block instanceof ShulkerBoxBlock
                || block instanceof AbstractFurnaceBlock
                || block instanceof BrewingStandBlock
                || block instanceof HopperBlock
                || block instanceof DispenserBlock
                || block instanceof DropperBlock
                || block instanceof ChiseledBookShelfBlock
                || block instanceof DecoratedPotBlock;
    }

    public static boolean canInteractBlock(ServerPlayer player, Level level, BlockPos pos, BlockState state) {
        if (isBypassing(player)) {
            return true;
        }
        RegionFlag flag = classifyBlockInteraction(level, pos, state);
        if (flag == null) {
            return true;
        }
        return isAllowed(player, level, pos, flag);
    }

    public static RegionFlag classifyEntityInteraction(Entity entity) {
        if (entity == null) {
            return null;
        }
        if (entity instanceof HangingEntity) {
            return RegionFlag.ITEM_FRAME_INTERACT;
        }
        if (entity instanceof ArmorStand) {
            return RegionFlag.ARMOR_STAND_INTERACT;
        }
        if (entity instanceof Container || entity instanceof VehicleEntity) {
            return RegionFlag.INTERACT_ENTITY;
        }
        return null;
    }

    public static RegionFlag classifyEntityAttack(Entity entity) {
        if (entity == null) {
            return null;
        }
        if (entity instanceof Player) {
            return RegionFlag.PVP;
        }
        return classifyEntityInteraction(entity);
    }

    public static synchronized void registerEvents() {
        if (eventsRegistered) {
            return;
        }
        eventsRegistered = true;

        UseEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
            if (!SkyblockWorldScope.isActive()
                    || !(player instanceof ServerPlayer sp)
                    || isBypassing(sp)
                    || entity == null) {
                return InteractionResult.PASS;
            }
            if (NpcManager.isNpc(entity)
                    || NpcManager.isNpcNametag(entity)
                    || PetEntityManager.isPetDisplay(entity)) {
                return InteractionResult.PASS;
            }
            RegionFlag flag = classifyEntityInteraction(entity);
            if (flag != null && !isAllowed(sp, level, entity.blockPosition(), flag)) {
                sp.inventoryMenu.sendAllDataToRemote();
                return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
            if (!SkyblockWorldScope.isActive()
                    || !(player instanceof ServerPlayer sp)
                    || isBypassing(sp)
                    || entity == null) {
                return InteractionResult.PASS;
            }
            if (NpcManager.isNpc(entity)
                    || NpcManager.isNpcNametag(entity)
                    || PetEntityManager.isPetDisplay(entity)) {
                return InteractionResult.PASS;
            }
            RegionFlag flag = classifyEntityAttack(entity);
            if (flag != null && !isAllowed(sp, level, entity.blockPosition(), flag)) {
                return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });
    }
}
