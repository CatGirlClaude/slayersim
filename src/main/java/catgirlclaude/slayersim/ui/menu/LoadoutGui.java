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
import net.minecraft.core.component.DataComponents;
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
                        MenuIcons.kv("Current", "None", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Swapping trees has a 10m cooldown!", ChatFormatting.RED),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ));

        gui.setSlot(18, MenuIcons.texturedHead(
                MenuIcons.TEX_HOTM,
                "Heart of the Mountain Slot",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Quickly swap between saved trees.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Current", "None", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Swapping trees has a 10m cooldown!", ChatFormatting.RED),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ));

        List<Component> stoneLore = new ArrayList<>();
        stoneLore.add(MenuIcons.plain("Choose your selected Power Stone.", ChatFormatting.GRAY));
        stoneLore.add(Component.empty());
        stoneLore.add(MenuIcons.kv("Current", activeStone.getDisplayName(), ChatFormatting.GREEN));
        stoneLore.add(Component.empty());
        stoneLore.add(MenuIcons.plain("Stats:", ChatFormatting.GRAY));
        StatBlock stoneStats = activeStone.computeScaledBaseStats(mp);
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
        tuningLore.add(MenuIcons.line(
                MenuIcons.text("Tuning Points", ChatFormatting.YELLOW),
                MenuIcons.text(".", ChatFormatting.GRAY)
        ));
        tuningLore.add(Component.empty());
        tuningLore.add(MenuIcons.line(
                MenuIcons.text("Gain ", ChatFormatting.GRAY),
                MenuIcons.text("+1 Tuning Point ", ChatFormatting.YELLOW),
                MenuIcons.text("for every:", ChatFormatting.GRAY)
        ));
        tuningLore.add(MenuIcons.line(
                MenuIcons.text("• ", ChatFormatting.DARK_GRAY),
                MenuIcons.text("10 Accessory Power", ChatFormatting.GOLD)
        ));
        tuningLore.add(MenuIcons.line(
                MenuIcons.text("• ", ChatFormatting.DARK_GRAY),
                MenuIcons.text("1 Accessory Enrichment", ChatFormatting.YELLOW)
        ));
        tuningLore.add(Component.empty());
        tuningLore.add(MenuIcons.kv("Your Tuning Points", Integer.toString(maxTuning), ChatFormatting.YELLOW));
        tuningLore.add(MenuIcons.kv(
                "Unassigned Points",
                remaining > 0 ? remaining + "!!!" : "0",
                remaining > 0 ? ChatFormatting.RED : ChatFormatting.GREEN
        ));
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
            tuningLore.add(MenuIcons.plain("None", ChatFormatting.DARK_GRAY));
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
                            ? MenuIcons.button(Items.STAINED_GLASS_PANE.lightGray(), EQ_LABELS[i], ChatFormatting.GRAY,
                                    List.of(MenuIcons.plain("Click to view Equipment!", ChatFormatting.YELLOW)))
                            : item.copy(),
                    (p, s, a) -> EquipmentGui.open(p));
        }

        // Col 2 (11, 20, 29, 38): Current Armor
        for (int i = 0; i < EquipmentStorage.ARMOR_PIECES; i++) {
            ItemStack item = player.getItemBySlot(EquipmentStorage.ARMOR_SLOTS[i]);
            gui.setSlot(1 + i, 2,
                    item.isEmpty()
                            ? MenuIcons.button(Items.STAINED_GLASS_PANE.lightGray(), ARMOR_LABELS[i], ChatFormatting.GRAY,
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
                                MenuIcons.text("[Lvl " + PetsGui.currentLevel(pet) + "] ", ChatFormatting.GRAY),
                                MenuIcons.text(PetsGui.displayName(pet.petTypeId()), PetsGui.rarityColor(pet.rarity()))
                        ),
                        List.of(MenuIcons.plain("Click to open Pets!", ChatFormatting.YELLOW)),
                        false))
                .orElseGet(() -> MenuIcons.button(Items.STAINED_GLASS_PANE.lightGray(), "No Active Pet", ChatFormatting.GRAY,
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

                List<Component> lore = new ArrayList<>();
                lore.add(stackEntry("Helmet", preset.armor().get(0)));
                lore.add(stackEntry("Chestplate", preset.armor().get(1)));
                lore.add(stackEntry("Leggings", preset.armor().get(2)));
                lore.add(stackEntry("Boots", preset.armor().get(3)));
                lore.add(Component.empty());
                lore.add(stackEntry("Necklace", preset.equipment().get(0)));
                lore.add(stackEntry("Cloak", preset.equipment().get(1)));
                lore.add(stackEntry("Belt", preset.equipment().get(2)));
                lore.add(stackEntry("Gloves/Bracelet", preset.equipment().get(3)));
                lore.add(Component.empty());
                lore.add(petEntry(profile, preset.activePetId()));
                lore.add(MenuIcons.kv("HOTM", "None", ChatFormatting.DARK_GRAY));
                lore.add(MenuIcons.kv("HOTF", "None", ChatFormatting.DARK_GRAY));
                lore.add(MenuIcons.kv("Power Stone", stoneName, ChatFormatting.GREEN));
                lore.add(MenuIcons.kv("Tuning Template Slot", "1", ChatFormatting.GREEN));
                lore.add(MenuIcons.kv("Favored Bait", "None", ChatFormatting.DARK_GRAY));
                lore.add(Component.empty());
                lore.add(MenuIcons.plain("Left-click to equip!", ChatFormatting.YELLOW));
                lore.add(MenuIcons.plain("Right-click to edit", ChatFormatting.YELLOW));

                ItemStack icon;
                if (helmet.isEmpty()) {
                    icon = MenuIcons.button(Items.ARMOR_STAND, preset.name(), ChatFormatting.GREEN, lore);
                } else {
                    icon = helmet.copy();
                    icon.set(DataComponents.CUSTOM_NAME, MenuIcons.plain(preset.name(), ChatFormatting.GREEN));
                    icon.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(lore));
                }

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
                List<Component> emptyLore = List.of(
                        MenuIcons.kv("Helmet", "None", ChatFormatting.DARK_GRAY),
                        MenuIcons.kv("Chestplate", "None", ChatFormatting.DARK_GRAY),
                        MenuIcons.kv("Leggings", "None", ChatFormatting.DARK_GRAY),
                        MenuIcons.kv("Boots", "None", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.kv("Necklace", "None", ChatFormatting.DARK_GRAY),
                        MenuIcons.kv("Cloak", "None", ChatFormatting.DARK_GRAY),
                        MenuIcons.kv("Belt", "None", ChatFormatting.DARK_GRAY),
                        MenuIcons.kv("Gloves/Bracelet", "None", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.kv("Pet", "None", ChatFormatting.DARK_GRAY),
                        MenuIcons.kv("HOTM", "None", ChatFormatting.DARK_GRAY),
                        MenuIcons.kv("HOTF", "None", ChatFormatting.DARK_GRAY),
                        MenuIcons.kv("Power Stone", "None", ChatFormatting.DARK_GRAY),
                        MenuIcons.kv("Tuning Template Slot", "None", ChatFormatting.DARK_GRAY),
                        MenuIcons.kv("Favored Bait", "None", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Right-click to edit", ChatFormatting.YELLOW),
                        Component.empty(),
                        MenuIcons.plain("You must customize this loadout", ChatFormatting.RED),
                        MenuIcons.plain("before you can equip it!", ChatFormatting.RED)
                );
                gui.setSlot(slot, MenuIcons.button(
                        Items.DYE.gray(),
                        "Loadout " + displayNum,
                        ChatFormatting.GREEN,
                        emptyLore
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
                    ? MenuIcons.button(Items.STAINED_GLASS_PANE.lightGray(), EQ_LABELS[i], ChatFormatting.GRAY, List.of())
                    : item.copy());
        }
        for (int i = 0; i < EquipmentStorage.ARMOR_PIECES; i++) {
            ItemStack item = preset.armor().get(i);
            gui.setSlot(1 + i, 2, item.isEmpty()
                    ? MenuIcons.button(Items.STAINED_GLASS_PANE.lightGray(), ARMOR_LABELS[i], ChatFormatting.GRAY, List.of())
                    : item.copy());
        }

        String petName = preset.activePetId().map(PetsGui::displayName).orElse("None");
        gui.setSlot(21, preset.activePetId()
                .map(petId -> MenuIcons.texturedHead(PetsGui.textureHash(petId), petName, ChatFormatting.GOLD, List.of()))
                .orElseGet(() -> MenuIcons.button(Items.STAINED_GLASS_PANE.lightGray(), "No Pet", ChatFormatting.GRAY, List.of())));

        gui.setSlot(23, MenuIcons.texturedHead(MenuIcons.TEX_HOTM, "Heart of the Mountain Slot", ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Select a Heart of the Mountain to", ChatFormatting.GRAY),
                        MenuIcons.plain("use in this loadout!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Selected", "None", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Swapping trees has a 10m cooldown!", ChatFormatting.RED),
                        Component.empty(),
                        MenuIcons.plain("Left-click to change!", ChatFormatting.YELLOW)
                )));
        gui.setSlot(24, MenuIcons.texturedHead(MenuIcons.TEX_HOTF, "Heart of the Forest Slot", ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Select a Heart of the Forest to use", ChatFormatting.GRAY),
                        MenuIcons.plain("in this loadout!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Selected", "None", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Swapping trees has a 10m cooldown!", ChatFormatting.RED),
                        Component.empty(),
                        MenuIcons.plain("Left-click to change!", ChatFormatting.YELLOW)
                )));
        gui.setSlot(25, MenuIcons.button(Items.PAPER, "Favored Bait", ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Select a Bait to use in this loadout!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Current", "None", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Left-click to change!", ChatFormatting.YELLOW)
                )));

        PowerStone stone = PowerStone.fromId(preset.powerStone());
        List<Component> editorStoneLore = new ArrayList<>();
        editorStoneLore.add(MenuIcons.plain("Select a Power Stone to use in this", ChatFormatting.GRAY));
        editorStoneLore.add(MenuIcons.plain("loadout!", ChatFormatting.GRAY));
        editorStoneLore.add(Component.empty());
        editorStoneLore.add(MenuIcons.kv("Current", stone.getDisplayName(), ChatFormatting.GREEN));
        editorStoneLore.add(Component.empty());
        editorStoneLore.add(MenuIcons.plain("Stats:", ChatFormatting.GRAY));
        AccessoryBagGui.appendStatBlockLore(editorStoneLore, stone.computeScaledBaseStats(preset.magicalPower()));
        editorStoneLore.add(Component.empty());
        editorStoneLore.add(MenuIcons.plain("Left-click to change!", ChatFormatting.YELLOW));
        editorStoneLore.add(MenuIcons.plain("Right-click to clear!", ChatFormatting.YELLOW));
        gui.setSlot(32, MenuIcons.button(Items.GOLD_INGOT, "Power Stone", ChatFormatting.GREEN, editorStoneLore));

        AccessoryBag bag = profile.getAccessoryBag();
        List<Component> editorTuningLore = new ArrayList<>();
        editorTuningLore.add(MenuIcons.plain("Select a Stats Tuning template slot", ChatFormatting.GRAY));
        editorTuningLore.add(MenuIcons.plain("to use in this loadout!", ChatFormatting.GRAY));
        editorTuningLore.add(Component.empty());
        editorTuningLore.add(MenuIcons.kv("Current", "#1", ChatFormatting.GREEN));
        editorTuningLore.add(Component.empty());
        editorTuningLore.add(MenuIcons.plain("Stats:", ChatFormatting.GRAY));
        boolean hasTuningStats = false;
        for (TuningStat ts : TuningStat.values()) {
            int pts = bag.getTuningPoints(ts);
            if (pts > 0) {
                hasTuningStats = true;
                editorTuningLore.add(MenuIcons.statBonusLine(ts.getStat(), pts * ts.getPerPoint()));
            }
        }
        if (!hasTuningStats) {
            editorTuningLore.add(MenuIcons.plain("None", ChatFormatting.DARK_GRAY));
        }
        editorTuningLore.add(Component.empty());
        editorTuningLore.add(MenuIcons.plain("Left-click to change!", ChatFormatting.YELLOW));
        editorTuningLore.add(MenuIcons.plain("Right-click to clear!", ChatFormatting.YELLOW));
        gui.setSlot(33, MenuIcons.button(Items.COMPARATOR, "Stats Tuning Slot", ChatFormatting.GREEN, editorTuningLore));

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
                        MenuIcons.plain("Want to feel a more personal", ChatFormatting.GRAY),
                        MenuIcons.plain("connection with your loadout slot?", ChatFormatting.GRAY),
                        MenuIcons.plain("Give it a name!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Current Name", preset.name(), ChatFormatting.GREEN),
                        Component.empty(),
                        MenuIcons.plain("Click to rename!", ChatFormatting.YELLOW)
                )
        ));

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static Component stackEntry(String label, ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return MenuIcons.kv(label, "None", ChatFormatting.DARK_GRAY);
        }
        return MenuIcons.line(
                MenuIcons.text(label + ": ", ChatFormatting.GRAY),
                stack.getHoverName().copy()
        );
    }

    private static Component petEntry(SkyblockProfile profile, Optional<String> activePetId) {
        if (activePetId.isEmpty()) {
            return MenuIcons.kv("Pet", "None", ChatFormatting.DARK_GRAY);
        }
        String petId = activePetId.get();
        Optional<PetStorage.PetRecord> matched = profile.getPetStorage().findPet(petId);
        if (matched.isEmpty()) {
            matched = profile.getPetStorage().getOwnedPets().stream()
                    .filter(p -> p.petTypeId().equalsIgnoreCase(petId))
                    .findFirst();
        }
        String typeId = matched.map(PetStorage.PetRecord::petTypeId).orElse(petId);
        int lvl = matched.map(PetsGui::currentLevel).orElse(PetsGui.maxLevel(typeId));
        ChatFormatting rarityColor = matched
                .map(p -> PetsGui.rarityColor(p.rarity()))
                .orElse(ChatFormatting.GOLD);
        return MenuIcons.line(
                MenuIcons.text("Pet: ", ChatFormatting.GRAY),
                MenuIcons.text("[Lvl " + lvl + "] ", ChatFormatting.GRAY),
                MenuIcons.text(PetsGui.displayName(typeId), rarityColor)
        );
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
