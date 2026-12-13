package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.DungeonFloor;
import catgirlclaude.slayersim.stats.SkillLevelUpNotifier;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Locale;

/**
 * Alpha Centauri "Skills" category GUI: overview of all 13 skills plus a per-skill
 * editor for setting levels, adding/resetting XP, or maxing individual skills.
 */
public final class CentauriSkillsGui {

    private static final int[] SKILL_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24
    };

    private CentauriSkillsGui() {
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        double avg = SkillsGui.computeSkillAverage(profile);

        ServerGui gui = new ServerGui(6, Component.literal("Centauri - Skills"));

        gui.setSlot(4, MenuIcons.button(
                Items.DIAMOND_SWORD,
                "Skills Manager",
                ChatFormatting.AQUA,
                List.of(
                        MenuIcons.kv("Skill Average", String.format(Locale.ROOT, "%.1f", avg), ChatFormatting.GOLD),
                        Component.empty(),
                        MenuIcons.plain("Left-Click: Edit skill level & XP", ChatFormatting.YELLOW),
                        MenuIcons.plain("Right-Click: Max specific skill", ChatFormatting.GOLD),
                        MenuIcons.plain("Shift-Right: Reset skill to 0", ChatFormatting.RED)
                )
        ));

        SkillType[] skills = SkillType.values();
        for (int i = 0; i < skills.length && i < SKILL_SLOTS.length; i++) {
            SkillType skill = skills[i];
            int level = profile.getSkillLevel(skill);
            double xp = profile.getSkillXp(skill);
            boolean maxed = level >= skill.getMaxLevel();

            List<Component> lore = List.of(
                    MenuIcons.kv("Level", level + "/" + skill.getMaxLevel(), maxed ? ChatFormatting.GOLD : ChatFormatting.AQUA),
                    MenuIcons.kv("Total XP", String.format(Locale.ROOT, "%,.0f", xp), ChatFormatting.YELLOW),
                    Component.empty(),
                    MenuIcons.plain("Left-Click: Open skill editor", ChatFormatting.YELLOW),
                    MenuIcons.plain("Right-Click: Max to Lv " + skill.getMaxLevel(), ChatFormatting.GOLD),
                    MenuIcons.plain("Shift-Right: Reset to 0", ChatFormatting.RED)
            );

            gui.setSlot(SKILL_SLOTS[i], iconForSkill(skill, skill.getDisplayName() + " " + level, lore, maxed), (p, s, action) -> {
                if (action == ServerGui.ClickAction.RIGHT) {
                    applyTargetSkillLevel(p, profile, skill, skill.getMaxLevel());
                    open(p);
                } else if (action == ServerGui.ClickAction.SHIFT_RIGHT) {
                    applyTargetSkillLevel(p, profile, skill, 0);
                    open(p);
                } else {
                    MenuIcons.playClickSound(p);
                    openSkillDetail(p, skill);
                }
            });
        }

        gui.setSlot(46, MenuIcons.button(
                Items.NETHER_STAR,
                "Max All Skills",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.plain("Sets every skill to its maximum", ChatFormatting.GRAY),
                        MenuIcons.plain("level immediately.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to max all!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            for (SkillType skill : SkillType.values()) {
                applyTargetSkillLevel(p, profile, skill, skill.getMaxLevel());
            }
            open(p);
        });

        gui.setSlot(52, MenuIcons.button(
                Items.REDSTONE_BLOCK,
                "Reset All Skills",
                ChatFormatting.RED,
                List.of(
                        MenuIcons.plain("Resets all skill XP and levels", ChatFormatting.GRAY),
                        MenuIcons.plain("back to 0.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to reset all!", ChatFormatting.RED)
                )
        ), (p, s, a) -> {
            for (SkillType skill : SkillType.values()) {
                profile.setSkillXp(skill, 0.0);
            }
            StatPipeline.invalidate(p.getUUID());
            playFeedback(p, 0.7f);
            open(p);
        });

        MenuIcons.addNavigationRow(gui, 5, "Centauri", CentauriGui::open);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openSkillDetail(ServerPlayer player, SkillType skill) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        int level = profile.getSkillLevel(skill);
        double xp = profile.getSkillXp(skill);
        boolean maxed = level >= skill.getMaxLevel();

        ServerGui gui = new ServerGui(6, Component.literal("Centauri - " + skill.getDisplayName()));

        Component nextReq = maxed
                ? MenuIcons.plain("MAX LEVEL REACHED", ChatFormatting.GOLD)
                : MenuIcons.kv("Next Level XP", String.format(Locale.ROOT, "%,.0f", skill.getXpForLevel(level + 1)), ChatFormatting.GREEN);

        gui.setSlot(4, iconForSkill(
                skill,
                skill.getDisplayName() + " (Lv " + level + "/" + skill.getMaxLevel() + ")",
                List.of(
                        MenuIcons.kv("Current Level", level + "/" + skill.getMaxLevel(), ChatFormatting.AQUA),
                        MenuIcons.kv("Current XP", String.format(Locale.ROOT, "%,.0f", xp), ChatFormatting.YELLOW),
                        nextReq
                ),
                maxed
        ));

        // Row 1: Relative level adjustments
        setLevelDeltaButton(gui, profile, skill, 10, -10, Items.STAINED_GLASS.red(), ChatFormatting.RED);
        setLevelDeltaButton(gui, profile, skill, 11, -5, Items.STAINED_GLASS.orange(), ChatFormatting.GOLD);
        setLevelDeltaButton(gui, profile, skill, 12, -1, Items.STAINED_GLASS.yellow(), ChatFormatting.YELLOW);
        setLevelDeltaButton(gui, profile, skill, 14, 1, Items.STAINED_GLASS.lime(), ChatFormatting.GREEN);
        setLevelDeltaButton(gui, profile, skill, 15, 5, Items.STAINED_GLASS.green(), ChatFormatting.DARK_GREEN);
        setLevelDeltaButton(gui, profile, skill, 16, 10, Items.EMERALD_BLOCK, ChatFormatting.AQUA);

        // Row 2: Direct level presets
        setLevelPresetButton(gui, profile, skill, 19, 0, "Reset to Level 0", Items.COAL_BLOCK, ChatFormatting.RED);
        int midLevel = skill.getMaxLevel() >= 50 ? 25 : 10;
        setLevelPresetButton(gui, profile, skill, 21, midLevel, "Set Level " + midLevel, Items.IRON_INGOT, ChatFormatting.YELLOW);
        if (skill.getMaxLevel() > 50) {
            setLevelPresetButton(gui, profile, skill, 23, 50, "Set Level 50", Items.GOLD_INGOT, ChatFormatting.AQUA);
        }
        setLevelPresetButton(gui, profile, skill, 25, skill.getMaxLevel(),
                "Max Level (" + skill.getMaxLevel() + ")", Items.NETHER_STAR, ChatFormatting.GOLD);

        // Row 3: XP additions
        setXpAddButton(gui, profile, skill, 28, 1_000.0, "+1,000 XP");
        setXpAddButton(gui, profile, skill, 30, 50_000.0, "+50,000 XP");
        setXpAddButton(gui, profile, skill, 32, 1_000_000.0, "+1,000,000 XP");
        setXpAddButton(gui, profile, skill, 34, 10_000_000.0, "+10,000,000 XP");

        // Row 4: Dungeon completions shortcut (for Dungeoneering) & Command hint for arbitrary exact XP / Level
        if (skill == SkillType.DUNGEONEERING) {
            gui.setSlot(38, MenuIcons.texturedHead(
                    MenuIcons.TEX_DUNGEONEERING,
                    "Catacombs Completions",
                    ChatFormatting.RED,
                    List.of(
                            MenuIcons.plain("Toggle Catacombs & Master Mode", ChatFormatting.GRAY),
                            MenuIcons.plain("floor completions for gear requirements.", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.kv("Completed Floors", profile.getCompletedDungeonFloors().size() + "/" + DungeonFloor.values().length, ChatFormatting.AQUA),
                            Component.empty(),
                            MenuIcons.plain("Click to manage!", ChatFormatting.YELLOW)
                    )
            ), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                openDungeonCompletions(p);
            });
        }

        gui.setSlot(40, MenuIcons.button(
                Items.OAK_SIGN,
                "Exact Level or XP Command",
                ChatFormatting.YELLOW,
                List.of(
                        MenuIcons.plain("Need a specific level or XP amount?", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("/slayersim skill " + skill.getId() + " setlevel <lvl>", ChatFormatting.AQUA),
                        MenuIcons.plain("/slayersim skill " + skill.getId() + " setxp <xp>", ChatFormatting.AQUA)
                )
        ));

        MenuIcons.addNavigationRow(gui, 5, "Skills Manager", CentauriSkillsGui::open);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openDungeonCompletions(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        ServerGui gui = new ServerGui(6, Component.literal("Centauri - Catacombs Floors"));

        gui.setSlot(4, MenuIcons.texturedHead(
                MenuIcons.TEX_DUNGEONEERING,
                "Catacombs Completions",
                ChatFormatting.RED,
                List.of(
                        MenuIcons.plain("Toggle individual floor completions", ChatFormatting.GRAY),
                        MenuIcons.plain("or complete all up to a floor.", ChatFormatting.GRAY)
                )
        ));

        int[] floorSlots = {
                10, 11, 12, 13, 14, 15, 16, 19,
                21, 22, 23
        };
        DungeonFloor[] floors = DungeonFloor.values();
        for (int i = 0; i < floors.length && i < floorSlots.length; i++) {
            DungeonFloor floor = floors[i];
            boolean completed = profile.hasCompletedDungeonFloor(floor);
            gui.setSlot(floorSlots[i], MenuIcons.button(
                    completed ? Items.STAINED_GLASS.lime() : Items.STAINED_GLASS.red(),
                    MenuIcons.text(floor.getDisplayName() + " (" + floor.getCode() + ")",
                            completed ? ChatFormatting.GREEN : ChatFormatting.RED),
                    List.of(
                            MenuIcons.kv("Status", completed ? "Completed" : "Incomplete",
                                    completed ? ChatFormatting.GREEN : ChatFormatting.RED),
                            Component.empty(),
                            MenuIcons.plain("Left-Click: Toggle floor", ChatFormatting.YELLOW),
                            MenuIcons.plain("Right-Click: Complete up to " + floor.getCode(), ChatFormatting.GOLD)
                    ),
                    completed
            ), (p, s, action) -> {
                if (action == ServerGui.ClickAction.RIGHT) {
                    profile.setHighestCompletedDungeonFloor(floor);
                } else {
                    profile.setDungeonFloorCompleted(floor, !completed);
                }
                StatPipeline.invalidate(p.getUUID());
                MenuIcons.playClickSound(p);
                openDungeonCompletions(p);
            });
        }

        gui.setSlot(46, MenuIcons.button(
                Items.NETHER_STAR,
                "Complete All Floors",
                ChatFormatting.GOLD,
                List.of(MenuIcons.plain("Marks every Catacombs & Master floor complete.", ChatFormatting.GRAY))
        ), (p, s, a) -> {
            profile.setHighestCompletedDungeonFloor(DungeonFloor.M7);
            StatPipeline.invalidate(p.getUUID());
            MenuIcons.playClickSound(p);
            openDungeonCompletions(p);
        });

        gui.setSlot(52, MenuIcons.button(
                Items.REDSTONE_BLOCK,
                "Reset All Floors",
                ChatFormatting.RED,
                List.of(MenuIcons.plain("Clears all floor completions.", ChatFormatting.GRAY))
        ), (p, s, a) -> {
            profile.setHighestCompletedDungeonFloor(null);
            StatPipeline.invalidate(p.getUUID());
            MenuIcons.playClickSound(p);
            openDungeonCompletions(p);
        });

        MenuIcons.addNavigationRow(gui, 5, "Dungeoneering", p -> openSkillDetail(p, SkillType.DUNGEONEERING));
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static void setLevelDeltaButton(
            ServerGui gui,
            SkyblockProfile profile,
            SkillType skill,
            int slot,
            int delta,
            Item icon,
            ChatFormatting color
    ) {
        String label = (delta > 0 ? "+" : "") + delta + " Level" + (Math.abs(delta) == 1 ? "" : "s");
        int current = profile.getSkillLevel(skill);
        int target = Math.clamp(current + delta, 0, skill.getMaxLevel());
        gui.setSlot(slot, MenuIcons.button(
                icon,
                label,
                color,
                List.of(
                        MenuIcons.kv("Target Level", target + "/" + skill.getMaxLevel(), ChatFormatting.AQUA),
                        Component.empty(),
                        MenuIcons.plain("Click to set!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            applyTargetSkillLevel(p, profile, skill, target);
            openSkillDetail(p, skill);
        });
    }

    private static void setLevelPresetButton(
            ServerGui gui,
            SkyblockProfile profile,
            SkillType skill,
            int slot,
            int targetLevel,
            String title,
            Item icon,
            ChatFormatting color
    ) {
        int clamped = Math.clamp(targetLevel, 0, skill.getMaxLevel());
        double reqXp = skill.getXpForLevel(clamped);
        gui.setSlot(slot, MenuIcons.button(
                icon,
                title,
                color,
                List.of(
                        MenuIcons.kv("Required XP", String.format(Locale.ROOT, "%,.0f", reqXp), ChatFormatting.YELLOW),
                        Component.empty(),
                        MenuIcons.plain("Click to apply!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            applyTargetSkillLevel(p, profile, skill, clamped);
            openSkillDetail(p, skill);
        });
    }

    private static void applyTargetSkillLevel(
            ServerPlayer player,
            SkyblockProfile profile,
            SkillType skill,
            int targetLevel
    ) {
        int clamped = Math.clamp(targetLevel, 0, skill.getMaxLevel());
        int oldLevel = profile.getSkillLevel(skill);
        double targetXp = skill.getXpForLevel(clamped);
        double currentXp = profile.getSkillXp(skill);
        if (targetXp > currentXp) {
            profile.addSkillXp(skill, targetXp - currentXp);
            int newLevel = profile.getSkillLevel(skill);
            if (newLevel > oldLevel) {
                SkillLevelUpNotifier.onSkillLevelUp(player, profile, skill, oldLevel, newLevel);
                return;
            }
            StatPipeline.invalidate(player.getUUID());
            playFeedback(player, 1.3f);
            return;
        }
        profile.setSkillXp(skill, targetXp);
        StatPipeline.invalidate(player.getUUID());
        playFeedback(player, 0.85f);
    }

    private static void setXpAddButton(
            ServerGui gui,
            SkyblockProfile profile,
            SkillType skill,
            int slot,
            double xpDelta,
            String title
    ) {
        gui.setSlot(slot, MenuIcons.button(
                Items.EXPERIENCE_BOTTLE,
                title,
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Adds " + String.format(Locale.ROOT, "%,.0f", xpDelta) + " " + skill.getDisplayName() + " XP.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to add XP!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            int oldLevel = profile.getSkillLevel(skill);
            profile.addSkillXp(skill, xpDelta);
            int newLevel = profile.getSkillLevel(skill);
            if (newLevel > oldLevel) {
                SkillLevelUpNotifier.onSkillLevelUp(p, profile, skill, oldLevel, newLevel);
            } else {
                StatPipeline.invalidate(p.getUUID());
                playFeedback(p, 1.25f);
            }
            openSkillDetail(p, skill);
        });
    }

    private static ItemStack iconForSkill(SkillType skill, String title, List<Component> lore, boolean glint) {
        if (skill == SkillType.DUNGEONEERING) {
            return MenuIcons.texturedHead(
                    MenuIcons.TEX_DUNGEONEERING,
                    1,
                    MenuIcons.text(title, ChatFormatting.GREEN),
                    lore,
                    glint
            );
        }
        Item icon = switch (skill) {
            case COMBAT -> Items.STONE_SWORD;
            case FARMING -> Items.GOLDEN_HOE;
            case FISHING -> Items.FISHING_ROD;
            case MINING -> Items.STONE_PICKAXE;
            case FORAGING -> Items.JUNGLE_SAPLING;
            case ENCHANTING -> Items.ENCHANTING_TABLE;
            case ALCHEMY -> Items.BREWING_STAND;
            case CARPENTRY -> Items.CRAFTING_TABLE;
            case TAMING -> Items.POLAR_BEAR_SPAWN_EGG;
            case HUNTING -> Items.LEAD;
            case RUNECRAFTING -> Items.MAGMA_CREAM;
            case SOCIAL -> Items.EMERALD;
            default -> Items.BOOK;
        };
        return MenuIcons.button(icon, 1, MenuIcons.text(title, ChatFormatting.GREEN), lore, glint);
    }

    private static void playFeedback(ServerPlayer player, float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5f, pitch);
    }
}
