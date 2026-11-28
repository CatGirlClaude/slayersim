package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.AccessoryBag;
import catgirlclaude.slayersim.data.EquipmentStorage;
import catgirlclaude.slayersim.data.LoadoutPreset;
import catgirlclaude.slayersim.data.LoadoutStorage;
import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.stats.MagicalPower;
import catgirlclaude.slayersim.stats.PowerStone;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.TuningStat;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * 1:1 Hypixel SkyBlock "(1/2) Loadouts" GUI ({@code reference/guis/306_1_3_loadouts.md})
 * and single-loadout editor sub-GUI ({@code reference/guis/450_arch.md}).
 */
public final class LoadoutGui {

    private static final int[] LOADOUT_SLOTS = {
            14, 15, 16,
            23, 24, 25,
            32, 33, 34,
            41, 42, 43
    };

    private static final String[] EQ_LABELS = {"Necklace", "Cloak", "Belt", "Gloves"};
    private static final String[] ARMOR_LABELS = {"Helmet", "Chestplate", "Leggings", "Boots"};

    private LoadoutGui() {
    }

    public static void open(ServerPlayer player) {
        open(player, 0);
    }

    public static void open(ServerPlayer player, int pageIndex) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        LoadoutStorage storage = profile.getLoadoutStorage();
        EquipmentStorage eq = profile.getEquipmentStorage();
        AccessoryBag bag = profile.getAccessoryBag();
        int mp = MagicalPower.computeEffectiveMp(bag);
        PowerStone activeStone = PowerStone.fromId(bag.getSelectedPowerStone());
        int totalPages = Math.max(2, (int) Math.ceil(LoadoutStorage.MAX_LOADOUTS / (double) LOADOUT_SLOTS.length));
        int page = Math.clamp(pageIndex, 0, totalPages - 1);

        ServerGui gui = new ServerGui(6, Component.literal("(" + (page + 1) + "/" + totalPages + ") Loadouts"));

        // Col 0: HOTF (9), HOTM (18), Power Stone (27), Stats Tuning (36)
        gui.setSlot(9, MenuIcons.texturedHead(
                MenuIcons.TEX_HOTF,
                "Heart of the Forest Slot",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Quickly swap between saved trees.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Current", "None", ChatFormatting.DARK_GRAY)
                )
        ));

        gui.setSlot(18, MenuIcons.texturedHead(
                MenuIcons.TEX_HOTM,
                "Heart of the Mountain Slot",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Quickly swap between saved trees.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Current", "None", ChatFormatting.DARK_GRAY)
                )
        ));

        List<Component> stoneLore = new ArrayList<>();
        stoneLore.add(MenuIcons.plain("Choose your selected Power Stone.", ChatFormatting.GRAY));
        stoneLore.add(Component.empty());
        stoneLore.add(MenuIcons.kv("Current", activeStone.getDisplayName(), ChatFormatting.GREEN));
        stoneLore.add(Component.empty());
        stoneLore.add(MenuIcons.plain("Stats:", ChatFormatting.GRAY));
        StatBlock stoneStats = activeStone.computeStats(mp);
        AccessoryBagGui.appendStatBlockLore(stoneLore, stoneStats);
        if (activeStone.getUniqueBonusDescription() != null) {
            stoneLore.add(Component.empty());
            stoneLore.add(MenuIcons.plain("Unique Power Bonus:", ChatFormatting.GRAY));
            stoneLore.add(MenuIcons.plain(activeStone.getUniqueBonusDescription(), ChatFormatting.GOLD));
        }
        stoneLore.add(Component.empty());
        stoneLore.add(MenuIcons.plain("Click to view!", ChatFormatting.YELLOW));
        gui.setSlot(27, MenuIcons.button(Items.PAPER, "Power Stone", ChatFormatting.GREEN, stoneLore),
                (p, s, a) -> AccessoryBagGui.open(p));

        int maxTuning = MagicalPower.getMaxTuningPoints(mp);
        int remaining = Math.max(0, maxTuning - bag.getAllocatedTuningPointsTotal());
        List<Component> tuningLore = new ArrayList<>();
        tuningLore.add(MenuIcons.plain("Optimize your build to your liking by using", ChatFormatting.GRAY));
        tuningLore.add(MenuIcons.plain("Tuning Points.", ChatFormatting.GRAY));
        tuningLore.add(Component.empty());
        tuningLore.add(MenuIcons.kv("Your Tuning Points", Integer.toString(maxTuning), ChatFormatting.YELLOW));
        tuningLore.add(MenuIcons.kv("Unassigned Points", Integer.toString(remaining), remaining > 0 ? ChatFormatting.RED : ChatFormatting.GREEN));
        tuningLore.add(Component.empty());
        tuningLore.add(MenuIcons.plain("Your tuning:", ChatFormatting.GRAY));
        boolean anyTuning = false;
        for (TuningStat ts : TuningStat.values()) {
            int pts = bag.getTuningPoints(ts);
            if (pts > 0) {
                anyTuning = true;
                tuningLore.add(MenuIcons.statBonusLine(ts.getStat(), pts * ts.getPerPoint()));
            }
        }
        if (!anyTuning) {
            tuningLore.add(MenuIcons.plain(" None", ChatFormatting.DARK_GRAY));
        }
        tuningLore.add(Component.empty());
        tuningLore.add(MenuIcons.plain("Click to view!", ChatFormatting.YELLOW));
        gui.setSlot(36, MenuIcons.button(Items.COMPARATOR, "Stats Tuning", ChatFormatting.GREEN, tuningLore),
                (p, s, a) -> StatsTuningGui.open(p));

        // Col 1 (10, 19, 28, 37): Current Equipment
        EquipmentStorage.EquipmentSlotType[] eqTypes = EquipmentStorage.EquipmentSlotType.values();
        for (int i = 0; i < eqTypes.length; i++) {
            ItemStack item = eq.getEquipment(eqTypes[i]);
            gui.setSlot(1 + i, 1,
                    item.isEmpty()
                            ? MenuIcons.button(Items.LIGHT_GRAY_STAINED_GLASS_PANE, EQ_LABELS[i], ChatFormatting.GRAY,
                                    List.of(MenuIcons.plain("Click to view Equipment!", ChatFormatting.YELLOW)))
                            : item.copy(),
                    (p, s, a) -> EquipmentGui.open(p));
        }

        // Col 2 (11, 20, 29, 38): Current Armor
        for (int i = 0; i < EquipmentStorage.ARMOR_PIECES; i++) {
            ItemStack item = player.getItemBySlot(EquipmentStorage.ARMOR_SLOTS[i]);
            gui.setSlot(1 + i, 2,
                    item.isEmpty()
                            ? MenuIcons.button(Items.LIGHT_GRAY_STAINED_GLASS_PANE, ARMOR_LABELS[i], ChatFormatting.GRAY,
                                    List.of(MenuIcons.plain("Click to open Armor Sets!", ChatFormatting.YELLOW)))
                            : item.copy(),
                    (p, s, a) -> WardrobeGui.open(p, 0));
        }

        // Slot 21: Current Active Pet
        Optional<PetStorage.PetRecord> activePet = profile.getPetStorage().getActivePet();
        gui.setSlot(21, activePet
                .map(pet -> MenuIcons.texturedHead(
                        PetsGui.textureHash(pet.petTypeId()),
                        1,
                        MenuIcons.line(
                                MenuIcons.text("[Lvl " + PetsGui.maxLevel(pet.petTypeId()) + "] ", ChatFormatting.GRAY),
                                MenuIcons.text(PetsGui.displayName(pet.petTypeId()), PetsGui.rarityColor(pet.rarity()))
                        ),
                        List.of(MenuIcons.plain("Click to open Pets!", ChatFormatting.YELLOW)),
                        false))
                .orElseGet(() -> MenuIcons.button(Items.LIGHT_GRAY_STAINED_GLASS_PANE, "No Active Pet", ChatFormatting.GRAY,
                        List.of(MenuIcons.plain("Click to open Pets!", ChatFormatting.YELLOW)))),
                (p, s, a) -> PetsGui.open(p));

        // Right side: 12 Loadout slots per page (14..16, 23..25, 32..34, 41..43)
        List<LoadoutPreset> allPresets = new ArrayList<>(storage.all());
        int start = page * LOADOUT_SLOTS.length;
        for (int i = 0; i < LOADOUT_SLOTS.length; i++) {
            int globalIdx = start + i;
            if (globalIdx >= LoadoutStorage.MAX_LOADOUTS) {
                break;
            }
            int slot = LOADOUT_SLOTS[i];
            if (globalIdx < allPresets.size()) {
                LoadoutPreset preset = allPresets.get(globalIdx);
                ItemStack helmet = preset.armor().getFirst();
                String stoneName = PowerStone.fromId(preset.powerStone()).getDisplayName();
                String petName = preset.activePetId().map(PetsGui::displayName).orElse("None");

                List<Component> lore = new ArrayList<>();
                lore.add(MenuIcons.kv("Helmet", stackName(preset.armor().get(0)), ChatFormatting.GRAY));
                lore.add(MenuIcons.kv("Chestplate", stackName(preset.armor().get(1)), ChatFormatting.GRAY));
                lore.add(MenuIcons.kv("Leggings", stackName(preset.armor().get(2)), ChatFormatting.GRAY));
                lore.add(MenuIcons.kv("Boots", stackName(preset.armor().get(3)), ChatFormatting.GRAY));
                lore.add(MenuIcons.kv("Necklace", stackName(preset.equipment().get(0)), ChatFormatting.GRAY));
                lore.add(MenuIcons.kv("Cloak", stackName(preset.equipment().get(1)), ChatFormatting.GRAY));
                lore.add(MenuIcons.kv("Belt", stackName(preset.equipment().get(2)), ChatFormatting.GRAY));
                lore.add(MenuIcons.kv("Gloves", stackName(preset.equipment().get(3)), ChatFormatting.GRAY));
                lore.add(MenuIcons.kv("Pet", petName, ChatFormatting.LIGHT_PURPLE));
                lore.add(MenuIcons.kv("Power Stone", stoneName + " (" + preset.magicalPower() + " MP)", ChatFormatting.GREEN));
                lore.add(Component.empty());
                lore.add(MenuIcons.plain("Left-click to equip!", ChatFormatting.YELLOW));
                lore.add(MenuIcons.plain("Right-click to edit", ChatFormatting.YELLOW));

                ItemStack icon = helmet.isEmpty()
                        ? MenuIcons.button(Items.ARMOR_STAND, preset.name(), ChatFormatting.GREEN, lore)
                        : MenuIcons.button(helmet.getItem(), preset.name(), ChatFormatting.GREEN, lore);

                gui.setSlot(slot, icon, (p, s, action) -> {
                    if (action == ServerGui.ClickAction.RIGHT) {
                        openEditor(p, preset, page);
                        return;
                    }
                    preset.apply(p, profile);
                    p.closeContainer();
                    p.sendSystemMessage(MenuIcons.plain("Equipped loadout '" + preset.name() + "'!", ChatFormatting.GREEN));
                });
            } else {
                int displayNum = globalIdx + 1;
                gui.setSlot(slot, MenuIcons.button(
                        Items.LIGHT_GRAY_STAINED_GLASS_PANE,
                        "Loadout " + displayNum,
                        ChatFormatting.GREEN,
                        List.of(
                                MenuIcons.plain("Empty Loadout Slot", ChatFormatting.GRAY),
                                Component.empty(),
                                MenuIcons.plain("Click to save current loadout!", ChatFormatting.YELLOW)
                        )
                ), (p, s, a) -> {
                    String nextName = findNextAvailableName(storage);
                    LoadoutPreset captured = LoadoutPreset.capture(nextName, p, profile);
                    if (storage.save(captured)) {
                        profile.markDirty();
                        open(p, page);
                    }
                });
            }
        }

        if (page + 1 < totalPages) {
            gui.setSlot(44, MenuIcons.button(Items.ARROW, "Next Page", ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + (page + 2), ChatFormatting.YELLOW))), (p, s, a) -> open(p, page + 1));
        }
        if (page > 0) {
            gui.setSlot(45, MenuIcons.button(Items.ARROW, "Previous Page", ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + page, ChatFormatting.YELLOW))), (p, s, a) -> open(p, page - 1));
        }

        MenuIcons.addNavigationRow(gui, 5, "SkyBlock Menu", SkyblockMenuGui::open);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    /**
     * 1:1 Single-loadout inspector/editor screen matching {@code reference/guis/450_arch.md}.
     */
    public static void openEditor(ServerPlayer player, LoadoutPreset preset, int returnPage) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        LoadoutStorage storage = profile.getLoadoutStorage();
        ServerGui gui = new ServerGui(6, Component.literal(preset.name()));

        for (int i = 0; i < EquipmentStorage.EQUIPMENT_SLOTS; i++) {
            ItemStack item = preset.equipment().get(i);
            gui.setSlot(1 + i, 1, item.isEmpty()
                    ? MenuIcons.button(Items.LIGHT_GRAY_STAINED_GLASS_PANE, EQ_LABELS[i], ChatFormatting.GRAY, List.of())
                    : item.copy());
        }
        for (int i = 0; i < EquipmentStorage.ARMOR_PIECES; i++) {
            ItemStack item = preset.armor().get(i);
            gui.setSlot(1 + i, 2, item.isEmpty()
                    ? MenuIcons.button(Items.LIGHT_GRAY_STAINED_GLASS_PANE, ARMOR_LABELS[i], ChatFormatting.GRAY, List.of())
                    : item.copy());
        }

        String petName = preset.activePetId().map(PetsGui::displayName).orElse("None");
        gui.setSlot(21, preset.activePetId()
                .map(petId -> MenuIcons.texturedHead(PetsGui.textureHash(petId), petName, ChatFormatting.GOLD, List.of()))
                .orElseGet(() -> MenuIcons.button(Items.LIGHT_GRAY_STAINED_GLASS_PANE, "No Pet", ChatFormatting.GRAY, List.of())));

        gui.setSlot(23, MenuIcons.texturedHead(MenuIcons.TEX_HOTM, "Heart of the Mountain Slot", ChatFormatting.GREEN,
                List.of(MenuIcons.kv("Selected", "None", ChatFormatting.DARK_GRAY))));
        gui.setSlot(24, MenuIcons.texturedHead(MenuIcons.TEX_HOTF, "Heart of the Forest Slot", ChatFormatting.GREEN,
                List.of(MenuIcons.kv("Selected", "None", ChatFormatting.DARK_GRAY))));
        gui.setSlot(25, MenuIcons.button(Items.PAPER, "Favored Bait", ChatFormatting.GREEN,
                List.of(MenuIcons.kv("Current", "None", ChatFormatting.DARK_GRAY))));

        PowerStone stone = PowerStone.fromId(preset.powerStone());
        gui.setSlot(32, MenuIcons.button(Items.GOLD_INGOT, "Power Stone", ChatFormatting.GREEN,
                List.of(
                        MenuIcons.kv("Current", stone.getDisplayName(), ChatFormatting.GREEN),
                        MenuIcons.kv("Magical Power", Integer.toString(preset.magicalPower()), ChatFormatting.GOLD)
                )));
        gui.setSlot(33, MenuIcons.button(Items.COMPARATOR, "Stats Tuning Slot", ChatFormatting.GREEN,
                List.of(MenuIcons.plain("Tuning snapshot saved with preset.", ChatFormatting.GRAY))));

        MenuIcons.addNavigationRow(gui, 5, "Loadouts", p -> open(p, returnPage));
        gui.setSlot(50, MenuIcons.button(
                Items.LAVA_BUCKET,
                "Clear",
                ChatFormatting.RED,
                List.of(
                        MenuIcons.plain("Clear all settings in this loadout,", ChatFormatting.GRAY),
                        MenuIcons.plain("restoring it back to default.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to clear!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            storage.delete(preset.name());
            profile.markDirty();
            open(p, returnPage);
        });
        gui.setSlot(51, MenuIcons.button(
                Items.NAME_TAG,
                "Rename Loadout",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.kv("Current name", preset.name(), ChatFormatting.GREEN),
                        Component.empty(),
                        MenuIcons.plain("Use /loadout save <name>", ChatFormatting.DARK_GRAY)
                )
        ));

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static String stackName(ItemStack stack) {
        return stack == null || stack.isEmpty() ? "Empty" : stack.getHoverName().getString();
    }

    private static String findNextAvailableName(LoadoutStorage storage) {
        for (int i = 1; i <= LoadoutStorage.MAX_LOADOUTS; i++) {
            String candidate = "Loadout_" + i;
            if (storage.get(candidate) == null) {
                return candidate;
            }
        }
        return "Loadout_1";
    }
}
