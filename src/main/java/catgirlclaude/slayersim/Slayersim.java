package catgirlclaude.slayersim;

import catgirlclaude.slayersim.collection.CollectionRegistry;
import catgirlclaude.slayersim.combat.DamageEngine;
import catgirlclaude.slayersim.combat.DamageNumbers;
import catgirlclaude.slayersim.combat.MobHealthManager;
import catgirlclaude.slayersim.combat.PlayerDeathHandler;
import catgirlclaude.slayersim.combat.ShortbowManager;
import catgirlclaude.slayersim.commands.CollectionAndCraftingCommands;
import catgirlclaude.slayersim.commands.DebugCommands;
import catgirlclaude.slayersim.commands.DevCommands;
import catgirlclaude.slayersim.commands.HelpCommand;
import catgirlclaude.slayersim.commands.ItemCommands;
import catgirlclaude.slayersim.commands.LoadoutCommands;
import catgirlclaude.slayersim.commands.MobCommands;
import catgirlclaude.slayersim.commands.NpcAndHexCommands;
import catgirlclaude.slayersim.commands.SlayerCommands;
import catgirlclaude.slayersim.commands.StashCommands;
import catgirlclaude.slayersim.crafting.RecipeRegistry;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.data.StashManager;
import catgirlclaude.slayersim.items.AbilityDispatcher;
import catgirlclaude.slayersim.items.ItemDef;
import catgirlclaude.slayersim.items.ItemLoreBuilder;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.ItemRequirement;
import catgirlclaude.slayersim.items.SkyblockItemUseGuard;
import catgirlclaude.slayersim.logging.SlayerSimLogger;
import catgirlclaude.slayersim.mobs.MobSpawnerManager;
import catgirlclaude.slayersim.npc.NpcManager;
import catgirlclaude.slayersim.pets.PetCombatHooks;
import catgirlclaude.slayersim.pets.PetEntityManager;
import catgirlclaude.slayersim.pets.PetInteractionHandler;
import catgirlclaude.slayersim.slayer.SlayerQuestManager;
import catgirlclaude.slayersim.stats.PlayerBuffManager;
import catgirlclaude.slayersim.stats.PlayerVitals;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ActionBarManager;
import catgirlclaude.slayersim.ui.ScoreboardManager;
import catgirlclaude.slayersim.ui.ServerSignInput;
import catgirlclaude.slayersim.ui.TabListManager;
import catgirlclaude.slayersim.ui.menu.HexGui;
import catgirlclaude.slayersim.ui.menu.KatGui;
import catgirlclaude.slayersim.ui.menu.ShopSellSupport;
import catgirlclaude.slayersim.ui.menu.SkyblockMenuItem;
import catgirlclaude.slayersim.world.BreakableBlockManager;
import catgirlclaude.slayersim.world.DropDelivery;
import catgirlclaude.slayersim.world.IslandId;
import catgirlclaude.slayersim.world.IslandProtectionManager;
import catgirlclaude.slayersim.world.IslandRegistry;
import catgirlclaude.slayersim.world.PendingJoinQueue;
import catgirlclaude.slayersim.world.SkyblockWorldScope;
import catgirlclaude.slayersim.world.WarpManager;
import catgirlclaude.slayersim.world.WarpPoint;
import catgirlclaude.slayersim.world.WorldGuardManager;
import catgirlclaude.slayersim.world.WorldImportManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Slayersim implements ModInitializer {
    public static final String MOD_ID = "slayersim";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ItemRegistry.registerDefaults();
        CollectionRegistry.loadDefaults();
        RecipeRegistry.loadDefaults();
        SkyblockMenuItem.register();
        AbilityDispatcher.register();
        ShortbowManager.register();
        NpcManager.registerDefaults();
        NpcManager.registerEvents();
        WorldGuardManager.registerEvents();
        PetInteractionHandler.register();
        SkyblockItemUseGuard.register();
        ScoreboardManager.setSlayerStatusProvider(SlayerQuestManager::getSidebarStatus);
        PlayerDeathHandler.registerListener(SlayerQuestManager::onPlayerDeath);

        WarpManager.registerIslandChangeListener((player, island) -> {
            if (!SkyblockWorldScope.isActive()) {
                return;
            }
            SlayerQuestManager.onIslandChanged(player, island);
            PetEntityManager.clearPlayer(player);
            PetInteractionHandler.clearPlayer(player.getUUID());
            ProfileManager.getProfile(player).setLastIslandId(island.getId());
            BreakableBlockManager.clearPlayer(player);
            IslandProtectionManager.syncPlayer(player);
            ScoreboardManager.updatePlayer(player);
            TabListManager.updatePlayer(player);
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            HelpCommand.register(dispatcher);
            DebugCommands.register(dispatcher);
            DevCommands.register(dispatcher);
            ItemCommands.register(dispatcher);
            LoadoutCommands.register(dispatcher);
            WarpManager.registerCommands(dispatcher);
            MobCommands.register(dispatcher);
            NpcAndHexCommands.register(dispatcher);
            CollectionAndCraftingCommands.register(dispatcher);
            SlayerCommands.register(dispatcher);
            StashCommands.register(dispatcher);
        });

        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            if (SkyblockWorldScope.evaluateForServer(server)) {
                boolean forceImport = SkyblockWorldScope.needsIslandImport(server);
                WorldImportManager.onServerStarting(server, forceImport);
                SkyblockWorldScope.markIslandsImported(server);
            }
        });
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            if (SkyblockWorldScope.isActive()) {
                WorldImportManager.onServerStarted(server);
            }
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (!SkyblockWorldScope.isActive()) {
                return;
            }
            ServerPlayer player = handler.getPlayer();
            SkyblockProfile profile = ProfileManager.getProfile(player);
            StatBlock stats = StatPipeline.getStats(player);
            PlayerVitals.getOrCreate(player, stats);
            SkyblockMenuItem.ensureInHotbar(player);

            boolean firstJoin = !profile.hasJoinedSkyblock();
            IslandId targetIsland;
            String targetWarpId;
            if (firstJoin) {
                profile.setHasJoinedSkyblock(true);
                targetIsland = IslandId.PRIVATE_ISLAND;
                profile.setLastIslandId(targetIsland.getId());
                targetWarpId = "is";
            } else {
                IslandId lastIsland = IslandId.fromId(profile.getLastIslandId());
                targetIsland = lastIsland != null ? lastIsland : IslandId.PRIVATE_ISLAND;
                WarpPoint resumeWarp = IslandRegistry.getDefaultWarp(targetIsland);
                targetWarpId = resumeWarp != null ? resumeWarp.id() : "is";
            }

            // MinecraftServer.execute runs synchronously on the server thread, so queue until END_SERVER_TICK
            // after PlayerList.placeNewPlayer finishes registering the player in their initial ServerLevel.
            PendingJoinQueue.schedule(player.getUUID(), () -> {
                if (player.hasDisconnected() || player.isRemoved()) {
                    return;
                }
                IslandId currentIsland = IslandId.fromDimension(player.level().dimension());
                if (firstJoin || currentIsland != targetIsland) {
                    WarpManager.warp(player, targetWarpId);
                }
                IslandProtectionManager.syncPlayer(player);
                ItemLoreBuilder.forceSyncPlayer(player, profile);
                ScoreboardManager.initPlayer(player);
                TabListManager.initPlayer(player);
                StatBlock latestStats = StatPipeline.getStats(player);
                ActionBarManager.sendNow(player, latestStats, profile);
                StashManager.sendReminderIfNonEmpty(player);

                if (firstJoin) {
                    player.sendSystemMessage(Component.literal("Welcome to ")
                            .withStyle(ChatFormatting.YELLOW)
                            .append(Component.literal("Hypixel SkyBlock").withStyle(ChatFormatting.GREEN))
                            .append(Component.literal("!").withStyle(ChatFormatting.YELLOW)));
                    SlayerSimLogger.info(SlayerSimLogger.Category.PROFILE,
                            "First SkyBlock join for " + player.getName().getString() + " -> Private Island");
                } else {
                    SlayerSimLogger.info(SlayerSimLogger.Category.PROFILE,
                            "Resumed SkyBlock session for " + player.getName().getString() + " on " + targetIsland.getId());
                }
            });
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            ServerPlayer player = handler.getPlayer();
            ServerSignInput.clear(player.getUUID());
            HexGui.returnStagedItem(player);
            KatGui.returnStagedPet(player);
            ShopSellSupport.clearPlayer(player.getUUID());
            PendingJoinQueue.cancel(player.getUUID());
            BreakableBlockManager.clearPlayer(player);
            IslandProtectionManager.clearPlayer(player);
            StatPipeline.invalidate(player.getUUID());
            PlayerVitals.remove(player.getUUID());
            PlayerBuffManager.clearPlayer(player.getUUID());
            AbilityDispatcher.clearPlayer(player.getUUID());
            ShortbowManager.clearPlayer(player.getUUID());
            ItemRequirement.clearPlayer(player.getUUID());
            ItemLoreBuilder.clearPlayer(player.getUUID());
            NpcManager.clearPlayer(player.getUUID());
            PetEntityManager.clearPlayer(player);
            PetInteractionHandler.clearPlayer(player.getUUID());
            PetCombatHooks.clearPlayer(player.getUUID());
            SlayerQuestManager.onPlayerDisconnect(player);
            ActionBarManager.clearPlayer(player.getUUID());
            ScoreboardManager.removePlayer(player);
            TabListManager.removePlayer(player);
        });

        ServerEntityEvents.EQUIPMENT_CHANGE.register((entity, slot, previous, current) -> {
            if (SkyblockWorldScope.isActive() && entity instanceof ServerPlayer player) {
                StatPipeline.invalidate(player.getUUID());
                if (!current.isEmpty()) {
                    SkyblockProfile profile = ProfileManager.getProfile(player);
                    ItemLoreBuilder.syncRequirementLore(current, profile);
                    if (slot.isArmor()) {
                        ItemDef def = ItemRegistry.resolve(current);
                        if (def != null) {
                            ItemRequirement unmet = def.firstUnmetRequirement(profile);
                            if (unmet != null) {
                                ItemRequirement.notifyCannotUse(player, unmet);
                            }
                        }
                    }
                }
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (!SkyblockWorldScope.isActive()) {
                return;
            }
            PendingJoinQueue.drainAll();
            PlayerBuffManager.tick(server);
            long tick = server.getTickCount();
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                IslandProtectionManager.syncPlayer(player);
                SkyblockProfile profile = ProfileManager.getProfile(player);
                if (profile.tickGodPotion()) {
                    StatPipeline.invalidate(player.getUUID());
                    player.sendSystemMessage(Component.literal("Your God Potion effects have worn off!")
                            .withStyle(ChatFormatting.YELLOW));
                }
                if (tick % 20L == 0L && profile.hasGodPotionActive()) {
                    player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, true, false, false));
                    player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 300, 0, true, false, false));
                    player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 300, 0, true, false, false));
                }
                StatBlock stats = StatPipeline.getStats(player);
                ItemLoreBuilder.syncIfProgressionChanged(player, profile);
                PlayerVitals.tick(player, stats);
                ActionBarManager.tick(player, stats, profile);
                ScoreboardManager.tick(player);
                TabListManager.tick(player);
                if (tick % 20L == 0L) {
                    SkyblockMenuItem.ensureInHotbar(player);
                }
                if (tick > 0L && tick % 6000L == 0L) {
                    StashManager.sendReminderIfNonEmpty(player);
                }
            }
            MobSpawnerManager.tick(server);
            SlayerQuestManager.tick(server);
            BreakableBlockManager.tick(server);
            NpcManager.tick(server);
            PetEntityManager.tick(server);
            PetCombatHooks.tickBurnEffects(server);
            DamageEngine.tickFerocityQueue(server);
            DamageNumbers.tick(server);
        });

        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            NpcManager.onEntityLoad(entity);
            PetEntityManager.onEntityLoad(entity);
        });

        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            MobHealthManager.remove(entity.getUUID());
            if (entity instanceof ItemEntity && entity.getRemovalReason() != null && entity.getRemovalReason().shouldDestroy()) {
                DropDelivery.onEntityRemoved(entity.getUUID());
            }
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            HexGui.clearAllSessions(server);
            KatGui.clearAllSessions(server);
            ShopSellSupport.clearAll();
            PendingJoinQueue.clear();
            DropDelivery.clearAll();
            StatPipeline.clearCache();
            PlayerVitals.clearAll();
            PlayerBuffManager.clearAll();
            AbilityDispatcher.clearAll();
            ShortbowManager.clearAll();
            ItemRequirement.clearAll();
            ItemLoreBuilder.clearAll();
            ActionBarManager.clearAll();
            ScoreboardManager.clearAll();
            TabListManager.clearAll();
            MobHealthManager.clear();
            MobSpawnerManager.clearRuntime();
            SlayerQuestManager.clearAll(server);
            BreakableBlockManager.restoreAllAndClear(server);
            NpcManager.clearRuntime(server);
            PetEntityManager.clearAll(server);
            PetCombatHooks.clearAll();
            DamageNumbers.clearAll();
            DamageEngine.clearFerocityQueue();
            SkyblockWorldScope.reset();
        });

        LOGGER.info("SlayerSim initialized ({} SkyBlock items registered).", ItemRegistry.allIds().size());
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
