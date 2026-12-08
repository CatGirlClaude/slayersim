package catgirlclaude.slayersim.items.utility;

import catgirlclaude.slayersim.items.AbilityItem;
import catgirlclaude.slayersim.items.ItemCategory;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.ItemRequirement;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.slayer.SlayerType;
import catgirlclaude.slayersim.stats.PlayerBuffManager;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Wand of Atonement — SkyBlock healing wand (120 HP/s for 6s, scaled by Vitality).
 */
public final class WandOfAtonementItem implements SkyblockItem, AbilityItem {

    public static final String ID = "WAND_OF_ATONEMENT";
    private static final Identifier ITEM_MODEL = Identifier.fromNamespaceAndPath(
            "hypixel_skyblock", "item/slayer/zombie/wands/wand_of_atonement");

    private static final AbilityDefinition HUGE_HEAL = new AbilityDefinition(
            "Huge Heal",
            AbilityTrigger.RIGHT_CLICK,
            0.0,
            0,
            25,
            20,
            List.of(
                    MenuIcons.line(
                            MenuIcons.text("Heal ", ChatFormatting.GRAY),
                            MenuIcons.text("120" + SkyblockIcons.Unicode.HEALTH + " ", ChatFormatting.RED),
                            MenuIcons.text("per second for 6s.", ChatFormatting.GRAY)
                    ),
                    MenuIcons.plain("Wand heals don't stack.", ChatFormatting.DARK_GRAY)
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
    public Identifier getItemModelId() {
        return ITEM_MODEL;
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

    private static final List<ItemRequirement> REQUIREMENTS = List.of(
            ItemRequirement.slayer(SlayerType.ZOMBIE, 7)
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
                        MenuIcons.text("Zombie Slayer 7", ChatFormatting.DARK_PURPLE),
                        MenuIcons.text(".", ChatFormatting.RED)
                )
        );
    }

    @Override
    public boolean onAbilityUse(ServerPlayer player, ItemStack stack, ItemData data, AbilityDefinition ability) {
        long now = player.level().getServer().getTickCount();
        PlayerBuffManager.addHealOverTime(player.getUUID(), "wand_heal", 120.0, now, 120L);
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
