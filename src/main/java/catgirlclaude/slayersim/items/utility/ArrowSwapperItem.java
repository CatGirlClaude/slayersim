package catgirlclaude.slayersim.items.utility;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.QuiverStorage;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.AbilityItem;
import catgirlclaude.slayersim.items.ArrowType;
import catgirlclaude.slayersim.items.ItemCategory;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import catgirlclaude.slayersim.ui.menu.QuiverGui;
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
 * Arrow Swapper sold by Jax in the Hub — cycles the active arrow type in the player's Quiver.
 */
public final class ArrowSwapperItem implements SkyblockItem, AbilityItem {

    public static final String ID = "ARROW_SWAPPER";
    private static final Identifier ITEM_MODEL = Identifier.fromNamespaceAndPath(
            "hypixel_skyblock", "item/uncategorized/arrow_swapper");

    private static final AbilityDefinition PREVIOUS_ARROW = new AbilityDefinition(
            "Previous Arrow",
            AbilityTrigger.LEFT_CLICK,
            0.0,
            0,
            0,
            List.of(MenuIcons.plain("Select the previous arrow type in your quiver.", ChatFormatting.GRAY))
    );

    private static final AbilityDefinition NEXT_ARROW = new AbilityDefinition(
            "Next Arrow",
            AbilityTrigger.RIGHT_CLICK,
            0.0,
            0,
            0,
            List.of(MenuIcons.plain("Select the next arrow type in your quiver.", ChatFormatting.GRAY))
    );

    @Override
    public String getSkyblockId() {
        return ID;
    }

    @Override
    public String getDisplayName() {
        return "Arrow Swapper";
    }

    @Override
    public Item getVanillaItem() {
        return Items.PAPER;
    }

    @Override
    public Identifier getItemModelId() {
        return ITEM_MODEL;
    }

    @Override
    public Rarity getBaseRarity() {
        return Rarity.UNCOMMON;
    }

    @Override
    public ItemCategory getCategory() {
        return ItemCategory.MISC;
    }

    @Override
    public String getCategorySubtitle() {
        return "";
    }

    @Override
    public StatBlock getBaseStats() {
        return StatBlock.empty();
    }

    @Override
    public boolean isStackable() {
        return false;
    }

    @Override
    public boolean renderAbilitiesInLore() {
        return false;
    }

    @Override
    public List<Component> getExtraLore(ItemData data) {
        return List.of(
                MenuIcons.plain("Select the arrow type you want to", ChatFormatting.GRAY),
                MenuIcons.plain("take priority in your quiver.", ChatFormatting.GRAY),
                Component.empty(),
                MenuIcons.line(
                        MenuIcons.text("Selected: ", ChatFormatting.GREEN),
                        MenuIcons.text("None", ChatFormatting.RED)
                ),
                Component.empty(),
                MenuIcons.plain("Left-click: Previous arrow", ChatFormatting.YELLOW),
                MenuIcons.plain("Right-click: Next arrow", ChatFormatting.YELLOW)
        );
    }

    @Override
    public List<AbilityDefinition> getAbilities(ItemData data) {
        return List.of(PREVIOUS_ARROW, NEXT_ARROW);
    }

    @Override
    public boolean onAbilityUse(ServerPlayer player, ItemStack stack, ItemData data, AbilityDefinition ability) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        QuiverStorage quiver = profile.getQuiverStorage();
        ArrowType next = ability.trigger() == AbilityTrigger.LEFT_CLICK
                ? QuiverGui.cyclePreviousOwnedArrow(quiver)
                : QuiverGui.cycleNextOwnedArrow(quiver);
        profile.markDirty();
        player.sendSystemMessage(MenuIcons.line(
                MenuIcons.text("Selected ", ChatFormatting.GREEN),
                MenuIcons.text(next.getDisplayName(), next.getRarity().getColor()),
                MenuIcons.text("!", ChatFormatting.GREEN)
        ));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.5f, 1.3f);
        return true;
    }
}
