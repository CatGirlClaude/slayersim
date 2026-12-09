package catgirlclaude.slayersim.world;

import catgirlclaude.slayersim.Slayersim;
import catgirlclaude.slayersim.logging.SlayerSimLogger;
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
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Imports Anvil {@code *.mca} region files into SlayerSim island dimensions without modifying
 * source folders or copying {@code .meta}, {@code last_access}, or {@code poi/} files.
 *
 * <p>Source lookup priority per island:</p>
 * <ol>
 *     <li>{@code config/slayersim/worlds/<island>/} (local user override)</li>
 *     <li>{@code <gameDir>/saves/Stillmap - <island>/dimensions/minecraft/<dim>/region/}</li>
 *     <li>Bundled mod JAR resources ({@code worlds/<island>/})</li>
 * </ol>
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
        onServerStarting(server, false);
    }

    public static void onServerStarting(MinecraftServer server, boolean forceImport) {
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
                        SlayerSim ships with bundled Hub, Private Island, The End, and Crimson Isle maps.

                        To override any island locally, place custom Anvil region files (r.X.Z.mca) into:
                          - hub/
                          - private_island/
                          - the_end/
                          - crimson_isle/

                        Only *.mca files are imported when a world save's dimension region folder is empty.
                        """);
            }
            IslandRegistry.loadOverrides(getWarpsConfigFile());
        } catch (IOException e) {
            Slayersim.LOGGER.error("Failed to prepare world import directories", e);
        }

        Path saveRoot = SkyblockWorldScope.normalizeSaveRoot(server.getWorldPath(LevelResource.ROOT));
        for (IslandId island : IslandId.values()) {
            Path targetRegionDir = saveRoot
                    .resolve("dimensions")
                    .resolve(Slayersim.MOD_ID)
                    .resolve(island.getId())
                    .resolve("region");
            try {
                Path bundledDir = findBundledWorldDir(island).orElse(null);
                Path sourceDir = resolveRegionSourceDir(worldsDir, savesDir, bundledDir, island);
                if (sourceDir == null) {
                    continue;
                }
                ImportReport report = importRegionFiles(sourceDir, targetRegionDir, forceImport);
                if (report.copiedCount() > 0) {
                    SlayerSimLogger.info(
                            SlayerSimLogger.Category.WORLD,
                            "Imported " + report.copiedCount() + " .mca region file(s) for island '" + island.getId()
                                    + "' from '" + sourceDir + "' (skipped " + report.skippedCount()
                                    + " non-.mca file(s), force=" + forceImport + ")."
                    );
                }
            } catch (IOException e) {
                Slayersim.LOGGER.error("Failed importing .mca region files for island '{}'", island.getId(), e);
            }
        }
    }

    public static void onServerStarted(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            level.getGameRules().set(GameRules.NATURAL_HEALTH_REGENERATION, false, server);
        }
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
            rules.set(GameRules.NATURAL_HEALTH_REGENERATION, false, server);
        }
    }

    private static Optional<Path> findBundledWorldDir(IslandId island) {
        return FabricLoader.getInstance()
                .getModContainer(Slayersim.MOD_ID)
                .flatMap(container -> container.findPath("worlds/" + island.getId()));
    }

    /**
     * Resolves the directory containing {@code region/*.mca} files for {@code island}.
     * Checks {@code worldsConfigDir/<island>} first, then matching {@code Stillmap - <name>}
     * world saves inside {@code savesDir}, and finally {@code bundledWorldDir}.
     */
    public static Path resolveRegionSourceDir(
            Path worldsConfigDir,
            Path savesDir,
            Path bundledWorldDir,
            IslandId island
    ) throws IOException {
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

        return findRegionDirInRoot(bundledWorldDir);
    }

    public static Path resolveRegionSourceDir(Path worldsConfigDir, Path savesDir, IslandId island) throws IOException {
        return resolveRegionSourceDir(worldsConfigDir, savesDir, null, island);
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

    public static ImportReport importRegionFiles(Path sourceDir, Path targetRegionDir) throws IOException {
        return importRegionFiles(sourceDir, targetRegionDir, false);
    }

    /**
     * Copies {@code *.mca} files from {@code sourceDir} to {@code targetRegionDir}. When
     * {@code forceOverwrite} is false, skips if {@code targetRegionDir} already has {@code *.mca} files;
     * when true, deletes stale {@code *.mca} files first and re-imports cleanly.
     */
    public static ImportReport importRegionFiles(
            Path sourceDir,
            Path targetRegionDir,
            boolean forceOverwrite
    ) throws IOException {
        if (sourceDir == null || !Files.isDirectory(sourceDir)) {
            return new ImportReport(0, 0, false);
        }

        if (!forceOverwrite && hasAnyMcaFile(targetRegionDir)) {
            return new ImportReport(0, 0, true);
        }

        if (forceOverwrite && Files.isDirectory(targetRegionDir)) {
            try (Stream<Path> existing = Files.list(targetRegionDir)) {
                for (Path oldFile : (Iterable<Path>) existing::iterator) {
                    if (Files.isRegularFile(oldFile) && isMcaFile(oldFile)) {
                        Files.deleteIfExists(oldFile);
                    }
                }
            }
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
                    // Resolve by string name so cross-filesystem copies (ZipFS -> OS disk) work cleanly
                    Path dest = targetRegionDir.resolve(src.getFileName().toString());
                    Files.copy(src, dest, StandardCopyOption.REPLACE_EXISTING);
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
