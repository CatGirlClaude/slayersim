package catgirlclaude.slayersim.items.utility;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.AbilityItem;
import catgirlclaude.slayersim.items.ItemCategory;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.pets.PetStatCalculator;
import catgirlclaude.slayersim.stats.PlayerBuffManager;
import catgirlclaude.slayersim.stats.PlayerVitals;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Hypixel SkyBlock God Potion ({@code GOD_POTION_2}) — grants 31 positive potion effects
 * for 12h base duration, scaling with Alchemy (+2% per level up to Lv 50) and the player's
 * highest-level Legendary Parrot Pet (+0.2% per level).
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
            List.of()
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
    public String getCategorySubtitle() {
        return "";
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
    public boolean renderAbilitiesInLore() {
        return false;
    }

    @Override
    public boolean hasProfileDependentLore() {
        return true;
    }

    @Override
    public List<Component> getExtraLore(ItemData data) {
        return getExtraLore(data, null);
    }

    @Override
    public List<Component> getExtraLore(ItemData data, SkyblockProfile profile) {
        int alchemyLevel = profile != null ? Math.clamp(profile.getSkillLevel(SkillType.ALCHEMY), 0, 50) : 0;
        double parrotMult = profile != null ? PetStatCalculator.getGodPotionParrotMultiplier(profile) : 1.0;
        long totalTicks = computeDurationTicks(alchemyLevel, parrotMult);
        long alchemyTicks = Math.round(BASE_DURATION_TICKS * (0.02 * alchemyLevel));

        List<Component> lore = new ArrayList<>();
        lore.add(MenuIcons.plain("Consume this potion to receive an", ChatFormatting.GRAY));
        lore.add(MenuIcons.line(
                MenuIcons.text("assortment of positive ", ChatFormatting.GRAY),
                MenuIcons.text("potion effects", ChatFormatting.LIGHT_PURPLE),
                MenuIcons.text("!", ChatFormatting.GRAY)
        ));
        lore.add(Component.empty());
        lore.add(MenuIcons.line(
                MenuIcons.text("Duration: ", ChatFormatting.GRAY),
                MenuIcons.text(formatGodPotionDuration(totalTicks), ChatFormatting.GREEN)
        ));
        lore.add(MenuIcons.line(
                MenuIcons.text("  +12h ", ChatFormatting.GREEN),
                MenuIcons.text("Default", ChatFormatting.GRAY)
        ));
        if (alchemyLevel > 0) {
            lore.add(MenuIcons.line(
                    MenuIcons.text("  +" + formatGodPotionDuration(alchemyTicks) + " ", ChatFormatting.GREEN),
                    MenuIcons.text("Alchemy Level", ChatFormatting.AQUA)
            ));
        }
        if (parrotMult > 1.0001) {
            lore.add(MenuIcons.line(
                    MenuIcons.text("  " + formatParrotMultiplier(parrotMult) + " ", ChatFormatting.GREEN),
                    MenuIcons.text("Parrot Pet", ChatFormatting.GOLD)
            ));
        }
        lore.add(Component.empty());
        lore.add(MenuIcons.plain("The duration of God Potions can be stacked!", ChatFormatting.GRAY));
        lore.add(Component.empty());
        lore.add(MenuIcons.plain("Right-click to consume!", ChatFormatting.YELLOW));
        return lore;
    }

    public static String formatGodPotionDuration(long ticks) {
        long totalMinutes = Math.round(Math.max(0L, ticks) / 1200.0);
        long hours = totalMinutes / 60L;
        long minutes = totalMinutes % 60L;
        if (hours > 0L && minutes > 0L) {
            return hours + "h " + minutes + "m";
        }
        if (hours > 0L) {
            return hours + "h";
        }
        return minutes + "m";
    }

    public static String formatParrotMultiplier(double multiplier) {
        String s = String.format(Locale.ROOT, "%.3f", multiplier);
        int end = s.length();
        while (end > 0 && s.charAt(end - 1) == '0') {
            end--;
        }
        if (end > 0 && s.charAt(end - 1) == '.') {
            end--;
        }
        return "x" + s.substring(0, end);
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
        PlayerBuffManager.syncVanillaEffects(player, profile);

        double absorption = PlayerBuffManager.getConsumeAbsorptionAmount(profile);
        if (absorption > 0.0) {
            StatBlock stats = StatPipeline.getStats(player);
            PlayerVitals.State vitals = PlayerVitals.getOrCreate(player, stats);
            vitals.setAbsorption(Math.max(vitals.getAbsorption(), absorption));
        }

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
