package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.collection.CollectionManager;
import catgirlclaude.slayersim.combat.CombatXpManager;
import catgirlclaude.slayersim.data.AccessoryBag;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.Enchant;
import catgirlclaude.slayersim.items.GemstoneQuality;
import catgirlclaude.slayersim.items.GemstoneSlot;
import catgirlclaude.slayersim.items.GemstoneType;
import catgirlclaude.slayersim.items.ItemCategory;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.ItemDef;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.Reforge;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.items.Upgrade;
import catgirlclaude.slayersim.slayer.SlayerType;
import catgirlclaude.slayersim.stats.MagicalPower;
import catgirlclaude.slayersim.stats.PlayerVitals;
import catgirlclaude.slayersim.stats.SkyblockLevelNotifier;
import catgirlclaude.slayersim.stats.SkyblockLevelRewards;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Alpha Hypixel Network "Centauri" NPC Sandbox GUI organized into clean categories:
 * Item Catalog, Skills, Slayers, Profile &amp; Economy, and Gear &amp; Debug Tools.
 */
public final class CentauriGui {

    private CentauriGui() {
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        AccessoryBag bag = profile.getAccessoryBag();

        int combatLevel = CombatXpManager.getLevelForXp(profile.getCombatXp());
        double skillAvg = SkillsGui.computeSkillAverage(profile);
        int endLvl = profile.getSlayerLevel(SlayerType.ENDERMAN);
        int blazeLvl = profile.getSlayerLevel(SlayerType.BLAZE);
        int mp = MagicalPower.computeEffectiveMp(bag);

        ServerGui gui = new ServerGui(6, Component.literal("Centauri"));

        gui.setSlot(4, MenuIcons.button(
                Items.NETHER_STAR,
                "Centauri",
                ChatFormatting.LIGHT_PURPLE,
                List.of(
                        MenuIcons.plain("Alpha Sandbox Assistant", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Choose a Sandbox category below to", ChatFormatting.GRAY),
                        MenuIcons.plain("spawn gear, set Skills & Slayers,", ChatFormatting.GRAY),
                        MenuIcons.plain("or configure combat testing tools.", ChatFormatting.GRAY)
                )
        ));

        // Main Categories (Row 2)
        gui.setSlot(19, MenuIcons.button(
                Items.CHEST,
                "Item Catalog",
                ChatFormatting.LIGHT_PURPLE,
                List.of(
                        MenuIcons.plain("Browse Weapons, Armor, Pets, Collections,", ChatFormatting.GRAY),
                        MenuIcons.plain("Misc, Upgrades, Accessories & Equipment.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Registered Items", Integer.toString(ItemRegistry.allIds().size()), ChatFormatting.AQUA),
                        Component.empty(),
                        MenuIcons.plain("Click to browse!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            SandboxCatalogGui.open(p);
        });

        gui.setSlot(21, MenuIcons.button(
                Items.DIAMOND_SWORD,
                "Skills",
                ChatFormatting.AQUA,
                List.of(
                        MenuIcons.plain("Set levels, add XP, or max", ChatFormatting.GRAY),
                        MenuIcons.plain("any individual Skill or all Skills.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Combat", combatLevel + "/" + CombatXpManager.MAX_LEVEL, ChatFormatting.GREEN),
                        MenuIcons.kv("Skill Avg", String.format(Locale.ROOT, "%.1f", skillAvg), ChatFormatting.GOLD),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            CentauriSkillsGui.open(p);
        });

        gui.setSlot(22, MenuIcons.button(
                Items.WITHER_SKELETON_SKULL,
                "Slayers",
                ChatFormatting.DARK_PURPLE,
                List.of(
                        MenuIcons.plain("Grant Slayer XP, max Slayer tiers,", ChatFormatting.GRAY),
                        MenuIcons.plain("or open Maddox the Slayer.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Enderman Slayer", endLvl + "/9", ChatFormatting.LIGHT_PURPLE),
                        MenuIcons.kv("Blaze Slayer", blazeLvl + "/9", ChatFormatting.GOLD),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            openSlayers(p);
        });

        gui.setSlot(23, MenuIcons.button(
                Items.GOLD_INGOT,
                "Profile & Economy",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.plain("Generate Coins & Soulflow, set MP,", ChatFormatting.GRAY),
                        MenuIcons.plain("refill Vitals, and manage Loadouts.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Purse", String.format(Locale.ROOT, "%,.0f Coins", profile.getPurse()), ChatFormatting.GOLD),
                        MenuIcons.kv("Magical Power", String.format(Locale.ROOT, "%,d MP", mp), ChatFormatting.AQUA),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            openProfileTools(p);
        });

        gui.setSlot(25, MenuIcons.button(
                Items.ENCHANTING_TABLE,
                "Gear & Debug Tools",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Open The Hex, quick-upgrade held", ChatFormatting.GRAY),
                        MenuIcons.plain("items, and toggle Sandbox debug modes.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Free-Hex", profile.isFreeHexMode() ? "ON" : "OFF",
                                profile.isFreeHexMode() ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.RED),
                        MenuIcons.kv("Verbose Combat", profile.isVerboseCombat() ? "ON" : "OFF",
                                profile.isVerboseCombat() ? ChatFormatting.GREEN : ChatFormatting.RED),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            openGearTools(p);
        });

        MenuIcons.addNavigationRow(gui, 5, false);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openSlayers(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        int zomLvl = profile.getSlayerLevel(SlayerType.ZOMBIE);
        int spiLvl = profile.getSlayerLevel(SlayerType.SPIDER);
        int wolfLvl = profile.getSlayerLevel(SlayerType.WOLF);
        int endLvl = profile.getSlayerLevel(SlayerType.ENDERMAN);
        int blazeLvl = profile.getSlayerLevel(SlayerType.BLAZE);

        ServerGui gui = new ServerGui(6, Component.literal("Centauri - Slayers"));

        gui.setSlot(4, MenuIcons.button(
                Items.WITHER_SKELETON_SKULL,
                "Slayers Sandbox",
                ChatFormatting.DARK_PURPLE,
                List.of(MenuIcons.plain("Adjust Slayer XP and launch Slayer quests.", ChatFormatting.GRAY))
        ));

        setSlayerControlSlot(gui, profile, 19, SlayerType.ZOMBIE, Items.ROTTEN_FLESH, ChatFormatting.DARK_GREEN, zomLvl);
        setSlayerControlSlot(gui, profile, 20, SlayerType.SPIDER, Items.COBWEB, ChatFormatting.DARK_RED, spiLvl);
        setSlayerControlSlot(gui, profile, 21, SlayerType.WOLF, Items.MUTTON, ChatFormatting.GREEN, wolfLvl);
        setSlayerControlSlot(gui, profile, 23, SlayerType.ENDERMAN, Items.ENDER_PEARL, ChatFormatting.DARK_PURPLE, endLvl);
        setSlayerControlSlot(gui, profile, 24, SlayerType.BLAZE, Items.BLAZE_POWDER, ChatFormatting.GOLD, blazeLvl);

        gui.setSlot(31, MenuIcons.texturedHead(
                MenuIcons.TEX_SLAYER_ICON,
                "Maddox the Slayer",
                ChatFormatting.DARK_PURPLE,
                List.of(
                        MenuIcons.plain("Open Slayer quest menu.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            MaddoxGui.open(p);
        });

        gui.setSlot(46, MenuIcons.button(
                Items.NETHER_STAR,
                "Max All Slayers",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.plain("Sets all 5 Slayer types to Level 9.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to max all!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            for (SlayerType type : SlayerType.values()) {
                long delta = Math.max(0L, type.getXpForLevel(9) - profile.getSlayerXp(type));
                grantSlayerXpWithNotice(p, profile, type, delta);
            }
            StatPipeline.invalidate(p.getUUID());
            MenuIcons.playClickSound(p);
            openSlayers(p);
        });

        gui.setSlot(52, MenuIcons.button(
                Items.REDSTONE_BLOCK,
                "Reset All Slayers",
                ChatFormatting.RED,
                List.of(
                        MenuIcons.plain("Resets all 5 Slayer types back to 0.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to reset all!", ChatFormatting.RED)
                )
        ), (p, s, a) -> {
            for (SlayerType type : SlayerType.values()) {
                profile.setSlayerXp(type, 0L);
            }
            StatPipeline.invalidate(p.getUUID());
            MenuIcons.playClickSound(p);
            openSlayers(p);
        });

        MenuIcons.addNavigationRow(gui, 5, "Centauri", CentauriGui::open);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static void setSlayerControlSlot(
            ServerGui gui,
            SkyblockProfile profile,
            int slot,
            SlayerType type,
            net.minecraft.world.item.Item icon,
            ChatFormatting color,
            int level
    ) {
        gui.setSlot(slot, MenuIcons.button(
                icon,
                type.getDisplayName() + " XP",
                color,
                List.of(
                        MenuIcons.kv("Slayer Level", level + "/9", ChatFormatting.AQUA),
                        MenuIcons.kv("Slayer XP", String.format(Locale.ROOT, "%,d", profile.getSlayerXp(type)), ChatFormatting.LIGHT_PURPLE),
                        Component.empty(),
                        MenuIcons.plain("Left-Click: +10,000 XP", ChatFormatting.YELLOW),
                        MenuIcons.plain("Right-Click: Set Level 9", ChatFormatting.GOLD),
                        MenuIcons.plain("Shift-Right: Reset to 0", ChatFormatting.RED)
                )
        ), (p, s, action) -> {
            if (action == ServerGui.ClickAction.SHIFT_RIGHT) {
                profile.setSlayerXp(type, 0L);
            } else if (action == ServerGui.ClickAction.RIGHT) {
                long delta = Math.max(0L, type.getXpForLevel(9) - profile.getSlayerXp(type));
                grantSlayerXpWithNotice(p, profile, type, delta);
            } else {
                grantSlayerXpWithNotice(p, profile, type, 10_000L);
            }
            StatPipeline.invalidate(p.getUUID());
            MenuIcons.playClickSound(p);
            openSlayers(p);
        });
    }

    private static void grantSlayerXpWithNotice(
            ServerPlayer player,
            SkyblockProfile profile,
            SlayerType type,
            long deltaXp
    ) {
        if (deltaXp <= 0L) {
            return;
        }
        int oldSlayerLevel = profile.getSlayerLevel(type);
        profile.addSlayerXp(type, deltaXp);
        int newSlayerLevel = profile.getSlayerLevel(type);
        if (newSlayerLevel > oldSlayerLevel) {
            var line = MenuIcons.line(
                    MenuIcons.text("  ", ChatFormatting.DARK_PURPLE),
                    MenuIcons.bold("SLAYER LVL UP! ", ChatFormatting.DARK_PURPLE),
                    MenuIcons.text(type.getDisplayName() + " ", ChatFormatting.LIGHT_PURPLE)
            );
            if (oldSlayerLevel > 0) {
                line.append(MenuIcons.text(Enchant.toRoman(oldSlayerLevel), ChatFormatting.DARK_GRAY));
                line.append(MenuIcons.text(SkyblockIcons.ARROW_RIGHT, ChatFormatting.DARK_GRAY));
            }
            line.append(MenuIcons.text(Enchant.toRoman(newSlayerLevel), ChatFormatting.GOLD));
            player.sendSystemMessage(line);

            int gainedSbXp = SkyblockLevelRewards.sumSlayerSkyblockXp(oldSlayerLevel, newSlayerLevel);
            if (gainedSbXp > 0) {
                int newTotal = SkyblockLevelRewards.computeSkyblockXp(profile);
                SkyblockLevelNotifier.onSkyblockXpGained(
                        player,
                        profile,
                        Math.max(0, newTotal - gainedSbXp),
                        newTotal,
                        type.getDisplayName() + " Level Up"
                );
            }
        }
    }

    public static void openProfileTools(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        StatBlock stats = StatPipeline.getStats(player);
        AccessoryBag bag = profile.getAccessoryBag();
        int mp = MagicalPower.computeEffectiveMp(bag);

        ServerGui gui = new ServerGui(6, Component.literal("Centauri - Profile & Economy"));

        gui.setSlot(4, MenuIcons.button(
                Items.GOLD_INGOT,
                "Profile & Economy",
                ChatFormatting.GOLD,
                List.of(MenuIcons.plain("Manage currencies, vitals, and combat profiles.", ChatFormatting.GRAY))
        ));

        gui.setSlot(19, MenuIcons.button(
                Items.GOLD_INGOT,
                "Coin Generator",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.kv("Purse", String.format(Locale.ROOT, "%,.0f Coins", profile.getPurse()), ChatFormatting.GOLD),
                        Component.empty(),
                        MenuIcons.plain("Left-Click: +10,000,000 Coins", ChatFormatting.GREEN),
                        MenuIcons.plain("Right-Click: +1,000,000,000 Coins", ChatFormatting.GOLD),
                        MenuIcons.plain("Shift-Right: Reset Purse to 0", ChatFormatting.RED)
                )
        ), (p, s, action) -> {
            if (action == ServerGui.ClickAction.SHIFT_RIGHT) {
                profile.setPurse(0.0);
            } else if (action == ServerGui.ClickAction.RIGHT) {
                profile.addPurse(1_000_000_000.0);
            } else {
                profile.addPurse(10_000_000.0);
            }
            MenuIcons.playClickSound(p);
            openProfileTools(p);
        });

        gui.setSlot(21, MenuIcons.button(
                Items.ENDER_EYE,
                "Soulflow Generator",
                ChatFormatting.DARK_AQUA,
                List.of(
                        MenuIcons.kv("Soulflow", String.format(Locale.ROOT, "%,d", profile.getSoulflow()), ChatFormatting.DARK_AQUA),
                        Component.empty(),
                        MenuIcons.plain("Left-Click: +1,000 Soulflow", ChatFormatting.AQUA),
                        MenuIcons.plain("Right-Click: +10,000 Soulflow", ChatFormatting.LIGHT_PURPLE)
                )
        ), (p, s, action) -> {
            int delta = action == ServerGui.ClickAction.RIGHT ? 10_000 : 1_000;
            profile.setSoulflow(profile.getSoulflow() + delta);
            MenuIcons.playClickSound(p);
            openProfileTools(p);
        });

        gui.setSlot(23, MenuIcons.texturedHead(
                MenuIcons.TEX_BAGS,
                "Magical Power",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.kv("Current MP", String.format(Locale.ROOT, "%,d MP", mp), ChatFormatting.GOLD),
                        Component.empty(),
                        MenuIcons.plain("Left-Click: Open Maxwell", ChatFormatting.YELLOW),
                        MenuIcons.plain("Right-Click: Quick-set 1,300 MP", ChatFormatting.AQUA)
                )
        ), (p, s, action) -> {
            MenuIcons.playClickSound(p);
            if (action == ServerGui.ClickAction.RIGHT) {
                bag.setSandboxMagicalPowerOverride(1_300);
                profile.markDirty();
                StatPipeline.invalidate(p.getUUID());
                openProfileTools(p);
            } else {
                AccessoryBagGui.open(p);
            }
        });

        gui.setSlot(25, MenuIcons.button(
                Items.GOLDEN_APPLE,
                "Refill Health & Mana",
                ChatFormatting.RED,
                List.of(
                        MenuIcons.plain("Restores Health and Mana to 100%.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to heal!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            PlayerVitals.getOrCreate(p, stats).resetToFull(stats);
            openProfileTools(p);
        });

        gui.setSlot(29, MenuIcons.button(
                Items.BONE,
                "Pets",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("View and summon owned pets.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            PetsGui.open(p);
        });

        gui.setSlot(31, MenuIcons.button(
                Items.ARMOR_STAND,
                "Wardrobe",
                ChatFormatting.LIGHT_PURPLE,
                List.of(
                        MenuIcons.plain("Open 18-slot Wardrobe.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            WardrobeGui.open(p, 0);
        });

        gui.setSlot(33, MenuIcons.button(
                Items.BARREL,
                "Loadouts",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.plain("Save and swap full combat loadouts.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            LoadoutGui.open(p);
        });

        gui.setSlot(40, MenuIcons.button(
                Items.PAINTING,
                "Collections Sandbox",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Manage all 98 SkyBlock Collections.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Left-Click: Max all Collections", ChatFormatting.GREEN),
                        MenuIcons.plain("Right-Click: Reset all Collections", ChatFormatting.RED),
                        MenuIcons.plain("Shift-Click: Open Collections Menu", ChatFormatting.YELLOW)
                )
        ), (p, s, action) -> {
            MenuIcons.playClickSound(p);
            catgirlclaude.slayersim.collection.CollectionRegistry.loadDefaults();
            if (action == ServerGui.ClickAction.SHIFT_LEFT || action == ServerGui.ClickAction.SHIFT_RIGHT) {
                CollectionsGui.open(p);
                return;
            }
            if (action == ServerGui.ClickAction.RIGHT) {
                for (var def : catgirlclaude.slayersim.collection.CollectionRegistry.all()) {
                    profile.setCollectionAmount(def.id(), 0L);
                }
            } else {
                for (var def : catgirlclaude.slayersim.collection.CollectionRegistry.all()) {
                    long target = Math.max(1L, def.getMaxAmountRequired());
                    long current = profile.getCollectionAmount(def.id());
                    if (target > current) {
                        CollectionManager.addCollection(p, def.id(), target - current);
                    }
                }
            }
            StatPipeline.invalidate(p.getUUID());
            openProfileTools(p);
        });

        MenuIcons.addNavigationRow(gui, 5, "Centauri", CentauriGui::open);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openGearTools(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        ServerGui gui = new ServerGui(6, Component.literal("Centauri - Gear & Debug"));

        gui.setSlot(4, MenuIcons.button(
                Items.ENCHANTING_TABLE,
                "Gear & Debug Tools",
                ChatFormatting.GREEN,
                List.of(MenuIcons.plain("Quick-modify your held SkyBlock item or toggle Sandbox flags.", ChatFormatting.GRAY))
        ));

        gui.setSlot(13, MenuIcons.button(
                Items.ENCHANTING_TABLE,
                "Open The Hex",
                ChatFormatting.DARK_PURPLE,
                List.of(
                        MenuIcons.plain("Reforge, enchant, potato book,", ChatFormatting.GRAY),
                        MenuIcons.plain("recombobulate, and socket gemstones.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            HexGui.openEmpty(p);
        });

        // Held-item quick modifiers
        gui.setSlot(20, MenuIcons.texturedHead(
                MenuIcons.TEX_RECOMBOBULATOR,
                "Recombobulate Held Item",
                ChatFormatting.LIGHT_PURPLE,
                List.of(
                        MenuIcons.plain("Toggles Recombobulator 3000 on", ChatFormatting.GRAY),
                        MenuIcons.plain("your main-hand item (+1 Rarity).", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to toggle!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> modifyHeld(p, def -> def.data().toBuilder().recombobulated(!def.data().recombobulated()).build(), "Toggled Recombobulator."));

        gui.setSlot(21, MenuIcons.button(
                Items.BOOK,
                "Apply +15 Potato Books",
                ChatFormatting.YELLOW,
                List.of(
                        MenuIcons.plain("Applies 10 Hot Potato Books +", ChatFormatting.GRAY),
                        MenuIcons.plain("5 Fuming Potato Books.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to apply!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> modifyHeld(p, def -> def.data().toBuilder().potatoBooks(Upgrade.MAX_TOTAL_POTATO_BOOKS).build(), "Applied 15 Potato Books."));

        gui.setSlot(22, MenuIcons.button(
                Items.WRITABLE_BOOK,
                "Toggle Art of War",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Grants ", ChatFormatting.GRAY),
                                MenuIcons.text("+5 " + Stat.STRENGTH.getIcon() + " Strength", Stat.STRENGTH.getColor()),
                                MenuIcons.text(" on weapons.", ChatFormatting.GRAY)
                        ),
                        Component.empty(),
                        MenuIcons.plain("Click to toggle!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> modifyHeld(p, def -> def.data().toBuilder().artOfWar(!def.data().artOfWar()).build(), "Toggled The Art of War."));

        gui.setSlot(23, MenuIcons.button(
                Items.ANVIL,
                "Cycle Reforge",
                ChatFormatting.BLUE,
                List.of(
                        MenuIcons.plain("Cycles compatible Reforges for", ChatFormatting.GRAY),
                        MenuIcons.plain("your held item.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to cycle!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> cycleReforge(p));

        gui.setSlot(24, MenuIcons.button(
                Items.GOLD_BLOCK,
                "Max Out Held Item",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.plain("Recomb + 15 Potato Books + Art of War", ChatFormatting.GRAY),
                        MenuIcons.plain("+ Top Reforge + Enchants + Perfect Gems.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to max!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> maxHeld(p));

        boolean freeHex = profile.isFreeHexMode();
        gui.setSlot(39, MenuIcons.button(
                freeHex ? Items.NETHER_STAR : Items.COAL,
                MenuIcons.text("Free-Hex Mode", ChatFormatting.LIGHT_PURPLE),
                List.of(
                        MenuIcons.plain("Bypass coin & material costs in /hex.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Status",
                                freeHex ? SkyblockIcons.CHECK + " Enabled" : SkyblockIcons.CROSS + " Disabled",
                                freeHex ? ChatFormatting.GREEN : ChatFormatting.RED)
                ),
                freeHex
        ), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            profile.setFreeHexMode(!freeHex);
            openGearTools(p);
        });

        boolean verbose = profile.isVerboseCombat();
        gui.setSlot(41, MenuIcons.button(
                verbose ? Items.DYE.lime() : Items.DYE.gray(),
                MenuIcons.text("Verbose Combat", verbose ? ChatFormatting.GREEN : ChatFormatting.RED),
                List.of(
                        MenuIcons.plain("Toggle damage math breakdown in chat.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Status",
                                verbose ? SkyblockIcons.CHECK + " Enabled" : SkyblockIcons.CROSS + " Disabled",
                                verbose ? ChatFormatting.GREEN : ChatFormatting.RED)
                ),
                verbose
        ), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            profile.setVerboseCombat(!verbose);
            openGearTools(p);
        });

        MenuIcons.addNavigationRow(gui, 5, "Centauri", CentauriGui::open);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    @FunctionalInterface
    private interface ItemUpdater {
        ItemData update(ItemDef def);
    }

    private static void modifyHeld(ServerPlayer player, ItemUpdater updater, String feedback) {
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        ItemDef def = ItemRegistry.resolve(held);
        if (def == null) {
            MenuIcons.playErrorSound(player);
            player.sendSystemMessage(MenuIcons.plain("Hold a SkyBlock item in your main hand first.", ChatFormatting.RED));
            return;
        }
        MenuIcons.playClickSound(player);
        def.item().rebuildItemStack(held, updater.update(def), ProfileManager.getProfile(player));
        StatPipeline.invalidate(player.getUUID());
        player.sendSystemMessage(MenuIcons.plain(feedback, ChatFormatting.GREEN));
    }

    private static void cycleReforge(ServerPlayer player) {
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        ItemDef def = ItemRegistry.resolve(held);
        if (def == null) {
            MenuIcons.playErrorSound(player);
            player.sendSystemMessage(MenuIcons.plain("Hold a SkyBlock item in your main hand first.", ChatFormatting.RED));
            return;
        }
        List<Reforge> compatible = Arrays.stream(Reforge.values())
                .filter(r -> r.isApplicableTo(def.item()))
                .toList();
        if (compatible.isEmpty()) {
            MenuIcons.playErrorSound(player);
            player.sendSystemMessage(MenuIcons.plain("No reforges available for this category.", ChatFormatting.RED));
            return;
        }
        MenuIcons.playClickSound(player);
        Reforge current = def.getReforge();
        int nextIdx = current == null ? 0 : (compatible.indexOf(current) + 1) % compatible.size();
        Reforge next = compatible.get(nextIdx);
        def.item().rebuildItemStack(held, def.data().toBuilder().reforge(next).build(), ProfileManager.getProfile(player));
        StatPipeline.invalidate(player.getUUID());
        player.sendSystemMessage(MenuIcons.plain("Reforged to " + next.getDisplayName() + ".", ChatFormatting.GREEN));
    }

    private static void maxHeld(ServerPlayer player) {
        modifyHeld(player, def -> {
            SkyblockItem item = def.item();
            ItemCategory cat = item.getCategory();
            ItemData.Builder b = def.data().toBuilder()
                    .recombobulated(true)
                    .potatoBooks(Upgrade.MAX_TOTAL_POTATO_BOOKS);
            if (cat.isMeleeWeapon()) {
                b.reforge(Reforge.FABLED)
                        .artOfWar(true)
                        .enchant(Enchant.SHARPNESS, 7)
                        .enchant(Enchant.ENDER_SLAYER, 7)
                        .enchant(Enchant.CRITICAL, 7)
                        .enchant(Enchant.GIANT_KILLER, 7)
                        .enchant(Enchant.PROSECUTE, 6)
                        .enchant(Enchant.SYPHON, 5)
                        .enchant(Enchant.LETHALITY, 6)
                        .enchant(Enchant.MANA_STEAL, 3)
                        .enchant(Enchant.VICIOUS, 5)
                        .enchant(Enchant.ULTIMATE_WISE, 5);
            } else if (cat.isBow()) {
                b.reforge(Reforge.SPIRITUAL)
                        .artOfWar(true)
                        .enchant(Enchant.POWER, 7)
                        .enchant(Enchant.OVERLOAD, 5)
                        .enchant(Enchant.INFINITE_QUIVER, 10)
                        .enchant(Enchant.SNIPE, 4)
                        .enchant(Enchant.CUBISM, 6)
                        .enchant(Enchant.PIERCING, 1)
                        .enchant(Enchant.CRITICAL, 7)
                        .enchant(Enchant.VICIOUS, 5)
                        .enchant(Enchant.SOUL_EATER, 5);
            } else if (cat.isArmor()) {
                b.reforge(Reforge.ANCIENT)
                        .enchant(Enchant.GROWTH, 7)
                        .enchant(Enchant.PROTECTION, 7)
                        .enchant(Enchant.REJUVENATE, 5)
                        .enchant(Enchant.LEGION, 5);
            } else if (cat == ItemCategory.WAND) {
                b.enchant(Enchant.ULTIMATE_WISE, 5);
            }
            List<GemstoneSlot.GemstoneSlotType> slots = item.getGemstoneSlotTypes();
            for (int i = 0; i < slots.size(); i++) {
                GemstoneType gem = switch (slots.get(i)) {
                    case RUBY, DEFENSIVE -> GemstoneType.RUBY;
                    case AMETHYST -> GemstoneType.AMETHYST;
                    case OPAL -> GemstoneType.OPAL;
                    case SAPPHIRE -> GemstoneType.SAPPHIRE;
                    case ONYX -> GemstoneType.ONYX;
                    default -> GemstoneType.JASPER;
                };
                b.gemstone(i, gem, GemstoneQuality.PERFECT);
            }
            return b.build();
        }, "Maxed out held SkyBlock item!");
    }
}
