package catgirlclaude.slayersim.items.weapons;

import catgirlclaude.slayersim.items.AbilityItem;
import catgirlclaude.slayersim.items.GemstoneSlot;
import catgirlclaude.slayersim.items.ItemCategory;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.items.WeaponItem;
import catgirlclaude.slayersim.stats.PlayerBuffManager;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatModifier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Atomsplit Katana — Enderman Slayer tier VII weapon (+300% Enderman damage, Soulcry +400 Ferocity).
 */
public final class AtomsplitKatanaItem implements SkyblockItem, WeaponItem, AbilityItem {

    public static final String ID = "ATOMSPLIT_KATANA";

    private static final StatBlock BASE_STATS = StatBlock.builder()
            .set(Stat.DAMAGE, 245.0)
            .set(Stat.STRENGTH, 100.0)
            .set(Stat.CRIT_DAMAGE, 30.0)
            .set(Stat.INTELLIGENCE, 300.0)
            .build();

    private static final AbilityDefinition SOULCRY = new AbilityDefinition(
            "Soulcry",
            AbilityTrigger.RIGHT_CLICK,
            200.0,
            1,
            80,
            List.of(
                    "Gain +400 Ferocity against Endermen for 4s.",
                    "Deals +300% damage to Endermen."
            )
    );

    @Override
    public String getSkyblockId() {
        return ID;
    }

    @Override
    public String getDisplayName() {
        return "Atomsplit Katana";
    }

    @Override
    public Item getVanillaItem() {
        return Items.DIAMOND_SWORD;
    }

    @Override
    public Rarity getBaseRarity() {
        return Rarity.LEGENDARY;
    }

    @Override
    public ItemCategory getCategory() {
        return ItemCategory.SWORD;
    }

    @Override
    public StatBlock getBaseStats() {
        return BASE_STATS;
    }

    @Override
    public List<GemstoneSlot.GemstoneSlotType> getGemstoneSlotTypes() {
        return List.of(GemstoneSlot.GemstoneSlotType.JASPER, GemstoneSlot.GemstoneSlotType.COMBAT);
    }

    @Override
    public List<Component> getExtraLore(ItemData data) {
        return List.of(
                Component.literal("Deal +300% damage to Endermen.")
                        .setStyle(Style.EMPTY.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("Receive 12% less damage from Endermen when held.")
                        .setStyle(Style.EMPTY.withItalic(false).withColor(ChatFormatting.GRAY))
        );
    }

    @Override
    public double getBonusAdditiveDamagePercent(ServerPlayer attacker, LivingEntity target, ItemData data) {
        if (target instanceof EnderMan) {
            return 300.0;
        }
        return 0.0;
    }

    @Override
    public List<AbilityDefinition> getAbilities(ItemData data) {
        return List.of(SOULCRY);
    }

    @Override
    public boolean onAbilityUse(ServerPlayer player, ItemStack stack, ItemData data, AbilityDefinition ability) {
        long expiresAt = player.level().getServer().getTickCount() + 80L;
        PlayerBuffManager.addStatBuff(
                player.getUUID(),
                "soulcry_ferocity",
                Stat.FEROCITY,
                400.0,
                StatModifier.ModifierType.FLAT,
                expiresAt
        );
        player.level().playSound(
                null,
                player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENDERMAN_SCREAM,
                SoundSource.PLAYERS,
                0.6f, 1.5f
        );
        return true;
    }
}
