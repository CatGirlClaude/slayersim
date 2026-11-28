package catgirlclaude.slayersim.items.weapons;

import catgirlclaude.slayersim.items.BowItem;
import catgirlclaude.slayersim.items.GemstoneSlot;
import catgirlclaude.slayersim.items.ItemCategory;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Juju Shortbow — Enderman Slayer tier V shortbow that fires instantly,
 * hits 3 mobs on impact, and can damage Endermen.
 */
public final class JujuShortbowItem implements SkyblockItem, BowItem {

    public static final String ID = "JUJU_SHORTBOW";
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
    public Rarity getBaseRarity() {
        return Rarity.EPIC;
    }

    @Override
    public ItemCategory getCategory() {
        return ItemCategory.SHORTBOW;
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
    public List<Component> getExtraLore(ItemData data) {
        return List.of(
                plain("Shot Cooldown: ", ChatFormatting.GRAY).append(plain("0.5s", ChatFormatting.GREEN)),
                Component.empty(),
                plain("Hits ", ChatFormatting.GRAY)
                        .append(plain("3 ", ChatFormatting.RED))
                        .append(plain("mobs on impact.", ChatFormatting.GRAY)),
                plain("Can damage endermen.", ChatFormatting.GRAY),
                Component.empty(),
                plain("Shortbow: Instantly shoots!", ChatFormatting.DARK_PURPLE),
                plain("Requires Enderman Slayer 5.", ChatFormatting.RED)
        );
    }

    private static net.minecraft.network.chat.MutableComponent plain(String text, ChatFormatting color) {
        return Component.literal(text).setStyle(Style.EMPTY.withItalic(false).withColor(color));
    }
}
