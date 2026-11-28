package catgirlclaude.slayersim;

import catgirlclaude.slayersim.combat.DamageEngine;
import catgirlclaude.slayersim.combat.DamageNumbers;
import catgirlclaude.slayersim.combat.MobHealthManager;
import catgirlclaude.slayersim.combat.ShortbowManager;
import catgirlclaude.slayersim.commands.DebugCommands;
import catgirlclaude.slayersim.commands.HelpCommand;
import catgirlclaude.slayersim.commands.ItemCommands;
import catgirlclaude.slayersim.commands.LoadoutCommands;
import catgirlclaude.slayersim.commands.MobCommands;
import catgirlclaude.slayersim.commands.NpcAndHexCommands;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.AbilityDispatcher;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.mobs.MobSpawnerManager;
import catgirlclaude.slayersim.npc.NpcManager;
import catgirlclaude.slayersim.stats.PlayerBuffManager;
import catgirlclaude.slayersim.stats.PlayerVitals;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ActionBarManager;
import catgirlclaude.slayersim.ui.ScoreboardManager;
import catgirlclaude.slayersim.ui.TabListManager;
import catgirlclaude.slayersim.ui.menu.SkyblockMenuItem;
import catgirlclaude.slayersim.world.WarpManager;
import catgirlclaude.slayersim.world.WorldImportManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Slayersim implements ModInitializer {
    public static final String MOD_ID = "slayersim";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ItemRegistry.registerDefaults();
        SkyblockMenuItem.register();
        AbilityDispatcher.register();
        ShortbowManager.register();
        NpcManager.registerDefaults();
        NpcManager.registerEvents();

        WarpManager.registerIslandChangeListener((player, island) -> {
            ScoreboardManager.updatePlayer(player);
            TabListManager.updatePlayer(player);
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            HelpCommand.register(dispatcher);
            DebugCommands.register(dispatcher);
            ItemCommands.register(dispatcher);
            LoadoutCommands.register(dispatcher);
            WarpManager.registerCommands(dispatcher);
            MobCommands.register(dispatcher);
            NpcAndHexCommands.register(dispatcher);
        });

        ServerLifecycleEvents.SERVER_STARTING.register(WorldImportManager::onServerStarting);
        ServerLifecycleEvents.SERVER_STARTED.register(WorldImportManager::onServerStarted);

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.getPlayer();
            StatBlock stats = StatPipeline.getStats(player);
            PlayerVitals.getOrCreate(player, stats);
            SkyblockMenuItem.ensureInHotbar(player);
            ScoreboardManager.initPlayer(player);
            TabListManager.initPlayer(player);
            ActionBarManager.sendNow(player, stats, ProfileManager.getProfile(player));
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            ServerPlayer player = handler.getPlayer();
            StatPipeline.invalidate(player.getUUID());
            PlayerVitals.remove(player.getUUID());
            PlayerBuffManager.clearPlayer(player.getUUID());
            AbilityDispatcher.clearPlayer(player.getUUID());
            ShortbowManager.clearPlayer(player.getUUID());
            ActionBarManager.clearPlayer(player.getUUID());
            ScoreboardManager.removePlayer(player);
            TabListManager.removePlayer(player);
        });

        ServerEntityEvents.EQUIPMENT_CHANGE.register((entity, slot, previous, current) -> {
            if (entity instanceof ServerPlayer player) {
                StatPipeline.invalidate(player.getUUID());
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            PlayerBuffManager.tick(server);
            long tick = server.getTickCount();
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                StatBlock stats = StatPipeline.getStats(player);
                SkyblockProfile profile = ProfileManager.getProfile(player);
                PlayerVitals.tick(player, stats);
                ActionBarManager.tick(player, stats, profile);
                ScoreboardManager.tick(player);
                TabListManager.tick(player);
                if (tick % 20L == 0L) {
                    SkyblockMenuItem.ensureInHotbar(player);
                }
            }
            MobSpawnerManager.tick(server);
            NpcManager.tick(server);
            DamageEngine.tickFerocityQueue(server);
            DamageNumbers.tick(server);
        });

        ServerEntityEvents.ENTITY_LOAD.register((entity, world) ->
                NpcManager.onEntityLoad(entity)
        );

        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) ->
                MobHealthManager.remove(entity.getUUID())
        );

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            StatPipeline.clearCache();
            PlayerVitals.clearAll();
            PlayerBuffManager.clearAll();
            AbilityDispatcher.clearAll();
            ShortbowManager.clearAll();
            ActionBarManager.clearAll();
            ScoreboardManager.clearAll();
            TabListManager.clearAll();
            MobHealthManager.clear();
            MobSpawnerManager.clearRuntime();
            NpcManager.clearRuntime(server);
            DamageNumbers.clearAll();
            DamageEngine.clearFerocityQueue();
        });

        LOGGER.info("SlayerSim initialized ({} SkyBlock items registered).", ItemRegistry.allIds().size());
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
