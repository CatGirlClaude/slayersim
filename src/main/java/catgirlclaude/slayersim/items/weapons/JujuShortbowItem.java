package catgirlclaude.slayersim.items.weapons;

import catgirlclaude.slayersim.items.BowItem;
import catgirlclaude.slayersim.items.GemstoneSlot;
import catgirlclaude.slayersim.items.ItemCategory;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.ItemRequirement;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.slayer.SlayerType;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Juju Shortbow — Enderman Slayer tier V shortbow that fires instantly,
 * hits 3 mobs on impact, and can damage Endermen.
 */
public final class JujuShortbowItem implements SkyblockItem, BowItem {

    public static final String ID = "JUJU_SHORTBOW";
    private static final Identifier ITEM_MODEL = Identifier.fromNamespaceAndPath(
            "hypixel_skyblock", "item/slayer/enderman/weapons/juju_shortbow");
    public static final int BASE_SHOT_COOLDOWN_TICKS = 10;

    private static final StatBlock BASE_STATS = StatBlock.builder()
            .set(Stat.DAMAGE, 310.0)
            .set(Stat.STRENGTH, 40.0)
            .set(Stat.CRIT_CHANCE, 10.0)
            .set(Stat.CRIT_DAMAGE, 110.0)
            .build();

    @Override
    public String getSkyblockId() {
        return ID;
    }

    @Override
    public String getDisplayName() {
        return "Juju Shortbow";
    }

    @Override
    public Item getVanillaItem() {
        return Items.BOW;
    }

    @Override
    public Identifier getItemModelId() {
        return ITEM_MODEL;
    }

    @Override
    public Rarity getBaseRarity() {
        return Rarity.EPIC;
    }

    @Override
    public ItemCategory getCategory() {
        return ItemCategory.SHORTBOW;
    }

    @Override
    public String getCategorySubtitle() {
        return "BOW";
    }

    @Override
    public StatBlock getBaseStats() {
        return BASE_STATS;
    }

    @Override
    public List<GemstoneSlot.GemstoneSlotType> getGemstoneSlotTypes() {
        return List.of(GemstoneSlot.GemstoneSlotType.COMBAT);
    }

    @Override
    public boolean isShortbow() {
        return true;
    }

    @Override
    public int getShotCooldownTicks() {
        return BASE_SHOT_COOLDOWN_TICKS;
    }

    @Override
    public List<Component> getStatBlockExtraLines(ItemData data) {
        return List.of(
                MenuIcons.line(
                        MenuIcons.text("Shot Cooldown: ", ChatFormatting.GRAY),
                        MenuIcons.text("0.5s", ChatFormatting.GREEN)
                )
        );
    }

    @Override
    public List<Component> getExtraLore(ItemData data) {
        return List.of(
                MenuIcons.line(
                        MenuIcons.text("Hits ", ChatFormatting.GRAY),
                        MenuIcons.text("3 ", ChatFormatting.RED),
                        MenuIcons.text("mobs on impact.", ChatFormatting.GRAY)
                ),
                MenuIcons.plain("Can damage endermen.", ChatFormatting.GRAY),
                Component.empty(),
                MenuIcons.plain("Shortbow: Instantly shoots!", ChatFormatting.DARK_PURPLE)
        );
    }

    private static final List<ItemRequirement> REQUIREMENTS = List.of(
            ItemRequirement.slayer(SlayerType.ENDERMAN, 5)
    );

    @Override
    public List<ItemRequirement> getRequirements(ItemData data) {
        return REQUIREMENTS;
    }

    @Override
    public List<Component> getRequirementLore(ItemData data) {
        return List.of(
                MenuIcons.line(
                        MenuIcons.text(SkyblockIcons.SKULL + " ", ChatFormatting.DARK_RED),
                        MenuIcons.text("Requires ", ChatFormatting.RED),
                        MenuIcons.text("Enderman Slayer 5", ChatFormatting.DARK_PURPLE),
                        MenuIcons.text(".", ChatFormatting.RED)
                )
        );
    }
}
