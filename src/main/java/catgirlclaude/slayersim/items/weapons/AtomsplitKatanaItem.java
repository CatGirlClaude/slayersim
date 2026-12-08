package catgirlclaude.slayersim.items.weapons;

import catgirlclaude.slayersim.items.AbilityItem;
import catgirlclaude.slayersim.items.GemstoneSlot;
import catgirlclaude.slayersim.items.ItemCategory;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.ItemRequirement;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.items.WeaponItem;
import catgirlclaude.slayersim.slayer.SlayerType;
import catgirlclaude.slayersim.stats.PlayerBuffManager;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatModifier;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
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
 * Atomsplit Katana — Enderman Slayer tier VI weapon (+300% Enderman damage, Soulcry +400 Ferocity).
 */
public final class AtomsplitKatanaItem implements SkyblockItem, WeaponItem, AbilityItem {

    public static final String ID = "ATOMSPLIT_KATANA";
    private static final Identifier ITEM_MODEL = Identifier.fromNamespaceAndPath(
            "hypixel_skyblock", "item/slayer/enderman/weapons/katanas/atomsplit_katana");

    private static final StatBlock BASE_STATS = StatBlock.builder()
            .set(Stat.DAMAGE, 305.0)
            .set(Stat.STRENGTH, 100.0)
            .set(Stat.CRIT_DAMAGE, 50.0)
            .set(Stat.INTELLIGENCE, 300.0)
            .build();

    private static final AbilityDefinition SOULCRY = new AbilityDefinition(
            "Soulcry",
            AbilityTrigger.RIGHT_CLICK,
            200.0,
            2,
            80,
            List.of(
                    MenuIcons.line(
                            MenuIcons.text("Gain ", ChatFormatting.GRAY),
                            MenuIcons.text("+400" + SkyblockIcons.FEROCITY + " Ferocity ", ChatFormatting.RED),
                            MenuIcons.text("against Endermen for ", ChatFormatting.GRAY),
                            MenuIcons.text("4s", ChatFormatting.GREEN)
                    )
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
        return Items.BLAZE_ROD;
    }

    @Override
    public Identifier getItemModelId() {
        return ITEM_MODEL;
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
    public String getCategorySubtitle() {
        return "SLAYER SWORD";
    }

    @Override
    public StatBlock getBaseStats() {
        return BASE_STATS;
    }

    @Override
    public List<GemstoneSlot.GemstoneSlotType> getGemstoneSlotTypes() {
        return List.of(
                GemstoneSlot.GemstoneSlotType.JASPER,
                GemstoneSlot.GemstoneSlotType.SAPPHIRE,
                GemstoneSlot.GemstoneSlotType.SAPPHIRE
        );
    }

    @Override
    public List<Component> getExtraLore(ItemData data) {
        return List.of(
                MenuIcons.line(
                        MenuIcons.text("Deal ", ChatFormatting.GRAY),
                        MenuIcons.text("+300% ", ChatFormatting.GREEN),
                        MenuIcons.text("damage to Endermen.", ChatFormatting.GRAY)
                ),
                MenuIcons.line(
                        MenuIcons.text("Receive ", ChatFormatting.GRAY),
                        MenuIcons.text("12% ", ChatFormatting.GREEN),
                        MenuIcons.text("less damage from", ChatFormatting.GRAY)
                ),
                MenuIcons.plain("Endermen when held.", ChatFormatting.GRAY),
                MenuIcons.line(
                        MenuIcons.text("Gain ", ChatFormatting.GRAY),
                        MenuIcons.text("+45" + SkyblockIcons.WISDOM + " Combat Wisdom", ChatFormatting.DARK_AQUA),
                        MenuIcons.text(" against", ChatFormatting.GRAY)
                ),
                MenuIcons.plain("Endermen.", ChatFormatting.GRAY)
        );
    }

    private static final List<ItemRequirement> REQUIREMENTS = List.of(
            ItemRequirement.slayer(SlayerType.ENDERMAN, 6)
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
                        MenuIcons.text("Enderman Slayer 6", ChatFormatting.DARK_PURPLE),
                        MenuIcons.text(".", ChatFormatting.RED)
                )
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
