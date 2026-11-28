package catgirlclaude.slayersim.data;

import catgirlclaude.slayersim.stats.MagicalPower;
import catgirlclaude.slayersim.stats.PlayerVitals;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Snapshot of a complete SkyBlock Sandbox loadout: worn armor, 4 equipment slots,
 * hotbar slots 0..7 (never touching locked slot 8), Magical Power, Power Stone,
 * Tuning Points, Combat XP, and active Pet ID.
 */
public record LoadoutPreset(
        String name,
        List<ItemStack> armor,
        List<ItemStack> equipment,
        List<ItemStack> hotbar,
        int magicalPower,
        String powerStone,
        Map<String, Integer> tuningPoints,
        double combatXp,
        Optional<String> activePetId
) {
    public static final int HOTBAR_CAPTURE_SLOTS = 8; // Slots 0..7; slot 8 is locked SkyBlock Menu

    public static final Codec<LoadoutPreset> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("name").forGetter(LoadoutPreset::name),
            ItemStack.OPTIONAL_CODEC.listOf().optionalFieldOf("armor", List.of()).forGetter(LoadoutPreset::armor),
            ItemStack.OPTIONAL_CODEC.listOf().optionalFieldOf("equipment", List.of()).forGetter(LoadoutPreset::equipment),
            ItemStack.OPTIONAL_CODEC.listOf().optionalFieldOf("hotbar", List.of()).forGetter(LoadoutPreset::hotbar),
            Codec.INT.optionalFieldOf("magical_power", 0).forGetter(LoadoutPreset::magicalPower),
            Codec.STRING.optionalFieldOf("power_stone", "hurtful").forGetter(LoadoutPreset::powerStone),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("tuning_points", Map.of()).forGetter(LoadoutPreset::tuningPoints),
            Codec.DOUBLE.optionalFieldOf("combat_xp", 0.0).forGetter(LoadoutPreset::combatXp),
            Codec.STRING.optionalFieldOf("active_pet_id").forGetter(LoadoutPreset::activePetId)
    ).apply(instance, LoadoutPreset::new));

    public LoadoutPreset {
        armor = copyStacks(armor, EquipmentStorage.ARMOR_PIECES);
        equipment = copyStacks(equipment, EquipmentStorage.EQUIPMENT_SLOTS);
        hotbar = copyStacks(hotbar, HOTBAR_CAPTURE_SLOTS);
        powerStone = powerStone == null ? "hurtful" : powerStone;
        tuningPoints = tuningPoints == null ? Map.of() : Map.copyOf(tuningPoints);
        activePetId = activePetId == null ? Optional.empty() : activePetId;
    }

    public static LoadoutPreset capture(String name, ServerPlayer player, SkyblockProfile profile) {
        List<ItemStack> armor = new ArrayList<>(EquipmentStorage.ARMOR_PIECES);
        for (int i = 0; i < EquipmentStorage.ARMOR_PIECES; i++) {
            armor.add(player.getItemBySlot(EquipmentStorage.ARMOR_SLOTS[i]).copy());
        }

        EquipmentStorage eq = profile.getEquipmentStorage();
        List<ItemStack> equipment = new ArrayList<>(EquipmentStorage.EQUIPMENT_SLOTS);
        for (EquipmentStorage.EquipmentSlotType type : EquipmentStorage.EquipmentSlotType.values()) {
            equipment.add(eq.getEquipment(type).copy());
        }

        List<ItemStack> hotbar = new ArrayList<>(HOTBAR_CAPTURE_SLOTS);
        for (int i = 0; i < HOTBAR_CAPTURE_SLOTS; i++) {
            hotbar.add(player.getInventory().getItem(i).copy());
        }

        AccessoryBag bag = profile.getAccessoryBag();
        return new LoadoutPreset(
                name,
                armor,
                equipment,
                hotbar,
                MagicalPower.computeEffectiveMp(bag),
                bag.getSelectedPowerStone(),
                bag.getTuningPoints(),
                profile.getCombatXp(),
                profile.getPetStorage().getActivePetId()
        );
    }

    public void apply(ServerPlayer player, SkyblockProfile profile) {
        for (int i = 0; i < EquipmentStorage.ARMOR_PIECES; i++) {
            player.setItemSlot(EquipmentStorage.ARMOR_SLOTS[i], armor.get(i).copy());
        }

        EquipmentStorage eq = profile.getEquipmentStorage();
        eq.setEquippedWardrobeSlot(-1);
        EquipmentStorage.EquipmentSlotType[] eqTypes = EquipmentStorage.EquipmentSlotType.values();
        for (int i = 0; i < eqTypes.length; i++) {
            eq.setEquipment(eqTypes[i], equipment.get(i).copy());
        }

        for (int i = 0; i < HOTBAR_CAPTURE_SLOTS; i++) {
            player.getInventory().setItem(i, hotbar.get(i).copy());
        }

        AccessoryBag bag = profile.getAccessoryBag();
        bag.setSandboxMagicalPowerOverride(magicalPower);
        bag.setSelectedPowerStone(powerStone);
        bag.replaceTuningPoints(tuningPoints);

        profile.setCombatXp(combatXp);
        profile.getPetStorage().setActivePetId(activePetId.orElse(null));
        profile.markDirty();

        StatPipeline.invalidate(player.getUUID());
        StatBlock stats = StatPipeline.getStats(player);
        PlayerVitals.getOrCreate(player, stats).resetToFull(stats);
    }

    public int countNonEmptyArmor() {
        return (int) armor.stream().filter(s -> !s.isEmpty()).count();
    }

    public int countNonEmptyEquipment() {
        return (int) equipment.stream().filter(s -> !s.isEmpty()).count();
    }

    public int countNonEmptyHotbar() {
        return (int) hotbar.stream().filter(s -> !s.isEmpty()).count();
    }

    private static List<ItemStack> copyStacks(List<ItemStack> source, int size) {
        List<ItemStack> out = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            ItemStack s = (source != null && i < source.size()) ? source.get(i) : ItemStack.EMPTY;
            out.add(s == null ? ItemStack.EMPTY : s.copy());
        }
        return List.copyOf(out);
    }
}
