package catgirlclaude.slayersim.world;

import catgirlclaude.slayersim.Slayersim;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Imports Bobby / Stillmap Anvil {@code *.mca} region files into SlayerSim island dimensions
 * without modifying source folders or copying {@code .meta}, {@code last_access}, or {@code poi/} files.
 */
public final class WorldImportManager {

    private static final List<String> SAVE_REGION_SUBPATHS = List.of(
            "dimensions/minecraft/overworld/region",
            "dimensions/minecraft/the_nether/region",
            "dimensions/minecraft/the_end/region",
            "region"
    );

    public record ImportReport(int copiedCount, int skippedCount, boolean targetAlreadyPopulated) {
    }

    private WorldImportManager() {
    }

    public static Path getConfigDir() {
        return FabricLoader.getInstance().getConfigDir().resolve(Slayersim.MOD_ID);
    }

    public static Path getWorldsConfigDir() {
        return getConfigDir().resolve("worlds");
    }

    public static Path getWarpsConfigFile() {
        return getConfigDir().resolve("warps.json");
    }

    public static void onServerStarting(MinecraftServer server) {
        Path worldsDir = getWorldsConfigDir();
        Path savesDir = FabricLoader.getInstance().getGameDir().resolve("saves");
        try {
            Files.createDirectories(worldsDir);
            for (IslandId island : IslandId.values()) {
                Files.createDirectories(worldsDir.resolve(island.getId()));
            }
            Path readme = worldsDir.resolve("README.txt");
            if (!Files.exists(readme)) {
                Files.writeString(readme, """
                        Place extracted Bobby/Stillmap Anvil region files (r.X.Z.mca) into:
                          - hub/
                          - private_island/
                          - the_end/
                          - crimson_isle/

                        If a folder above is empty, SlayerSim also automatically checks the instance's
                        saves/ folder for matching Stillmap world saves (Stillmap - Hub, Stillmap - Private Island,
                        Stillmap - The End, Stillmap - crimson island) and imports only region/*.mca read-only.
                        """);
            }
            IslandRegistry.loadOverrides(getWarpsConfigFile());
        } catch (IOException e) {
            Slayersim.LOGGER.error("Failed to prepare world import directories", e);
        }

        Path saveRoot = server.getWorldPath(LevelResource.ROOT);
        for (IslandId island : IslandId.values()) {
            Path targetRegionDir = saveRoot
                    .resolve("dimensions")
                    .resolve(Slayersim.MOD_ID)
                    .resolve(island.getId())
                    .resolve("region");
            try {
                Path sourceDir = resolveRegionSourceDir(worldsDir, savesDir, island);
                if (sourceDir == null) {
                    continue;
                }
                ImportReport report = importRegionFiles(sourceDir, targetRegionDir);
                if (report.copiedCount() > 0) {
                    Slayersim.LOGGER.info(
                            "Imported {} .mca region file(s) for island '{}' from '{}' (skipped {} non-.mca file(s)).",
                            report.copiedCount(), island.getId(), sourceDir, report.skippedCount()
                    );
                }
            } catch (IOException e) {
                Slayersim.LOGGER.error("Failed importing .mca region files for island '{}'", island.getId(), e);
            }
        }
    }

    public static void onServerStarted(MinecraftServer server) {
        for (IslandId island : IslandId.values()) {
            ServerLevel level = server.getLevel(island.getDimensionKey());
            if (level == null) {
                Slayersim.LOGGER.warn("Island dimension '{}' was not loaded!", island.getDimensionKey().identifier());
                continue;
            }
            GameRules rules = level.getGameRules();
            rules.set(GameRules.SPAWN_MOBS, false, server);
            rules.set(GameRules.SPAWN_MONSTERS, false, server);
            rules.set(GameRules.ADVANCE_WEATHER, false, server);
            rules.set(GameRules.MOB_GRIEFING, false, server);
            rules.set(GameRules.KEEP_INVENTORY, true, server);
            rules.set(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, 0, server);
        }
    }

    /**
     * Resolves the directory containing {@code region/*.mca} files for {@code island}.
     * Checks {@code worldsConfigDir/<island>} first, then falls back to matching
     * {@code Stillmap - <name>} world saves inside {@code savesDir} (ignoring {@code poi/}).
     */
    public static Path resolveRegionSourceDir(Path worldsConfigDir, Path savesDir, IslandId island) throws IOException {
        if (worldsConfigDir != null) {
            Path configured = worldsConfigDir.resolve(island.getId());
            Path resolved = findRegionDirInRoot(configured);
            if (resolved != null) {
                return resolved;
            }
        }

        if (savesDir != null && Files.isDirectory(savesDir)) {
            String targetName = island.getStillmapSaveName();
            try (Stream<Path> dirs = Files.list(savesDir)) {
                for (Path candidate : (Iterable<Path>) dirs::iterator) {
                    if (Files.isDirectory(candidate)
                            && candidate.getFileName().toString().equalsIgnoreCase(targetName)) {
                        Path resolved = findRegionDirInRoot(candidate);
                        if (resolved != null) {
                            return resolved;
                        }
                    }
                }
            }
        }
        return null;
    }

    private static Path findRegionDirInRoot(Path root) throws IOException {
        if (root == null || !Files.isDirectory(root)) {
            return null;
        }
        if (hasAnyMcaFile(root)) {
            return root;
        }
        for (String sub : SAVE_REGION_SUBPATHS) {
            Path candidate = root.resolve(sub);
            if (hasAnyMcaFile(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    private static boolean hasAnyMcaFile(Path dir) throws IOException {
        if (!Files.isDirectory(dir)) {
            return false;
        }
        try (Stream<Path> files = Files.list(dir)) {
            return files.anyMatch(p -> Files.isRegularFile(p) && isMcaFile(p));
        }
    }

    /**
     * Copies {@code *.mca} files from {@code sourceDir} to {@code targetRegionDir} if the target
     * directory has no existing {@code *.mca} files.
     */
    public static ImportReport importRegionFiles(Path sourceDir, Path targetRegionDir) throws IOException {
        if (sourceDir == null || !Files.isDirectory(sourceDir)) {
            return new ImportReport(0, 0, false);
        }

        if (hasAnyMcaFile(targetRegionDir)) {
            return new ImportReport(0, 0, true);
        }

        int copied = 0;
        int skipped = 0;
        try (Stream<Path> files = Files.list(sourceDir)) {
            for (Path src : (Iterable<Path>) files::iterator) {
                if (!Files.isRegularFile(src)) {
                    skipped++;
                    continue;
                }
                if (isMcaFile(src)) {
                    Files.createDirectories(targetRegionDir);
                    Path dest = targetRegionDir.resolve(src.getFileName());
                    Files.copy(src, dest, StandardCopyOption.COPY_ATTRIBUTES);
                    copied++;
                } else {
                    skipped++;
                }
            }
        }
        return new ImportReport(copied, skipped, false);
    }

    private static boolean isMcaFile(Path path) {
        return path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".mca");
    }

    /**
     * Ensures a 5x5 floor platform exists beneath {@code feetPos} in void placeholder dimensions
     * when no terrain chunk has been imported yet.
     */
    public static void ensureSafetyPlatform(ServerLevel level, BlockPos feetPos, IslandId island) {
        BlockPos below = feetPos.below();
        if (!level.getBlockState(below).getCollisionShape(level, below).isEmpty()) {
            return;
        }
        BlockState floor = island.getPlatformBlock().defaultBlockState();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                BlockPos target = below.offset(dx, 0, dz);
                if (level.getBlockState(target).isAir()) {
                    level.setBlock(target, floor, 3);
                }
            }
        }
    }
}
