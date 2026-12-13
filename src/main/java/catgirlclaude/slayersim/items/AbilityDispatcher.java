package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.npc.NpcManager;
import catgirlclaude.slayersim.stats.PlayerVitals;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ActionBarManager;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Routes player click events on {@link AbilityItem}s with anti-double-click protection,
 * cooldown enforcement, Ultimate Wise Mana scaling, and Soulflow checks.
 */
public final class AbilityDispatcher {

    private static final Map<String, Long> LAST_TRIGGER_TICK = new ConcurrentHashMap<>();
    private static final Map<String, Long> COOLDOWNS = new ConcurrentHashMap<>();

    private AbilityDispatcher() {
    }

    public static void register() {
        UseItemCallback.EVENT.register((player, level, hand) -> {
            // Keep client PASS so MultiPlayerGameModeMixin.interactItem always sends ServerboundUseItemPacket
            if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer sp)) {
                return InteractionResult.PASS;
            }
            ItemStack stack = sp.getItemInHand(hand);
            if (NpcManager.wasInteractedThisTick(sp) || sp.containerMenu != sp.inventoryMenu) {
                return hasRightClickAbility(stack, sp.isShiftKeyDown()) ? InteractionResult.CONSUME : InteractionResult.PASS;
            }
            boolean handled = dispatch(sp, stack, resolveRightClick(sp));
            return handled ? InteractionResult.CONSUME : InteractionResult.PASS;
        });

        UseBlockCallback.EVENT.register((player, level, hand, hitResult) -> {
            if (hand != InteractionHand.MAIN_HAND) {
                return InteractionResult.PASS;
            }
            if (!player.isShiftKeyDown() && InteractionGuards.isRightClickInteractiveBlock(level, hitResult.getBlockPos())) {
                return InteractionResult.PASS;
            }
            ItemStack stack = player.getItemInHand(hand);
            if (level.isClientSide()) {
                return hasRightClickAbility(stack, player.isShiftKeyDown()) ? InteractionResult.CONSUME : InteractionResult.PASS;
            }
            if (!(player instanceof ServerPlayer sp)) {
                return InteractionResult.PASS;
            }
            if (NpcManager.wasInteractedThisTick(sp) || sp.containerMenu != sp.inventoryMenu) {
                return hasRightClickAbility(stack, sp.isShiftKeyDown()) ? InteractionResult.CONSUME : InteractionResult.PASS;
            }
            boolean handled = dispatch(sp, stack, resolveRightClick(sp));
            return handled ? InteractionResult.CONSUME : InteractionResult.PASS;
        });

        AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> {
            if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer sp)) {
                return InteractionResult.PASS;
            }
            boolean handled = dispatch(sp, sp.getItemInHand(hand), resolveLeftClick(sp));
            return handled ? InteractionResult.CONSUME : InteractionResult.PASS;
        });

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
            if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer sp)) {
                return InteractionResult.PASS;
            }
            dispatch(sp, sp.getItemInHand(hand), resolveLeftClick(sp));
            return InteractionResult.PASS;
        });
    }

    public static boolean hasRightClickAbility(ItemStack stack, boolean sneaking) {
        return hasRightClickAbility(ItemRegistry.resolve(stack), sneaking);
    }

    public static boolean hasRightClickAbility(ItemDef def, boolean sneaking) {
        if (def == null || !(def.item() instanceof AbilityItem abilityItem)) {
            return false;
        }
        AbilityItem.AbilityTrigger trigger = sneaking
                ? AbilityItem.AbilityTrigger.SHIFT_RIGHT_CLICK
                : AbilityItem.AbilityTrigger.RIGHT_CLICK;
        return resolveAbility(abilityItem, def.data(), trigger) != null;
    }

    private static AbilityItem.AbilityDefinition resolveAbility(
            AbilityItem abilityItem,
            ItemData data,
            AbilityItem.AbilityTrigger trigger
    ) {
        AbilityItem.AbilityDefinition ability = abilityItem.getAbilities(data).stream()
                .filter(a -> a.trigger() == trigger)
                .findFirst()
                .orElse(null);

        // Fallback: if player sneaks and item only defines non-sneak trigger, allow firing it
        if (ability == null && trigger == AbilityItem.AbilityTrigger.SHIFT_RIGHT_CLICK) {
            ability = abilityItem.getAbilities(data).stream()
                    .filter(a -> a.trigger() == AbilityItem.AbilityTrigger.RIGHT_CLICK)
                    .findFirst()
                    .orElse(null);
        }
        if (ability == null && trigger == AbilityItem.AbilityTrigger.SHIFT_LEFT_CLICK) {
            ability = abilityItem.getAbilities(data).stream()
                    .filter(a -> a.trigger() == AbilityItem.AbilityTrigger.LEFT_CLICK)
                    .findFirst()
                    .orElse(null);
        }
        return ability;
    }

    private static AbilityItem.AbilityTrigger resolveRightClick(ServerPlayer player) {
        return player.isShiftKeyDown()
                ? AbilityItem.AbilityTrigger.SHIFT_RIGHT_CLICK
                : AbilityItem.AbilityTrigger.RIGHT_CLICK;
    }

    private static AbilityItem.AbilityTrigger resolveLeftClick(ServerPlayer player) {
        return player.isShiftKeyDown()
                ? AbilityItem.AbilityTrigger.SHIFT_LEFT_CLICK
                : AbilityItem.AbilityTrigger.LEFT_CLICK;
    }

    private static boolean dispatch(ServerPlayer player, ItemStack stack, AbilityItem.AbilityTrigger trigger) {
        ItemDef def = ItemRegistry.resolve(stack);
        if (def == null || !(def.item() instanceof AbilityItem abilityItem)) {
            return false;
        }

        AbilityItem.AbilityDefinition ability = resolveAbility(abilityItem, def.data(), trigger);
        if (ability == null) {
            return false;
        }

        long now = player.level().getServer().getTickCount();
        String clickType = (trigger == AbilityItem.AbilityTrigger.RIGHT_CLICK || trigger == AbilityItem.AbilityTrigger.SHIFT_RIGHT_CLICK)
                ? "R"
                : "L";
        String dedupKey = player.getUUID() + ":" + clickType;
        Long prevTick = LAST_TRIGGER_TICK.get(dedupKey);
        if (prevTick != null && prevTick == now) {
            return true;
        }
        LAST_TRIGGER_TICK.put(dedupKey, now);

        SkyblockProfile profile = ProfileManager.getProfile(player);
        ItemRequirement unmet = def.firstUnmetRequirement(profile);
        if (unmet != null) {
            ItemRequirement.notifyCannotUse(player, unmet);
            return true;
        }

        String cdKey = player.getUUID() + ":" + def.item().getSkyblockId() + ":" + ability.name();
        Long readyAt = COOLDOWNS.get(cdKey);
        if (readyAt != null && now < readyAt) {
            int remainingSec = (int) Math.ceil((readyAt - now) / 20.0);
            player.sendSystemMessage(Component.literal(
                    "This ability is on cooldown for " + remainingSec + "s."
            ).withStyle(ChatFormatting.RED));
            return true;
        }

        StatBlock stats = StatPipeline.getStats(player);
        PlayerVitals.State vitals = PlayerVitals.getOrCreate(player, stats);
        int effectiveManaCost = (int) Math.floor(Math.max(0.0, ability.manaCost() * def.getManaCostMultiplier()));

        if ((long) vitals.getCurrentMana() + (long) vitals.getOverflowMana() < effectiveManaCost) {
            player.sendSystemMessage(Component.literal("NOT ENOUGH MANA!").withStyle(ChatFormatting.RED));
            return true;
        }

        if (profile.getSoulflow() < ability.soulflowCost()) {
            player.sendSystemMessage(Component.literal("NOT ENOUGH SOULFLOW!").withStyle(ChatFormatting.RED));
            return true;
        }

        boolean executed = abilityItem.onAbilityUse(player, stack, def.data(), ability);
        if (!executed) {
            return true;
        }

        vitals.consumeMana(effectiveManaCost);
        vitals.consumeSoulflow(profile, ability.soulflowCost());
        if (ability.cooldownTicks() > 0) {
            COOLDOWNS.put(cdKey, now + ability.cooldownTicks());
        }

        if (effectiveManaCost > 0) {
            ActionBarManager.showAbilityNotice(
                    player,
                    Component.literal("-" + effectiveManaCost + " Mana (")
                            .withStyle(ChatFormatting.AQUA)
                            .append(Component.literal(ability.name()).withStyle(ChatFormatting.GOLD))
                            .append(Component.literal(")").withStyle(ChatFormatting.AQUA)),
                    30
            );
        } else if (ability.soulflowCost() > 0) {
            ActionBarManager.showAbilityNotice(
                    player,
                    Component.literal("-" + ability.soulflowCost() + SkyblockIcons.SOULFLOW + " Soulflow (")
                            .withStyle(ChatFormatting.DARK_AQUA)
                            .append(Component.literal(ability.name()).withStyle(ChatFormatting.GOLD))
                            .append(Component.literal(")").withStyle(ChatFormatting.DARK_AQUA)),
                    30
            );
        }
        return true;
    }

    public static void clearPlayer(UUID playerId) {
        String prefix = playerId.toString() + ":";
        LAST_TRIGGER_TICK.keySet().removeIf(k -> k.startsWith(prefix));
        COOLDOWNS.keySet().removeIf(k -> k.startsWith(prefix));
    }

    public static void clearAll() {
        LAST_TRIGGER_TICK.clear();
        COOLDOWNS.clear();
    }
}
