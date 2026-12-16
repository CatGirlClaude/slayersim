package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.stats.PlayerBuffManager;
import catgirlclaude.slayersim.stats.SkyblockPotionEffect;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.TabListManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * Displays all currently active effects (individual God Potion effects and temporary combat/item buffs)
 * via {@code /effects}, {@code /potions}, and {@link EquipmentGui}.
 */
public final class ActiveEffectsGui {

    private static final int[] INTERIOR_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };
    private static final int PAGE_SIZE = INTERIOR_SLOTS.length;

    private ActiveEffectsGui() {
    }

    public static void open(ServerPlayer player) {
        open(player, 0, false);
    }

    public static void open(ServerPlayer player, int page, boolean fromEquipment) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        long now = player.level().getServer().getTickCount();
        List<PlayerBuffManager.ActiveEffect> effects =
                PlayerBuffManager.getActiveEffects(player.getUUID(), now, profile);

        int totalPages = Math.max(1, (effects.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int clampedPage = Math.clamp(page, 0, totalPages - 1);

        String title = totalPages > 1
                ? "Active Effects (" + (clampedPage + 1) + "/" + totalPages + ")"
                : "Active Effects";
        ServerGui gui = new ServerGui(6, Component.literal(title));

        // Slot 4: Summary header
        List<Component> headerLore = new ArrayList<>();
        headerLore.add(MenuIcons.plain("View all of your currently active", ChatFormatting.GRAY));
        headerLore.add(MenuIcons.plain("potion effects and buffs.", ChatFormatting.GRAY));
        headerLore.add(Component.empty());
        headerLore.add(MenuIcons.kv("Active Effects", Integer.toString(effects.size()), ChatFormatting.YELLOW));
        if (profile.hasGodPotionActive()) {
            headerLore.add(MenuIcons.kv("God Potion",
                    TabListManager.formatEffectDuration(profile.getGodPotionRemainingTicks()),
                    ChatFormatting.GREEN));
            int disabledCount = profile.getDisabledPotionEffectCount();
            if (disabledCount > 0) {
                headerLore.add(MenuIcons.kv("Disabled", Integer.toString(disabledCount), ChatFormatting.RED));
            }
        }
        gui.setSlot(4, MenuIcons.button(
                Items.POTION,
                MenuIcons.text("Active Effects", ChatFormatting.GREEN),
                headerLore,
                !effects.isEmpty()
        ));

        if (effects.isEmpty()) {
            gui.setSlot(22, MenuIcons.button(
                    Items.GLASS_BOTTLE,
                    MenuIcons.text("No Active Effects", ChatFormatting.RED),
                    List.of(
                            MenuIcons.plain("Drink a God Potion or use abilities", ChatFormatting.GRAY),
                            MenuIcons.plain("to gain active effects!", ChatFormatting.GRAY)
                    ),
                    false
            ));
        } else {
            int start = clampedPage * PAGE_SIZE;
            int end = Math.min(effects.size(), start + PAGE_SIZE);
            for (int i = start; i < end; i++) {
                PlayerBuffManager.ActiveEffect effect = effects.get(i);
                int slot = INTERIOR_SLOTS[i - start];
                gui.setSlot(slot, buildEffectIcon(effect));
            }
        }

        // Row 5 navigation
        if (clampedPage > 0) {
            gui.setSlot(45, MenuIcons.button(
                    Items.ARROW,
                    "Previous Page",
                    ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + clampedPage + "/" + totalPages, ChatFormatting.YELLOW))
            ), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                open(p, clampedPage - 1, fromEquipment);
            });
        }

        if (fromEquipment) {
            gui.setSlot(48, MenuIcons.backButton("Stats & Equipment"), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                EquipmentGui.open(p);
            });
        }

        gui.setSlot(49, MenuIcons.closeButton(), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            p.closeContainer();
        });

        gui.setSlot(50, MenuIcons.button(
                Items.BREWING_STAND,
                MenuIcons.text("Toggle Potion Effects", ChatFormatting.GREEN),
                List.of(
                        MenuIcons.plain("Choose which of your potion effects", ChatFormatting.GRAY),
                        MenuIcons.plain("are applied to you.", ChatFormatting.GRAY),
                        Component.empty(),
                        profile.isSandboxMode()
                                ? MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                                : MenuIcons.plain("Requires an active Booster Cookie!", ChatFormatting.RED)
                ),
                false
        ), (p, s, a) -> {
            SkyblockProfile latest = ProfileManager.getProfile(p);
            if (!latest.isSandboxMode()) {
                MenuIcons.playErrorSound(p);
                p.sendSystemMessage(MenuIcons.plain(
                        "You need an active Booster Cookie to toggle potion effects!", ChatFormatting.RED));
                return;
            }
            MenuIcons.playClickSound(p);
            TogglePotionEffectsGui.open(p, 0, TogglePotionEffectsGui.ReturnTarget.ACTIVE_EFFECTS, fromEquipment);
        });

        if (clampedPage + 1 < totalPages) {
            gui.setSlot(53, MenuIcons.button(
                    Items.ARROW,
                    "Next Page",
                    ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + (clampedPage + 2) + "/" + totalPages, ChatFormatting.YELLOW))
            ), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                open(p, clampedPage + 1, fromEquipment);
            });
        }

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static ItemStack buildEffectIcon(PlayerBuffManager.ActiveEffect effect) {
        Component title = effect.enabled()
                ? MenuIcons.text(effect.displayName(), effect.nameColor())
                : MenuIcons.line(
                        MenuIcons.text(effect.displayName(), effect.nameColor()),
                        MenuIcons.text(" [DISABLED]", ChatFormatting.RED)
                );

        List<Component> lore = new ArrayList<>();
        if (effect.descriptionLines() != null && !effect.descriptionLines().isEmpty()) {
            lore.addAll(effect.descriptionLines());
            lore.add(Component.empty());
        }
        lore.add(MenuIcons.kv(
                "Remaining",
                TabListManager.formatEffectDuration(effect.remainingTicks()),
                ChatFormatting.WHITE
        ));
        if (!effect.enabled()) {
            lore.add(MenuIcons.kv("Status", "Disabled", ChatFormatting.RED));
            lore.add(MenuIcons.plain("Re-enable in Booster Cookie menu!", ChatFormatting.DARK_GRAY));
        }

        SkyblockPotionEffect pe = effect.potionEffect();
        if (pe == null) {
            return MenuIcons.button(Items.POTION, title, lore, true);
        }
        if (!effect.enabled()) {
            return MenuIcons.button(Items.GLASS_BOTTLE, title, lore, false);
        }
        return MenuIcons.coloredPotion(pe.getPotionColorRgb(), title, lore, true);
    }
}
