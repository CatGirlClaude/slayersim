package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.collection.CollectionDef;
import catgirlclaude.slayersim.collection.CollectionRegistry;
import catgirlclaude.slayersim.crafting.RecipeRegistry;
import catgirlclaude.slayersim.crafting.SkyblockRecipe;
import catgirlclaude.slayersim.data.EquipmentStorage;
import catgirlclaude.slayersim.data.PlayerProfiles;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.ProfileMode;
import catgirlclaude.slayersim.data.ProfileSwitchService;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.Enchant;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * 1:1 Hypixel SkyBlock Profile Management menus ({@code reference/guis/heart of the mountain/116_profile_management.md},
 * {@code 118_profile_lime.md}), supporting up to 5 profile slots, Classic/Ironman creation, switching, and deletion.
 */
public final class ProfileManagementGui {

    public static final int[] PROFILE_GUI_SLOTS = {11, 12, 13, 14, 15};
    public static final int SLOT_BACK = 30;
    public static final int SLOT_CLOSE = 31;

    private ProfileManagementGui() {
    }

    public static void open(ServerPlayer player) {
        PlayerProfiles accounts = ProfileManager.getAccounts(player);
        int activeSlot = accounts.getActiveSlot();
        long nowMillis = System.currentTimeMillis();

        ServerGui gui = new ServerGui(4, Component.literal("Profile Management"));

        for (int i = 0; i < PlayerProfiles.MAX_SLOTS; i++) {
            final int profileSlot = i;
            int guiSlot = PROFILE_GUI_SLOTS[i];
            SkyblockProfile profile = accounts.getProfileAt(profileSlot);

            if (profile == null) {
                gui.setSlot(guiSlot, MenuIcons.button(
                        Items.OAK_BUTTON,
                        "Empty profile slot",
                        ChatFormatting.YELLOW,
                        List.of(
                                MenuIcons.plain("Available", ChatFormatting.DARK_GRAY),
                                Component.empty(),
                                MenuIcons.plain("Use this slot if you want to", ChatFormatting.GRAY),
                                MenuIcons.plain("start a new SkyBlock", ChatFormatting.GRAY),
                                MenuIcons.plain("adventure.", ChatFormatting.GRAY),
                                Component.empty(),
                                MenuIcons.plain("Click to create!", ChatFormatting.YELLOW)
                        )
                ), (p, s, action) -> {
                    MenuIcons.playClickSound(p);
                    openCreateProfile(p, profileSlot);
                });
                continue;
            }

            boolean selected = profileSlot == activeSlot;
            List<ItemStack> wornArmor = selected
                    ? collectLiveWornArmor(player)
                    : profile.getInventorySnapshot().getNonEmptyArmor();

            Item iconItem = selected
                    ? Items.EMERALD_BLOCK
                    : (profile.getProfileMode() == ProfileMode.IRONMAN ? Items.IRON_CHESTPLATE : Items.GRASS_BLOCK);

            Component title = buildProfileTitle(profile);
            List<Component> lore = buildProfileSlotLore(profile, selected, wornArmor, nowMillis);

            gui.setSlot(guiSlot, MenuIcons.button(iconItem, title, lore), (p, s, action) -> {
                if (selected) {
                    MenuIcons.playClickSound(p);
                    p.sendSystemMessage(MenuIcons.plain("You are already playing on this profile!", ChatFormatting.GREEN));
                } else {
                    MenuIcons.playClickSound(p);
                    openProfileOptions(p, profileSlot);
                }
            });
        }

        MenuIcons.addNavigationRow(gui, 3, "SkyBlock Menu", SkyblockMenuGui::open);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openProfileOptions(ServerPlayer player, int profileSlot) {
        PlayerProfiles accounts = ProfileManager.getAccounts(player);
        SkyblockProfile target = accounts.getProfileAt(profileSlot);
        if (target == null) {
            open(player);
            return;
        }
        if (profileSlot == accounts.getActiveSlot()) {
            open(player);
            return;
        }

        SkyblockProfile active = accounts.getActiveProfile();
        ServerGui gui = new ServerGui(4, Component.literal("Profile: " + target.getProfileName()));

        Item switchIcon = target.getProfileMode() == ProfileMode.IRONMAN
                ? Items.IRON_CHESTPLATE
                : Items.GRASS_BLOCK;
        gui.setSlot(11, MenuIcons.button(
                switchIcon,
                "Switch to Profile",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Teleports you to your island on", ChatFormatting.GRAY),
                        MenuIcons.plain("another profile and loads your", ChatFormatting.GRAY),
                        MenuIcons.plain("inventory, skills, collections and", ChatFormatting.GRAY),
                        MenuIcons.plain("more...", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Current", active.getProfileName(), ChatFormatting.YELLOW),
                        MenuIcons.kv("Switching to", target.getProfileName(), ChatFormatting.GREEN),
                        Component.empty(),
                        MenuIcons.plain("Click to select profile!", ChatFormatting.YELLOW)
                )
        ), (p, s, action) -> ProfileSwitchService.switchProfile(p, profileSlot));

        gui.setSlot(15, MenuIcons.button(
                Items.STAINED_GLASS.red(),
                "Delete Profile",
                ChatFormatting.RED,
                List.of(
                        MenuIcons.plain("Clear this profile slot by", ChatFormatting.GRAY),
                        MenuIcons.plain("deleting this profile forever.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Warning!", ChatFormatting.RED),
                        MenuIcons.plain("You cannot revert this action!", ChatFormatting.WHITE),
                        Component.empty(),
                        MenuIcons.plain("Click to continue!", ChatFormatting.YELLOW)
                )
        ), (p, s, action) -> {
            MenuIcons.playClickSound(p);
            openDeleteConfirmation(p, profileSlot);
        });

        gui.setSlot(31, MenuIcons.backButton("Profile Management"), (p, s, action) -> {
            MenuIcons.playClickSound(p);
            open(p);
        });

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openDeleteConfirmation(ServerPlayer player, int profileSlot) {
        PlayerProfiles accounts = ProfileManager.getAccounts(player);
        SkyblockProfile target = accounts.getProfileAt(profileSlot);
        if (target == null || profileSlot == accounts.getActiveSlot() || accounts.getProfileCount() <= 1) {
            MenuIcons.playErrorSound(player);
            open(player);
            return;
        }

        ServerGui gui = new ServerGui(3, Component.literal("Delete Profile: " + target.getProfileName()));

        gui.setSlot(11, MenuIcons.button(
                Items.STAINED_GLASS.green(),
                "Confirm Delete",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Permanently delete ", ChatFormatting.GRAY),
                                MenuIcons.text(target.getFormattedDisplayName(), ChatFormatting.YELLOW),
                                MenuIcons.text("?", ChatFormatting.GRAY)
                        ),
                        Component.empty(),
                        MenuIcons.plain("All items, skills, slayers, pets,", ChatFormatting.GRAY),
                        MenuIcons.plain("and progression on this profile", ChatFormatting.GRAY),
                        MenuIcons.plain("will be lost forever.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to confirm!", ChatFormatting.RED)
                )
        ), (p, s, action) -> {
            if (ProfileSwitchService.deleteProfile(p, profileSlot)) {
                open(p);
            } else {
                p.closeContainer();
            }
        });

        gui.setSlot(15, MenuIcons.button(
                Items.STAINED_GLASS.red(),
                "Cancel",
                ChatFormatting.RED,
                List.of(
                        MenuIcons.plain("Go back without deleting this", ChatFormatting.GRAY),
                        MenuIcons.plain("profile.", ChatFormatting.GRAY)
                )
        ), (p, s, action) -> {
            MenuIcons.playClickSound(p);
            openProfileOptions(p, profileSlot);
        });

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openCreateProfile(ServerPlayer player, int profileSlot) {
        PlayerProfiles accounts = ProfileManager.getAccounts(player);
        if (profileSlot < 0 || profileSlot >= PlayerProfiles.MAX_SLOTS || accounts.isSlotOccupied(profileSlot)) {
            MenuIcons.playErrorSound(player);
            open(player);
            return;
        }

        ServerGui gui = new ServerGui(4, Component.literal("Create a new profile"));

        gui.setSlot(11, MenuIcons.button(
                Items.GRASS_BLOCK,
                "Classic",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Standard SlayerSim sandbox", ChatFormatting.GRAY),
                        MenuIcons.plain("experience.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain(SkyblockIcons.CHECK + " Sandbox Mode enabled", ChatFormatting.GREEN),
                        MenuIcons.plain(SkyblockIcons.CHECK + " Free-Hex Mode enabled", ChatFormatting.GREEN),
                        MenuIcons.plain(SkyblockIcons.CHECK + " Random fruit profile name", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to create!", ChatFormatting.YELLOW)
                )
        ), (p, s, action) -> ProfileSwitchService.createAndSwitchProfile(p, profileSlot, ProfileMode.CLASSIC));

        gui.setSlot(15, MenuIcons.button(
                Items.IRON_CHESTPLATE,
                MenuIcons.line(
                        MenuIcons.text(SkyblockIcons.IRONMAN + " ", ChatFormatting.GRAY),
                        MenuIcons.text("Ironman", ChatFormatting.GRAY)
                ),
                List.of(
                        MenuIcons.plain("A self-sufficient progression", ChatFormatting.GRAY),
                        MenuIcons.plain("challenge without sandbox", ChatFormatting.GRAY),
                        MenuIcons.plain("shortcuts.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain(SkyblockIcons.CROSS + " Sandbox Mode disabled", ChatFormatting.RED),
                        MenuIcons.plain(SkyblockIcons.CROSS + " Free-Hex Mode disabled", ChatFormatting.RED),
                        MenuIcons.plain(SkyblockIcons.CHECK + " Random fruit profile name", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to create!", ChatFormatting.YELLOW)
                )
        ), (p, s, action) -> ProfileSwitchService.createAndSwitchProfile(p, profileSlot, ProfileMode.IRONMAN));

        gui.setSlot(31, MenuIcons.backButton("Profile Management"), (p, s, action) -> {
            MenuIcons.playClickSound(p);
            open(p);
        });

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static Component buildProfileTitle(SkyblockProfile profile) {
        if (profile.getProfileMode() == ProfileMode.IRONMAN) {
            return MenuIcons.line(
                    MenuIcons.text(SkyblockIcons.IRONMAN + " Ironman ", ChatFormatting.GRAY),
                    MenuIcons.text("Profile: ", ChatFormatting.YELLOW),
                    MenuIcons.text(profile.getProfileName(), ChatFormatting.GREEN)
            );
        }
        return MenuIcons.line(
                MenuIcons.text("Profile: ", ChatFormatting.YELLOW),
                MenuIcons.text(profile.getProfileName(), ChatFormatting.GREEN)
        );
    }

    public static List<Component> buildProfileSlotLore(
            SkyblockProfile profile,
            boolean selected,
            List<ItemStack> wornArmor,
            long nowMillis
    ) {
        List<Component> lore = new ArrayList<>();
        lore.add(MenuIcons.plain(selected ? "Selected slot" : "Slot in use", ChatFormatting.DARK_GRAY));
        lore.add(Component.empty());

        // Non-zero skills sorted descending by level
        record SkillEntry(SkillType type, int level) {
        }
        List<SkillEntry> nonZeroSkills = new ArrayList<>();
        for (SkillType skill : SkillType.values()) {
            int level = profile.getSkillLevel(skill);
            if (level > 0) {
                nonZeroSkills.add(new SkillEntry(skill, level));
            }
        }
        nonZeroSkills.sort(Comparator.comparingInt(SkillEntry::level).reversed()
                .thenComparingInt(e -> e.type().ordinal()));
        if (!nonZeroSkills.isEmpty()) {
            for (SkillEntry entry : nonZeroSkills) {
                lore.add(MenuIcons.line(
                        MenuIcons.text(entry.type().getDisplayName() + ": ", ChatFormatting.GRAY),
                        MenuIcons.text("Level " + Enchant.toRoman(entry.level()), ChatFormatting.YELLOW)
                ));
            }
            lore.add(Component.empty());
        }

        // Collection Unlocked
        CollectionRegistry.loadDefaults();
        List<CollectionDef> regularCollections = CollectionRegistry.allRegular();
        int unlockedCollections = 0;
        for (CollectionDef def : regularCollections) {
            if (profile.getCollectionAmount(def.id()) > 0L) {
                unlockedCollections++;
            }
        }
        double collectionsPct = regularCollections.isEmpty()
                ? 0.0
                : (unlockedCollections * 100.0) / regularCollections.size();
        lore.add(MenuIcons.line(
                MenuIcons.text("Collection Unlocked: ", ChatFormatting.GRAY),
                MenuIcons.text(formatPercent(collectionsPct) + "%", ChatFormatting.YELLOW)
        ));
        lore.add(MenuIcons.skyblockBar(collectionsPct, 25, ChatFormatting.DARK_GREEN, ChatFormatting.WHITE,
                MenuIcons.line(
                        MenuIcons.text(String.valueOf(unlockedCollections), ChatFormatting.YELLOW),
                        MenuIcons.text("/", ChatFormatting.GOLD),
                        MenuIcons.text(String.valueOf(regularCollections.size()), ChatFormatting.YELLOW)
                )));

        // Recipe Book Unlocked
        RecipeRegistry.loadDefaults();
        Collection<SkyblockRecipe> allRecipes = RecipeRegistry.all();
        int unlockedRecipes = 0;
        for (SkyblockRecipe recipe : allRecipes) {
            if (recipe.isUnlocked(profile)) {
                unlockedRecipes++;
            }
        }
        double recipesPct = allRecipes.isEmpty() ? 0.0 : (unlockedRecipes * 100.0) / allRecipes.size();
        lore.add(MenuIcons.line(
                MenuIcons.text("Recipe Book Unlocked: ", ChatFormatting.GRAY),
                MenuIcons.text(formatPercent(recipesPct) + "%", ChatFormatting.YELLOW)
        ));
        lore.add(MenuIcons.skyblockBar(recipesPct, 25, ChatFormatting.DARK_GREEN, ChatFormatting.WHITE,
                MenuIcons.line(
                        MenuIcons.text(String.valueOf(unlockedRecipes), ChatFormatting.YELLOW),
                        MenuIcons.text("/", ChatFormatting.GOLD),
                        MenuIcons.text(MenuIcons.formatCompactNumber(allRecipes.size()), ChatFormatting.YELLOW)
                )));
        lore.add(Component.empty());

        // Worn armor preview (HEAD -> CHEST -> LEGS -> FEET)
        if (wornArmor != null && !wornArmor.isEmpty()) {
            boolean anyAdded = false;
            for (ItemStack piece : wornArmor) {
                if (piece != null && !piece.isEmpty()) {
                    lore.add(piece.getHoverName());
                    anyAdded = true;
                }
            }
            if (anyAdded) {
                lore.add(Component.empty());
            }
        }

        // Purse & Age
        lore.add(MenuIcons.line(
                MenuIcons.text("Purse Coins: ", ChatFormatting.GRAY),
                MenuIcons.text(formatPurse(profile.getPurse()), ChatFormatting.GOLD)
        ));
        long ageMillis = Math.max(0L, nowMillis - profile.getCreatedAtMillis());
        lore.add(MenuIcons.line(
                MenuIcons.text("Age: ", ChatFormatting.GRAY),
                MenuIcons.text(formatProfileAge(ageMillis), ageColor(ageMillis))
        ));

        if (profile.getProfileMode() == ProfileMode.IRONMAN) {
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("You cannot trade with players", ChatFormatting.GOLD));
            lore.add(MenuIcons.plain("outside of this profile in any way.", ChatFormatting.GOLD));
        }

        lore.add(Component.empty());
        if (selected) {
            lore.add(MenuIcons.plain("You are playing on this profile!", ChatFormatting.GREEN));
        } else {
            lore.add(MenuIcons.plain("Click to manage!", ChatFormatting.YELLOW));
        }
        return lore;
    }

    public static String formatProfileAge(long ageMillis) {
        long clamped = Math.max(0L, ageMillis);
        long totalSeconds = clamped / 1000L;
        if (totalSeconds < 60L) {
            return "Just now";
        }
        long totalMinutes = totalSeconds / 60L;
        if (totalMinutes < 60L) {
            return totalMinutes == 1L ? "1 minute" : totalMinutes + " minutes";
        }
        long totalHours = totalMinutes / 60L;
        if (totalHours < 24L) {
            long remMinutes = totalMinutes % 60L;
            if (remMinutes == 0L) {
                return plural(totalHours, "hour");
            }
            return plural(totalHours, "hour") + ", " + plural(remMinutes, "minute");
        }
        long totalDays = totalHours / 24L;
        if (totalDays < 30L) {
            long remHours = totalHours % 24L;
            if (remHours == 0L) {
                return plural(totalDays, "day");
            }
            return plural(totalDays, "day") + ", " + plural(remHours, "hour");
        }
        if (totalDays < 365L) {
            long months = totalDays / 30L;
            long remDays = totalDays % 30L;
            if (remDays == 0L) {
                return plural(months, "month");
            }
            return plural(months, "month") + ", " + plural(remDays, "day");
        }
        long years = totalDays / 365L;
        long remMonths = (totalDays % 365L) / 30L;
        if (remMonths == 0L) {
            return plural(years, "year");
        }
        return plural(years, "year") + ", " + plural(remMonths, "month");
    }

    public static ChatFormatting ageColor(long ageMillis) {
        long totalDays = Math.max(0L, ageMillis) / (1000L * 60L * 60L * 24L);
        if (totalDays < 1L) {
            return ChatFormatting.AQUA;
        }
        if (totalDays < 30L) {
            return ChatFormatting.BLUE;
        }
        if (totalDays < 365L) {
            return ChatFormatting.DARK_GREEN;
        }
        return ChatFormatting.DARK_PURPLE;
    }

    public static String formatPercent(double pct) {
        double rounded1 = Math.rint(Math.max(0.0, pct) * 10.0) / 10.0;
        if (Math.abs(rounded1 - Math.rint(rounded1)) < 1e-6) {
            return String.format(Locale.ROOT, "%.0f", rounded1);
        }
        return String.format(Locale.ROOT, "%.1f", rounded1);
    }

    public static String formatPurse(double purse) {
        double safe = Math.max(0.0, purse);
        double rounded1 = Math.rint(safe * 10.0) / 10.0;
        if (Math.abs(rounded1 - Math.rint(rounded1)) < 1e-6) {
            return String.format(Locale.ROOT, "%,.0f", rounded1);
        }
        return String.format(Locale.ROOT, "%,.1f", rounded1);
    }

    private static String plural(long value, String unit) {
        return value == 1L ? "1 " + unit : value + " " + unit + "s";
    }

    private static List<ItemStack> collectLiveWornArmor(ServerPlayer player) {
        List<ItemStack> armor = new ArrayList<>(EquipmentStorage.ARMOR_PIECES);
        for (int i = 0; i < EquipmentStorage.ARMOR_PIECES; i++) {
            ItemStack worn = player.getItemBySlot(EquipmentStorage.ARMOR_SLOTS[i]);
            if (worn != null && !worn.isEmpty()) {
                armor.add(worn.copy());
            }
        }
        return armor;
    }
}
