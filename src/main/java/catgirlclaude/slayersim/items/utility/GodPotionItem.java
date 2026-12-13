package catgirlclaude.slayersim.items.utility;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.AbilityItem;
import catgirlclaude.slayersim.items.ItemCategory;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.pets.PetStatCalculator;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.TabListManager;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Hypixel SkyBlock God Potion ({@code GOD_POTION_2}) — grants combat/gathering/misc stat buffs
 * plus ambient Fire Resistance, Night Vision, and Water Breathing. Duration scales with Alchemy
 * skill level (+2% per level up to Lv 50) and the player's highest-level Legendary Parrot Pet
 * (+0.2% per level).
 */
public final class GodPotionItem implements SkyblockItem, AbilityItem {

    public static final String ID = "GOD_POTION_2";
    public static final long BASE_DURATION_TICKS = 12L * 3_600L * 20L; // 12 hours = 864,000 ticks

    private static final AbilityDefinition DRINK_ABILITY = new AbilityDefinition(
            "Drink",
            AbilityTrigger.RIGHT_CLICK,
            0.0,
            0,
            10,
            0,
            List.of(
                    MenuIcons.plain("Consume this potion to gain a", ChatFormatting.GRAY),
                    MenuIcons.plain("massive boost to your stats!", ChatFormatting.GRAY)
            )
    );

    @Override
    public String getSkyblockId() {
        return ID;
    }

    @Override
    public String getDisplayName() {
        return "God Potion";
    }

    @Override
    public Item getVanillaItem() {
        return Items.PLAYER_HEAD;
    }

    @Override
    public String getSkullTextureHash() {
        return MenuIcons.TEX_GOD_POTION;
    }

    @Override
    public Rarity getBaseRarity() {
        return Rarity.SPECIAL;
    }

    @Override
    public ItemCategory getCategory() {
        return ItemCategory.MISC;
    }

    @Override
    public boolean isStackable() {
        return false;
    }

    @Override
    public ItemStack createItemStack(ItemData data) {
        ItemStack stack = SkyblockItem.super.createItemStack(data);
        stack.set(DataComponents.MAX_STACK_SIZE, 1);
        return stack;
    }

    @Override
    public boolean hasGlint() {
        return true;
    }

    @Override
    public StatBlock getBaseStats() {
        return StatBlock.empty();
    }

    @Override
    public List<AbilityDefinition> getAbilities(ItemData data) {
        return List.of(DRINK_ABILITY);
    }

    @Override
    public List<Component> getExtraLore(ItemData data) {
        return List.of(
                MenuIcons.plain("Grants a huge bundle of positive", ChatFormatting.GRAY),
                MenuIcons.plain("potion effects for 12+ hours.", ChatFormatting.GRAY),
                Component.empty(),
                MenuIcons.line(
                        MenuIcons.text("Duration scales with ", ChatFormatting.GRAY),
                        MenuIcons.text("Alchemy", ChatFormatting.GREEN),
                        MenuIcons.text(" & ", ChatFormatting.GRAY),
                        MenuIcons.text("Parrot Pet", ChatFormatting.GOLD),
                        MenuIcons.text(".", ChatFormatting.GRAY)
                )
        );
    }

    /**
     * Computes God Potion duration in server ticks:
     * {@code 864,000 * (1 + 0.02 * clamp(alchemyLevel, 0, 50)) * parrotMultiplier}.
     */
    public static long computeDurationTicks(int alchemyLevel, double parrotMultiplier) {
        double alchemyMult = 1.0 + 0.02 * Math.clamp(alchemyLevel, 0, 50);
        double safeParrot = Math.max(1.0, parrotMultiplier);
        return Math.round(BASE_DURATION_TICKS * alchemyMult * safeParrot);
    }

    @Override
    public boolean onAbilityUse(ServerPlayer player, ItemStack stack, ItemData data, AbilityDefinition ability) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        int alchemyLevel = profile.getSkillLevel(SkillType.ALCHEMY);
        double parrotMult = PetStatCalculator.getGodPotionParrotMultiplier(profile);
        long grantedTicks = computeDurationTicks(alchemyLevel, parrotMult);

        profile.addGodPotionTicks(grantedTicks);
        stack.shrink(1);
        player.getInventory().setChanged();
        player.inventoryMenu.sendAllDataToRemote();
        StatPipeline.invalidate(player.getUUID());

        player.level().playSound(
                null,
                player.getX(), player.getY(), player.getZ(),
                SoundEvents.GENERIC_DRINK.value(),
                SoundSource.PLAYERS,
                0.9f, 1.15f
        );
        player.level().playSound(
                null,
                player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_LEVELUP,
                SoundSource.PLAYERS,
                0.7f, 1.35f
        );
        player.sendSystemMessage(Component.literal("GOD POT! ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                .append(Component.literal("You now have ").withStyle(ChatFormatting.YELLOW))
                .append(Component.literal(TabListManager.formatEffectDuration(profile.getGodPotionRemainingTicks()))
                        .withStyle(ChatFormatting.GREEN))
                .append(Component.literal(" of potion effects!").withStyle(ChatFormatting.YELLOW)));
        return true;
    }
}
