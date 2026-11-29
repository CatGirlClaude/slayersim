package catgirlclaude.slayersim.ui;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.world.IslandId;
import catgirlclaude.slayersim.world.IslandRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.BlankFormat;
import net.minecraft.network.protocol.game.ClientboundResetScorePacket;
import net.minecraft.network.protocol.game.ClientboundSetDisplayObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetScorePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Per-player virtual Hypixel SkyBlock sidebar scoreboard built on native MC 26.1 packets.
 */
public final class ScoreboardManager {

    public static final String OBJECTIVE_NAME = "slayersim_sb";
    public static final int MAX_LINES = 15;

    public record SlayerSidebarStatus(String header, String progress) {
    }

    private static final String[] SEASONS = {
            "Early Spring", "Spring", "Late Spring",
            "Early Summer", "Summer", "Late Summer",
            "Early Autumn", "Autumn", "Late Autumn",
            "Early Winter", "Winter", "Late Winter"
    };

    private static final Scoreboard DUMMY_SCOREBOARD = new Scoreboard();
    private static final Map<UUID, List<Component>> SENT_LINES = new ConcurrentHashMap<>();
    private static final Set<UUID> INITIALIZED_PLAYERS = ConcurrentHashMap.newKeySet();
    private static volatile Function<ServerPlayer, SlayerSidebarStatus> slayerStatusProvider;

    private ScoreboardManager() {
    }

    public static void setSlayerStatusProvider(Function<ServerPlayer, SlayerSidebarStatus> provider) {
        slayerStatusProvider = provider;
    }

    public static void initPlayer(ServerPlayer player) {
        Objective obj = createObjective();
        player.connection.send(new ClientboundSetObjectivePacket(obj, ClientboundSetObjectivePacket.METHOD_ADD));
        player.connection.send(new ClientboundSetDisplayObjectivePacket(DisplaySlot.SIDEBAR, obj));
        SENT_LINES.remove(player.getUUID());
        INITIALIZED_PLAYERS.add(player.getUUID());
        updatePlayer(player);
    }

    public static void tick(ServerPlayer player) {
        long now = player.level().getServer().getTickCount();
        if (now % 10L != 0L) {
            return;
        }
        updatePlayer(player);
    }

    public static void updatePlayer(ServerPlayer player) {
        if (!INITIALIZED_PLAYERS.contains(player.getUUID())) {
            return;
        }
        SkyblockProfile profile = ProfileManager.getProfile(player);
        long clockTime = player.level().getOverworldClockTime();
        IslandId island = IslandId.fromDimension(player.level().dimension());
        String location = IslandRegistry.getDisplayLocation(island, player.getX(), player.getY(), player.getZ());

        Function<ServerPlayer, SlayerSidebarStatus> provider = slayerStatusProvider;
        SlayerSidebarStatus slayer = provider != null ? provider.apply(player) : null;

        List<Component> next = buildLines(
                formatSkyblockDate(clockTime),
                formatSkyblockTime(clockTime),
                isDaytime(clockTime),
                location,
                locationColor(island, location),
                profile.getPurse(),
                0,
                slayer != null ? slayer.header() : null,
                slayer != null ? slayer.progress() : null
        );

        List<Component> prev = SENT_LINES.get(player.getUUID());
        int total = next.size();
        for (int i = 0; i < total; i++) {
            Component line = next.get(i);
            int score = total - i;
            if (prev == null || i >= prev.size() || !prev.get(i).equals(line)) {
                player.connection.send(new ClientboundSetScorePacket(
                        "sb_" + i,
                        OBJECTIVE_NAME,
                        score,
                        Optional.of(line),
                        Optional.of(BlankFormat.INSTANCE)
                ));
            }
        }
        if (prev != null && prev.size() > total) {
            for (int i = total; i < prev.size(); i++) {
                player.connection.send(new ClientboundResetScorePacket("sb_" + i, OBJECTIVE_NAME));
            }
        }
        SENT_LINES.put(player.getUUID(), next);
    }

    public static void removePlayer(ServerPlayer player) {
        INITIALIZED_PLAYERS.remove(player.getUUID());
        SENT_LINES.remove(player.getUUID());
    }

    public static void clearAll() {
        INITIALIZED_PLAYERS.clear();
        SENT_LINES.clear();
    }

    public static List<Component> buildLines(
            String dateStr,
            String timeStr,
            String locationName,
            double purse,
            int bits,
            String slayerHeader,
            String slayerProgress
    ) {
        return buildLines(dateStr, timeStr, true, locationName, ChatFormatting.AQUA, purse, bits, slayerHeader, slayerProgress);
    }

    public static List<Component> buildLines(
            String dateStr,
            String timeStr,
            boolean daytime,
            String locationName,
            ChatFormatting locationColor,
            double purse,
            int bits,
            String slayerHeader,
            String slayerProgress
    ) {
        List<Component> lines = new ArrayList<>();
        String realDate = LocalDate.now().format(DateTimeFormatter.ofPattern("MM/dd/yy"));
        lines.add(Component.literal(realDate + " ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal("mini1A").withStyle(ChatFormatting.DARK_GRAY)));
        lines.add(Component.literal(" "));
        lines.add(Component.literal(" " + dateStr).withStyle(ChatFormatting.WHITE));
        lines.add(Component.literal(" " + timeStr + " ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(daytime ? SkyblockIcons.SUN : SkyblockIcons.MOON)
                        .withStyle(daytime ? ChatFormatting.YELLOW : ChatFormatting.AQUA)));
        ChatFormatting areaColor = locationColor != null ? locationColor : ChatFormatting.GRAY;
        lines.add(Component.literal(" " + SkyblockIcons.LOCATION + " ")
                .withStyle(ChatFormatting.GRAY)
                .append(Component.literal(locationName).withStyle(areaColor)));
        lines.add(Component.literal("  "));
        lines.add(Component.literal("Purse: ").withStyle(ChatFormatting.WHITE)
                .append(Component.literal(String.format(Locale.ROOT, "%,.0f", Math.max(0.0, purse)))
                        .withStyle(ChatFormatting.GOLD)));
        lines.add(Component.literal("Bits: ").withStyle(ChatFormatting.WHITE)
                .append(Component.literal(String.format(Locale.ROOT, "%,d", Math.max(0, bits)))
                        .withStyle(ChatFormatting.AQUA)));

        if (slayerHeader != null && !slayerHeader.isEmpty()) {
            lines.add(Component.literal("   "));
            lines.add(Component.literal("Slayer Quest").withStyle(ChatFormatting.WHITE));
            lines.add(Component.literal(slayerHeader).withStyle(ChatFormatting.RED));
            if (slayerProgress != null && !slayerProgress.isEmpty()) {
                lines.add(Component.literal(" " + slayerProgress).withStyle(ChatFormatting.GRAY));
            }
        }

        lines.add(Component.literal("    "));
        lines.add(Component.literal("www.hypixel.net").withStyle(ChatFormatting.YELLOW));

        if (lines.size() > MAX_LINES) {
            return lines.subList(0, MAX_LINES);
        }
        return lines;
    }

    public static boolean isDaytime(long worldTime) {
        long timeOfDay = Math.floorMod(worldTime, 24_000L);
        int totalMinutes = (int) ((timeOfDay * 60L) / 1000L + 360L) % 1440;
        int roundedMinutes = (totalMinutes / 10) * 10;
        int hour24 = roundedMinutes / 60;
        return hour24 >= 6 && hour24 < 19;
    }

    public static ChatFormatting locationColor(IslandId island, String locationName) {
        if (island == null) {
            return ChatFormatting.GRAY;
        }
        return switch (island) {
            case THE_END -> ChatFormatting.LIGHT_PURPLE;
            case CRIMSON_ISLE -> ChatFormatting.RED;
            case PRIVATE_ISLAND -> ChatFormatting.GREEN;
            case HUB -> "None".equalsIgnoreCase(locationName) ? ChatFormatting.GRAY : ChatFormatting.AQUA;
        };
    }

    public static String formatSkyblockDate(long worldTime) {
        long days = Math.floorDiv(Math.max(0L, worldTime), 24_000L);
        int seasonIdx = (int) ((days / 31L) % SEASONS.length);
        int dayOfMonth = (int) (days % 31L) + 1;
        return SEASONS[seasonIdx] + " " + dayOfMonth + ordinalSuffix(dayOfMonth);
    }

    public static String formatSkyblockTime(long worldTime) {
        long timeOfDay = Math.floorMod(worldTime, 24_000L);
        // 0 ticks = 6:00am in Minecraft; 1000 ticks = 1 hour
        int totalMinutes = (int) ((timeOfDay * 60L) / 1000L + 360L) % 1440;
        int roundedMinutes = (totalMinutes / 10) * 10;
        int hour24 = roundedMinutes / 60;
        int minute = roundedMinutes % 60;
        String amPm = hour24 >= 12 ? "pm" : "am";
        int hour12 = hour24 % 12;
        if (hour12 == 0) {
            hour12 = 12;
        }
        return String.format(Locale.ROOT, "%d:%02d%s", hour12, minute, amPm);
    }

    private static String ordinalSuffix(int day) {
        if (day >= 11 && day <= 13) {
            return "th";
        }
        return switch (day % 10) {
            case 1 -> "st";
            case 2 -> "nd";
            case 3 -> "rd";
            default -> "th";
        };
    }

    private static Objective createObjective() {
        return new Objective(
                DUMMY_SCOREBOARD,
                OBJECTIVE_NAME,
                ObjectiveCriteria.DUMMY,
                Component.literal("SKYBLOCK").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD),
                ObjectiveCriteria.RenderType.INTEGER,
                false,
                BlankFormat.INSTANCE
        );
    }
}
