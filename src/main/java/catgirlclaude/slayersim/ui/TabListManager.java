package catgirlclaude.slayersim.ui;

import catgirlclaude.slayersim.combat.CombatXpManager;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemDef;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.mixin.ClientboundPlayerInfoUpdatePacketAccessor;
import catgirlclaude.slayersim.slayer.SlayerType;
import catgirlclaude.slayersim.stats.MagicalPower;
import catgirlclaude.slayersim.stats.PlayerBuffManager;
import catgirlclaude.slayersim.stats.PlayerVitals;
import catgirlclaude.slayersim.stats.PowerStone;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.world.IslandId;
import catgirlclaude.slayersim.world.IslandRegistry;
import com.google.common.collect.ImmutableMultimap;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundTabListPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameType;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Renders the 80-slot (4 columns x 20 rows) Hypixel SkyBlock Tab List via fake player entries
 * and batched {@link ClientboundPlayerInfoUpdatePacket} diffs.
 */
public final class TabListManager {

    public static final int COLUMNS = 4;
    public static final int ROWS = 20;
    public static final int TOTAL_SLOTS = COLUMNS * ROWS;

    /**
     * Mojang-signed solid #606060 gray skin (face 100% solid RGB(96,96,96), transparent hat layer)
     * matching Hypixel's blank gray tab list avatars. The Mojang signature is required because MC 26.1
     * enforces {@code requireSecure = true} for all non-local player entries.
     */
    public static final String EMPTY_GRAY_SKIN_VALUE =
            "ewogICJ0aW1lc3RhbXAiIDogMTY5NjEyNTkzNzM4NSwKICAicHJvZmlsZUlkIiA6ICIzOTg5OGFiODFmMjU0NmQxOGIyY2ExMTE1MDRkZGU1MCIsCiAgInByb2ZpbGVOYW1lIiA6ICI4YjJjYTExMTUwNGRkZTUwIiwKICAic2lnbmF0dXJlUmVxdWlyZWQiIDogdHJ1ZSwKICAidGV4dHVyZXMiIDogewogICAgIlNLSU4iIDogewogICAgICAidXJsIiA6ICJodHRwOi8vdGV4dHVyZXMubWluZWNyYWZ0Lm5ldC90ZXh0dXJlL2E4Zjc0MDE4MjkyYjE0ZjMxM2QwZTI1MzY3ZGRhZjMwM2FmYTZjZTg1YTcxNGRmMTgyNWJjMjdlYWE0YWMzYWUiLAogICAgICAibWV0YWRhdGEiIDogewogICAgICAgICJtb2RlbCIgOiAic2xpbSIKICAgICAgfQogICAgfQogIH0KfQ==";
    public static final String EMPTY_GRAY_SKIN_SIGNATURE =
            "wFFiqzZxopdLgu8cHAF0+EnHeFudEMyo6EI1LpMvLtmL5gvFtMcD8MqqtQkT+a6FAf5rJVfkh1WH5UPtzZGgl7g0gUGlkR6bKFc6vF0K+w0wD2WsuzsMMFoxnHfbMnc27H9NOwIJa/zhPcGMbvJ5r2JlbutXayhrV+eMZkzB5QoUZmTSgEgzL3eCUe1N6cns0ocZaHDo/oftgjsJ3/fgygNuFyP5bpwnP0yKquFqmh4aF/gCgIpPshhOxwXo9BX87DKOKe3jFjj7EkkJSlVGXip8KEHAyj95JbP0tiX5jhPOGi1cGjsypn6DZWcEAX7JUbQb7cWZRrouGS+bClxUQSH6J8+/jCAfwXUrZqOEmV07qU4he/meck88OK83I+WwxG1oGNxL9dqINf4CnD8mBP13W+dj06o/GQ5TpR18vA6VJGWyuYrgvTT4VA5ZlJ4gacuHxrFwHuEOnD1p+5Pyz5UlGoYpC9tPNaaIljgGmrVVQL3UmcbKXFM5CZjM6FY4RY9bP5ssNv2gEJ+dLydJ9E7lIc5nJXVJgWB3R8ywFKPrPuEoC9PAQLeN4YBgPUVEvhc25XO+bSK3/7id0F+8TdCypiqIo6BLFdAVXN+Ny5jHsc478FO7SyHIP4ur1JNh/ZcNv+IIS5ZX3/CCAw5IQy6/SWimQQvE47v7HCLBQr8=";

    private static final PropertyMap EMPTY_GRAY_PROPERTIES = new PropertyMap(
            ImmutableMultimap.of("textures", new Property("textures", EMPTY_GRAY_SKIN_VALUE, EMPTY_GRAY_SKIN_SIGNATURE))
    );

    private static final Component HEADER = Component.empty()
            .append(Component.literal("SLAYERSIM\n").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
            .append(Component.literal("Hypixel SkyBlock Combat Simulator").withStyle(ChatFormatting.GRAY));

    private static final UUID[] SLOT_UUIDS = new UUID[TOTAL_SLOTS];
    private static final GameProfile[] SLOT_PROFILES = new GameProfile[TOTAL_SLOTS];
    private static final List<UUID> SLOT_UUID_LIST;

    static {
        List<UUID> uuids = new ArrayList<>(TOTAL_SLOTS);
        for (int i = 0; i < TOTAL_SLOTS; i++) {
            UUID uuid = slotUuid(i);
            SLOT_UUIDS[i] = uuid;
            SLOT_PROFILES[i] = new GameProfile(uuid, slotUsername(i), EMPTY_GRAY_PROPERTIES);
            uuids.add(uuid);
        }
        SLOT_UUID_LIST = List.copyOf(uuids);
    }

    private static final Map<UUID, Component[]> SENT_CELLS = new ConcurrentHashMap<>();
    private static final Map<UUID, Component> SENT_FOOTERS = new ConcurrentHashMap<>();

    private TabListManager() {
    }

    public static GameProfile slotProfile(int index) {
        return SLOT_PROFILES[index];
    }

    public static int slotIndex(int col, int row) {
        if (col < 0 || col >= COLUMNS || row < 0 || row >= ROWS) {
            throw new IndexOutOfBoundsException("Tab cell (" + col + ", " + row + ") out of 4x20 grid");
        }
        return col * ROWS + row;
    }

    public static String slotUsername(int index) {
        return String.format(Locale.ROOT, "!%02d", index);
    }

    public static UUID slotUuid(int index) {
        return UUID.nameUUIDFromBytes(("slayersim:tab:" + index).getBytes(StandardCharsets.UTF_8));
    }

    public static void initPlayer(ServerPlayer player) {
        EnumSet<ClientboundPlayerInfoUpdatePacket.Action> actions = EnumSet.of(
                ClientboundPlayerInfoUpdatePacket.Action.ADD_PLAYER,
                ClientboundPlayerInfoUpdatePacket.Action.UPDATE_LISTED,
                ClientboundPlayerInfoUpdatePacket.Action.UPDATE_LATENCY,
                ClientboundPlayerInfoUpdatePacket.Action.UPDATE_DISPLAY_NAME,
                ClientboundPlayerInfoUpdatePacket.Action.UPDATE_LIST_ORDER
        );

        List<ClientboundPlayerInfoUpdatePacket.Entry> entries = new ArrayList<>(TOTAL_SLOTS);
        for (int i = 0; i < TOTAL_SLOTS; i++) {
            entries.add(new ClientboundPlayerInfoUpdatePacket.Entry(
                    SLOT_UUIDS[i],
                    SLOT_PROFILES[i],
                    true,
                    0,
                    GameType.SURVIVAL,
                    Component.empty(),
                    false,
                    TOTAL_SLOTS - i,
                    null
            ));
        }

        ClientboundPlayerInfoUpdatePacket packet = new ClientboundPlayerInfoUpdatePacket(actions, List.of());
        ((ClientboundPlayerInfoUpdatePacketAccessor) packet).slayersim$setEntries(entries);
        player.connection.send(packet);

        SENT_FOOTERS.remove(player.getUUID());
        SENT_CELLS.put(player.getUUID(), new Component[TOTAL_SLOTS]);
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
        if (!SENT_CELLS.containsKey(player.getUUID())) {
            return;
        }
        Component[] next = buildCells(player);
        Component[] prev = SENT_CELLS.get(player.getUUID());

        List<ClientboundPlayerInfoUpdatePacket.Entry> changed = new ArrayList<>();
        for (int i = 0; i < TOTAL_SLOTS; i++) {
            Component cell = next[i] == null ? Component.empty() : next[i];
            if (prev[i] == null || !prev[i].equals(cell)) {
                prev[i] = cell;
                changed.add(new ClientboundPlayerInfoUpdatePacket.Entry(
                        SLOT_UUIDS[i],
                        SLOT_PROFILES[i],
                        true,
                        0,
                        GameType.SURVIVAL,
                        cell,
                        false,
                        TOTAL_SLOTS - i,
                        null
                ));
            }
        }

        if (!changed.isEmpty()) {
            ClientboundPlayerInfoUpdatePacket packet = new ClientboundPlayerInfoUpdatePacket(
                    EnumSet.of(ClientboundPlayerInfoUpdatePacket.Action.UPDATE_DISPLAY_NAME),
                    List.of()
            );
            ((ClientboundPlayerInfoUpdatePacketAccessor) packet).slayersim$setEntries(changed);
            player.connection.send(packet);
        }

        SkyblockProfile profile = ProfileManager.getProfile(player);
        long now = player.level().getServer().getTickCount();
        List<PlayerBuffManager.ActiveEffect> activeEffects = PlayerBuffManager.getActiveEffects(player.getUUID(), now);
        Component footer = buildFooter(activeEffects, profile.isSandboxMode(), profile.isFreeHexMode());
        Component prevFooter = SENT_FOOTERS.get(player.getUUID());
        if (prevFooter == null || !prevFooter.equals(footer)) {
            SENT_FOOTERS.put(player.getUUID(), footer);
            player.connection.send(new ClientboundTabListPacket(HEADER, footer));
        }
    }

    /**
     * Formats a buff duration in server ticks into a compact Hypixel-style countdown string.
     */
    public static String formatEffectDuration(long ticks) {
        long seconds = Math.max(1L, (ticks + 19L) / 20L);
        if (seconds < 60L) {
            return seconds + "s";
        }
        if (seconds < 3600L) {
            long mins = seconds / 60L;
            long remSec = seconds % 60L;
            return remSec == 0L ? mins + "m" : mins + "m " + remSec + "s";
        }
        if (seconds < 86_400L) {
            long hours = seconds / 3600L;
            long remMin = (seconds % 3600L) / 60L;
            return hours + "h " + remMin + "m";
        }
        long days = seconds / 86_400L;
        long remHours = (seconds % 86_400L) / 3600L;
        return days + "d " + remHours + "h";
    }

    /**
     * Builds the multi-section Hypixel SkyBlock-style Tab List footer: Active Effects,
     * Cookie Buff, Quick Commands, and bottom banner.
     */
    public static Component buildFooter(
            List<PlayerBuffManager.ActiveEffect> activeEffects,
            boolean sandboxMode,
            boolean freeHexMode
    ) {
        MutableComponent footer = Component.empty();

        // Section 1: Active Effects
        footer.append(Component.literal("Active Effects").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
        if (activeEffects == null || activeEffects.isEmpty()) {
            footer.append(Component.literal("\nNo effects active. Activate abilities or").withStyle(ChatFormatting.GRAY));
            footer.append(Component.literal("\nitems to buff yourself!").withStyle(ChatFormatting.GRAY));
        } else {
            int count = activeEffects.size();
            footer.append(Component.literal("\nYou have ").withStyle(ChatFormatting.GRAY));
            footer.append(Component.literal(Integer.toString(count)).withStyle(ChatFormatting.GOLD));
            footer.append(Component.literal(count == 1 ? " active effect." : " active effects.").withStyle(ChatFormatting.GRAY));
            int shown = Math.min(4, count);
            for (int i = 0; i < shown; i++) {
                PlayerBuffManager.ActiveEffect effect = activeEffects.get(i);
                footer.append(Component.literal("\n" + effect.displayName()).withStyle(ChatFormatting.LIGHT_PURPLE));
                footer.append(Component.literal(" " + formatEffectDuration(effect.remainingTicks())).withStyle(ChatFormatting.WHITE));
            }
            if (count > 4) {
                footer.append(Component.literal("\nand " + (count - 4) + " more...").withStyle(ChatFormatting.DARK_GRAY));
            }
        }

        // Section 2: Cookie Buff
        footer.append(Component.literal("\n\n"));
        footer.append(Component.literal("Cookie Buff").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
        if (sandboxMode) {
            footer.append(Component.literal("\nActive (Sandbox)").withStyle(ChatFormatting.WHITE));
        } else {
            footer.append(Component.literal("\nNot active!").withStyle(ChatFormatting.GRAY));
        }

        // Section 3: Quick Commands
        footer.append(Component.literal("\n\n"));
        footer.append(Component.literal("Menu: ").withStyle(ChatFormatting.GRAY));
        footer.append(Component.literal("/sb").withStyle(ChatFormatting.GREEN));
        footer.append(Component.literal("  |  Warps: ").withStyle(ChatFormatting.GRAY));
        footer.append(Component.literal("/warps").withStyle(ChatFormatting.YELLOW));
        footer.append(Component.literal("  |  Hex: ").withStyle(ChatFormatting.GRAY));
        footer.append(Component.literal("/hex").withStyle(ChatFormatting.LIGHT_PURPLE));
        if (freeHexMode) {
            footer.append(Component.literal(" (Free)").withStyle(ChatFormatting.DARK_GRAY));
        }
        footer.append(Component.literal("\nCatalog: ").withStyle(ChatFormatting.GRAY));
        footer.append(Component.literal("/centauri").withStyle(ChatFormatting.AQUA));
        footer.append(Component.literal("  |  Loadouts: ").withStyle(ChatFormatting.GRAY));
        footer.append(Component.literal("/loadout").withStyle(ChatFormatting.GOLD));
        footer.append(Component.literal("  |  Help: ").withStyle(ChatFormatting.GRAY));
        footer.append(Component.literal("/slayersim").withStyle(ChatFormatting.WHITE));

        // Section 4: Bottom Banner
        footer.append(Component.literal("\n\n"));
        footer.append(Component.literal("Slayers, Loadouts & MORE! ").withStyle(ChatFormatting.GREEN));
        footer.append(Component.literal("SLAYERSIM.LOCAL").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));

        return footer;
    }

    private static Component[] buildCells(ServerPlayer player) {
        Component[] cells = new Component[TOTAL_SLOTS];
        for (int i = 0; i < TOTAL_SLOTS; i++) {
            cells[i] = Component.empty();
        }

        SkyblockProfile profile = ProfileManager.getProfile(player);
        StatBlock stats = StatPipeline.getStats(player);
        PlayerVitals.State vitals = PlayerVitals.getOrCreate(player, stats);

        IslandId island = IslandId.fromDimension(player.level().dimension());
        String islandName = island != null ? island.getDisplayName() : "Overworld";
        String subArea = IslandRegistry.getDisplayLocation(island, player.getX(), player.getY(), player.getZ());

        // Column 0: Area & Warps
        cells[slotIndex(0, 0)] = title("Area: " + islandName);
        cells[slotIndex(0, 1)] = entry("Zone", subArea, ChatFormatting.AQUA);
        cells[slotIndex(0, 2)] = entry("Mode", profile.isSandboxMode() ? "Sandbox" : "Standard", ChatFormatting.GREEN);
        cells[slotIndex(0, 3)] = entry("Players", Integer.toString(player.level().players().size()), ChatFormatting.WHITE);
        cells[slotIndex(0, 5)] = title("Quick Warps");
        cells[slotIndex(0, 6)] = Component.literal(" /hub, /is, /end, /sepulture").withStyle(ChatFormatting.GRAY);
        cells[slotIndex(0, 7)] = Component.literal(" /crimson, /smoldering").withStyle(ChatFormatting.GRAY);

        // Column 1: Combat Stats
        cells[slotIndex(1, 0)] = title("Player Stats");
        cells[slotIndex(1, 1)] = statLine(SkyblockIcons.HEALTH, "Health", String.format(Locale.ROOT, "%,.0f/%,.0f", vitals.getCurrentHealth(), stats.get(Stat.HEALTH)), ChatFormatting.RED);
        cells[slotIndex(1, 2)] = statLine(SkyblockIcons.DEFENSE, "Defense", String.format(Locale.ROOT, "%,.0f", stats.get(Stat.DEFENSE)), ChatFormatting.GREEN);
        cells[slotIndex(1, 3)] = statLine(SkyblockIcons.TRUE_DEFENSE, "True Def", String.format(Locale.ROOT, "%,.0f", stats.get(Stat.TRUE_DEFENSE)), ChatFormatting.WHITE);
        cells[slotIndex(1, 4)] = statLine(SkyblockIcons.STRENGTH, "Strength", String.format(Locale.ROOT, "%,.0f", stats.get(Stat.STRENGTH)), ChatFormatting.RED);
        cells[slotIndex(1, 5)] = statLine(SkyblockIcons.CRIT_CHANCE, "Crit Chance", String.format(Locale.ROOT, "%.0f%%", stats.get(Stat.CRIT_CHANCE)), ChatFormatting.BLUE);
        cells[slotIndex(1, 6)] = statLine(SkyblockIcons.CRIT_DAMAGE, "Crit Damage", String.format(Locale.ROOT, "%,.0f%%", stats.get(Stat.CRIT_DAMAGE)), ChatFormatting.BLUE);
        cells[slotIndex(1, 7)] = statLine(SkyblockIcons.ATTACK_SPEED, "Atk Speed", String.format(Locale.ROOT, "%.0f%%", stats.get(Stat.BONUS_ATTACK_SPEED)), ChatFormatting.YELLOW);
        cells[slotIndex(1, 8)] = statLine(SkyblockIcons.FEROCITY, "Ferocity", String.format(Locale.ROOT, "%.0f", stats.get(Stat.FEROCITY)), ChatFormatting.RED);
        cells[slotIndex(1, 9)] = statLine(SkyblockIcons.INTELLIGENCE, "Intelligence", String.format(Locale.ROOT, "%,.0f", stats.get(Stat.INTELLIGENCE)), ChatFormatting.AQUA);
        cells[slotIndex(1, 10)] = statLine(SkyblockIcons.ABILITY_DAMAGE, "Ability Dmg", String.format(Locale.ROOT, "%.1f%%", stats.get(Stat.ABILITY_DAMAGE)), ChatFormatting.RED);
        cells[slotIndex(1, 11)] = statLine(SkyblockIcons.SPEED, "Speed", String.format(Locale.ROOT, "%.0f", stats.get(Stat.SPEED)), ChatFormatting.WHITE);
        cells[slotIndex(1, 12)] = statLine(SkyblockIcons.VITALITY, "Vitality", String.format(Locale.ROOT, "%.0f", stats.get(Stat.VITALITY)), ChatFormatting.DARK_RED);
        cells[slotIndex(1, 13)] = statLine(SkyblockIcons.HEALTH_REGEN, "Health Regen", String.format(Locale.ROOT, "%.0f", stats.get(Stat.HEALTH_REGEN)), ChatFormatting.RED);
        cells[slotIndex(1, 14)] = statLine(SkyblockIcons.MAGIC_FIND, "Magic Find", String.format(Locale.ROOT, "%.0f", stats.get(Stat.MAGIC_FIND)), ChatFormatting.AQUA);
        cells[slotIndex(1, 15)] = statLine(SkyblockIcons.WISDOM, "Combat Wis", String.format(Locale.ROOT, "%.0f", stats.get(Stat.COMBAT_WISDOM)), ChatFormatting.DARK_AQUA);

        // Column 2: Skills & Slayers
        int combatLevel = CombatXpManager.getLevelForXp(profile.getCombatXp());
        cells[slotIndex(2, 0)] = title("Skills & Slayers");
        cells[slotIndex(2, 1)] = Component.literal(" " + SkyblockIcons.COMBAT_SKILL + " Combat: ")
                .withStyle(ChatFormatting.GRAY)
                .append(Component.literal("Lv " + combatLevel).withStyle(ChatFormatting.YELLOW));
        cells[slotIndex(2, 2)] = entry("Combat XP", String.format(Locale.ROOT, "%,.0f", profile.getCombatXp()), ChatFormatting.AQUA);
        cells[slotIndex(2, 4)] = Component.literal(" " + SkyblockIcons.SLAYER_SKILL + " Enderman Slayer: ")
                .withStyle(ChatFormatting.GRAY)
                .append(Component.literal("Lv " + profile.getSlayerLevel(SlayerType.ENDERMAN)).withStyle(ChatFormatting.DARK_PURPLE));
        cells[slotIndex(2, 5)] = entry("XP", String.format(Locale.ROOT, "%,d", profile.getSlayerXp(SlayerType.ENDERMAN)), ChatFormatting.LIGHT_PURPLE);
        cells[slotIndex(2, 7)] = Component.literal(" " + SkyblockIcons.SLAYER_SKILL + " Blaze Slayer: ")
                .withStyle(ChatFormatting.GRAY)
                .append(Component.literal("Lv " + profile.getSlayerLevel(SlayerType.BLAZE)).withStyle(ChatFormatting.GOLD));
        cells[slotIndex(2, 8)] = entry("XP", String.format(Locale.ROOT, "%,d", profile.getSlayerXp(SlayerType.BLAZE)), ChatFormatting.YELLOW);

        // Column 3: Profile & Loadout
        cells[slotIndex(3, 0)] = title("Profile & Loadout");
        cells[slotIndex(3, 1)] = entry("Purse", String.format(Locale.ROOT, "%,.0f", profile.getPurse()), ChatFormatting.GOLD);
        cells[slotIndex(3, 2)] = entry("Soulflow", String.format(Locale.ROOT, "%,d", profile.getSoulflow()), ChatFormatting.DARK_AQUA);
        int mp = MagicalPower.computeEffectiveMp(profile.getAccessoryBag());
        String mpText = String.format(Locale.ROOT, "%,d MP", mp);
        String stoneName = PowerStone.fromId(profile.getAccessoryBag().getSelectedPowerStone()).getDisplayName();
        cells[slotIndex(3, 3)] = entry("Magical Power", mpText, ChatFormatting.GOLD);
        cells[slotIndex(3, 4)] = entry("Power Stone", stoneName, ChatFormatting.YELLOW);

        String petText = profile.getPetStorage().getActivePet()
                .map(p -> p.petTypeId() + " (" + p.rarity() + ")")
                .orElse("None");
        cells[slotIndex(3, 5)] = entry("Active Pet", petText, ChatFormatting.GREEN);

        ItemDef held = ItemRegistry.resolve(player.getItemInHand(InteractionHand.MAIN_HAND));
        String heldName = held != null ? held.item().getDisplayName() : "Vanilla/Empty";
        cells[slotIndex(3, 7)] = entry("Held", heldName, ChatFormatting.AQUA);
        cells[slotIndex(3, 8)] = entry("Verbose", profile.isVerboseCombat() ? "ON" : "OFF",
                profile.isVerboseCombat() ? ChatFormatting.GREEN : ChatFormatting.RED);

        return cells;
    }

    private static Component title(String text) {
        return Component.literal(" " + text).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD);
    }

    private static Component entry(String label, String value, ChatFormatting color) {
        return Component.literal(" " + label + ": ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(value).withStyle(color));
    }

    private static Component statLine(String icon, String label, String value, ChatFormatting color) {
        return Component.literal(" " + icon + " ").withStyle(color)
                .append(Component.literal(label + ": ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(value).withStyle(color));
    }

    public static void removePlayer(ServerPlayer player) {
        SENT_CELLS.remove(player.getUUID());
        SENT_FOOTERS.remove(player.getUUID());
        player.connection.send(new ClientboundPlayerInfoRemovePacket(SLOT_UUID_LIST));
    }

    public static void clearAll() {
        SENT_CELLS.clear();
        SENT_FOOTERS.clear();
    }
}
