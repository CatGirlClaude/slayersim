package catgirlclaude.slayersim.items.armor;

import catgirlclaude.slayersim.items.DungeonFloor;
import catgirlclaude.slayersim.items.GemstoneSlot;
import catgirlclaude.slayersim.items.ItemCategory;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.ItemRequirement;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.items.WearableItem;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Skeleton Master Armor — Catacombs Dungeon Mob Armor (Floor II+ and Master Mode)
 * supporting variable Stat Boost (1–50%) and Floor of Origin scaling.
 */
public final class SkeletonMasterArmorItem implements SkyblockItem, WearableItem {

    public static final String SET_ID = "SKELETON_MASTER";
    private static final int LEATHER_COLOR = 0xFF6B0B;
    private static final List<DungeonFloor> OBTAINABLE_FLOORS = List.of(
            DungeonFloor.F2,
            DungeonFloor.F3,
            DungeonFloor.F4,
            DungeonFloor.F5,
            DungeonFloor.F6,
            DungeonFloor.F7,
            DungeonFloor.M5,
            DungeonFloor.M6,
            DungeonFloor.M7
    );

    private final String skyblockId;
    private final String displayName;
    private final Item vanillaItem;
    private final ItemCategory category;
    private final StatBlock baseStats;

    private SkeletonMasterArmorItem(
            String skyblockId,
            String displayName,
            Item vanillaItem,
            ItemCategory category,
            StatBlock baseStats
    ) {
        this.skyblockId = skyblockId;
        this.displayName = displayName;
        this.vanillaItem = vanillaItem;
        this.category = category;
        this.baseStats = baseStats;
    }

    public static SkeletonMasterArmorItem helmet() {
        return create("SKELETON_MASTER_HELMET", "Skeleton Master Helmet", Items.LEATHER_HELMET, ItemCategory.HELMET, 105, 55);
    }

    public static SkeletonMasterArmorItem chestplate() {
        return create("SKELETON_MASTER_CHESTPLATE", "Skeleton Master Chestplate", Items.LEATHER_CHESTPLATE, ItemCategory.CHESTPLATE, 150, 80);
    }

    public static SkeletonMasterArmorItem leggings() {
        return create("SKELETON_MASTER_LEGGINGS", "Skeleton Master Leggings", Items.LEATHER_LEGGINGS, ItemCategory.LEGGINGS, 130, 65);
    }

    public static SkeletonMasterArmorItem boots() {
        return create("SKELETON_MASTER_BOOTS", "Skeleton Master Boots", Items.LEATHER_BOOTS, ItemCategory.BOOTS, 95, 45);
    }

    private static SkeletonMasterArmorItem create(
            String id,
            String name,
            Item vanillaItem,
            ItemCategory category,
            double hp,
            double def
    ) {
        StatBlock stats = StatBlock.builder()
                .set(Stat.HEALTH, hp)
                .set(Stat.DEFENSE, def)
                .set(Stat.CRIT_CHANCE, 15)
                .set(Stat.CRIT_DAMAGE, 45)
                .build();
        return new SkeletonMasterArmorItem(id, name, vanillaItem, category, stats);
    }

    @Override
    public String getSkyblockId() {
        return skyblockId;
    }

    @Override
    public String getDisplayName() {
        return displayName;
    }

    @Override
    public Item getVanillaItem() {
        return vanillaItem;
    }

    @Override
    public Rarity getBaseRarity() {
        return Rarity.EPIC;
    }

    @Override
    public ItemCategory getCategory() {
        return category;
    }

    @Override
    public String getCategorySubtitle() {
        return "DUNGEON " + category.getDisplayName();
    }

    @Override
    public StatBlock getBaseStats() {
        return baseStats;
    }

    @Override
    public StatBlock getBaseStatsForFloor(DungeonFloor floor) {
        if (floor == null) {
            return baseStats;
        }
        int offset = Math.max(0, floor.getTier() - DungeonFloor.F2.getTier());
        if (offset == 0) {
            return baseStats;
        }
        double floorMult = 1.0 + 0.10 * offset;
        StatBlock.Builder builder = StatBlock.builder();
        for (Map.Entry<Stat, Double> entry : baseStats.toMap().entrySet()) {
            double val = entry.getValue();
            if (Math.abs(val) > 1e-6) {
                builder.set(entry.getKey(), Math.round(val * floorMult * 10.0) / 10.0);
            }
        }
        return builder.build();
    }

    @Override
    public String getSetId() {
        return SET_ID;
    }

    @Override
    public boolean isDungeonMobArmor() {
        return true;
    }

    @Override
    public List<DungeonFloor> getObtainableDungeonFloors() {
        return OBTAINABLE_FLOORS;
    }

    @Override
    public Integer getLeatherColor() {
        return LEATHER_COLOR;
    }

    @Override
    public List<GemstoneSlot.GemstoneSlotType> getGemstoneSlotTypes() {
        return List.of(GemstoneSlot.GemstoneSlotType.COMBAT);
    }

    @Override
    public List<Component> getExtraLore(ItemData data) {
        List<Component> lines = new ArrayList<>();
        lines.add(MenuIcons.plain("Increase the damage you deal with", ChatFormatting.GRAY));
        lines.add(MenuIcons.line(
                MenuIcons.text("arrows by ", ChatFormatting.GRAY),
                MenuIcons.text("5%", ChatFormatting.RED),
                MenuIcons.text(".", ChatFormatting.GRAY)
        ));
        if (category == ItemCategory.CHESTPLATE) {
            lines.add(MenuIcons.plain("Your bows don't consume arrows.", ChatFormatting.GRAY));
        }
        lines.add(MenuIcons.line(
                MenuIcons.text("Full Set Bonus: Skeleton Master ", ChatFormatting.GOLD),
                MenuIcons.text("(0/4)", ChatFormatting.GRAY)
        ));
        lines.add(MenuIcons.plain("Increase the damage you deal with", ChatFormatting.GRAY));
        lines.add(MenuIcons.line(
                MenuIcons.text("arrows by ", ChatFormatting.GRAY),
                MenuIcons.text("25%", ChatFormatting.RED),
                MenuIcons.text(".", ChatFormatting.GRAY)
        ));
        lines.add(Component.empty());
        lines.add(MenuIcons.plain("This item is Undead " + SkyblockIcons.UNDEAD + "!", ChatFormatting.DARK_GREEN));
        return lines;
    }

    private static final List<ItemRequirement> REQUIREMENTS = List.of(
            ItemRequirement.skill(SkillType.DUNGEONEERING, 12)
    );

    @Override
    public List<ItemRequirement> getRequirements(ItemData data) {
        return REQUIREMENTS;
    }

    @Override
    public List<Component> getRequirementLore(ItemData data) {
        return List.of(
                MenuIcons.line(
                        MenuIcons.text(SkyblockIcons.HEART_EXCLAMATION + " ", ChatFormatting.DARK_RED),
                        MenuIcons.text("Requires Catacombs Skill 12.", ChatFormatting.RED)
                )
        );
    }
}
