package catgirlclaude.slayersim.items.utility;

import catgirlclaude.slayersim.items.AbilityItem;
import catgirlclaude.slayersim.items.ItemCategory;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.stats.PlayerBuffManager;
import catgirlclaude.slayersim.stats.StatBlock;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Wand of Atonement — SkyBlock healing wand (170 HP/s for 7s, scaled by Vitality).
 */
public final class WandOfAtonementItem implements SkyblockItem, AbilityItem {

    public static final String ID = "WAND_OF_ATONEMENT";

    private static final AbilityDefinition HUGE_HEAL = new AbilityDefinition(
            "Huge Heal",
            AbilityTrigger.RIGHT_CLICK,
            240.0,
            0,
            20,
            List.of(
                    "Heal 170 Health per second for 7s.",
                    "Wand heals do not stack with other wands."
            )
    );

    @Override
    public String getSkyblockId() {
        return ID;
    }

    @Override
    public String getDisplayName() {
        return "Wand of Atonement";
    }

    @Override
    public Item getVanillaItem() {
        return Items.STICK;
    }

    @Override
    public Rarity getBaseRarity() {
        return Rarity.LEGENDARY;
    }

    @Override
    public ItemCategory getCategory() {
        return ItemCategory.WAND;
    }

    @Override
    public StatBlock getBaseStats() {
        return StatBlock.empty();
    }

    @Override
    public boolean hasGlint() {
        return true;
    }

    @Override
    public List<AbilityDefinition> getAbilities(ItemData data) {
        return List.of(HUGE_HEAL);
    }

    @Override
    public boolean onAbilityUse(ServerPlayer player, ItemStack stack, ItemData data, AbilityDefinition ability) {
        long now = player.level().getServer().getTickCount();
        PlayerBuffManager.addHealOverTime(player.getUUID(), "wand_heal", 170.0, now, 140L);
        player.level().playSound(
                null,
                player.getX(), player.getY(), player.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP,
                SoundSource.PLAYERS,
                0.7f, 1.4f
        );
        return true;
    }
}
