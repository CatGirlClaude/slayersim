package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.stats.PlayerBuffManager;
import catgirlclaude.slayersim.stats.SkyblockPotionEffect;
import catgirlclaude.slayersim.stats.StatPipeline;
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
 * Booster Cookie "Toggle Potion Effects" menu allowing players to individually enable or disable
 * each of the 31 God Potion effects without losing their remaining timer.
 */
public final class TogglePotionEffectsGui {

    public enum ReturnTarget {
        BOOSTER_COOKIE,
        ACTIVE_EFFECTS
    }

    private static final int[] INTERIOR_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };
    private static final int PAGE_SIZE = INTERIOR_SLOTS.length;

    private TogglePotionEffectsGui() {
    }

    public static void open(
            ServerPlayer player,
            int page,
            ReturnTarget returnTarget,
            boolean parentFromBack
    ) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        if (!profile.isSandboxMode()) {
            MenuIcons.playErrorSound(player);
            player.sendSystemMessage(MenuIcons.plain(
                    "You need an active Booster Cookie to toggle potion effects!", ChatFormatting.RED));
            return;
        }

        SkyblockPotionEffect[] allEffects = SkyblockPotionEffect.values();
        int totalPages = Math.max(1, (allEffects.length + PAGE_SIZE - 1) / PAGE_SIZE);
        int clampedPage = Math.clamp(page, 0, totalPages - 1);

        String title = totalPages > 1
                ? "Toggle Potion Effects (" + (clampedPage + 1) + "/" + totalPages + ")"
                : "Toggle Potion Effects";
        ServerGui gui = new ServerGui(6, Component.literal(title));

        int enabledCount = allEffects.length - profile.getDisabledPotionEffectCount();
        List<Component> headerLore = new ArrayList<>();
        headerLore.add(MenuIcons.plain("Choose which of your potion effects", ChatFormatting.GRAY));
        headerLore.add(MenuIcons.plain("are applied to you.", ChatFormatting.GRAY));
        headerLore.add(Component.empty());
        headerLore.add(MenuIcons.kv("Enabled", enabledCount + "/" + allEffects.length, ChatFormatting.GREEN));
        if (profile.hasGodPotionActive()) {
            headerLore.add(MenuIcons.kv("God Potion",
                    TabListManager.formatEffectDuration(profile.getGodPotionRemainingTicks()),
                    ChatFormatting.AQUA));
        }
        headerLore.add(Component.empty());
        headerLore.add(MenuIcons.plain("Disabled effects still tick down.", ChatFormatting.DARK_GRAY));
        gui.setSlot(4, MenuIcons.button(
                Items.POTION,
                MenuIcons.text("Toggle Potion Effects", ChatFormatting.GREEN),
                headerLore,
                false
        ));

        int start = clampedPage * PAGE_SIZE;
        int end = Math.min(allEffects.length, start + PAGE_SIZE);
        for (int i = start; i < end; i++) {
            SkyblockPotionEffect effect = allEffects[i];
            int slot = INTERIOR_SLOTS[i - start];
            gui.setSlot(slot, buildToggleButton(profile, effect), (p, s, a) -> {
                SkyblockProfile latest = ProfileManager.getProfile(p);
                latest.togglePotionEffect(effect);
                StatPipeline.invalidate(p.getUUID());
                PlayerBuffManager.syncVanillaEffects(p, latest);
                MenuIcons.playClickSound(p);
                open(p, clampedPage, returnTarget, parentFromBack);
            });
        }

        // Row 5 controls
        if (clampedPage > 0) {
            gui.setSlot(45, MenuIcons.button(
                    Items.ARROW,
                    "Previous Page",
                    ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + clampedPage + "/" + totalPages, ChatFormatting.YELLOW))
            ), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                open(p, clampedPage - 1, returnTarget, parentFromBack);
            });
        }

        gui.setSlot(47, MenuIcons.button(
                Items.DYE.red(),
                MenuIcons.text("Disable All", ChatFormatting.RED),
                List.of(
                        MenuIcons.plain("Disable all potion effects.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to disable all!", ChatFormatting.YELLOW)
                ),
                false
        ), (p, s, a) -> {
            SkyblockProfile latest = ProfileManager.getProfile(p);
            latest.setAllPotionEffectsDisabled(true);
            StatPipeline.invalidate(p.getUUID());
            PlayerBuffManager.syncVanillaEffects(p, latest);
            MenuIcons.playClickSound(p);
            open(p, clampedPage, returnTarget, parentFromBack);
        });

        String backLabel = returnTarget == ReturnTarget.ACTIVE_EFFECTS ? "Active Effects" : "Booster Cookie";
        gui.setSlot(48, MenuIcons.backButton(backLabel), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            if (returnTarget == ReturnTarget.ACTIVE_EFFECTS) {
                ActiveEffectsGui.open(p, 0, parentFromBack);
            } else {
                BoosterCookieGui.open(p, parentFromBack);
            }
        });

        gui.setSlot(49, MenuIcons.closeButton(), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            p.closeContainer();
        });

        gui.setSlot(51, MenuIcons.button(
                Items.DYE.lime(),
                MenuIcons.text("Enable All", ChatFormatting.GREEN),
                List.of(
                        MenuIcons.plain("Enable all potion effects.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to enable all!", ChatFormatting.YELLOW)
                ),
                false
        ), (p, s, a) -> {
            SkyblockProfile latest = ProfileManager.getProfile(p);
            latest.setAllPotionEffectsDisabled(false);
            StatPipeline.invalidate(p.getUUID());
            PlayerBuffManager.syncVanillaEffects(p, latest);
            MenuIcons.playClickSound(p);
            open(p, clampedPage, returnTarget, parentFromBack);
        });

        if (clampedPage + 1 < totalPages) {
            gui.setSlot(53, MenuIcons.button(
                    Items.ARROW,
                    "Next Page",
                    ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + (clampedPage + 2) + "/" + totalPages, ChatFormatting.YELLOW))
            ), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                open(p, clampedPage + 1, returnTarget, parentFromBack);
            });
        }

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static ItemStack buildToggleButton(SkyblockProfile profile, SkyblockPotionEffect effect) {
        boolean enabled = profile.isPotionEffectEnabled(effect);
        List<Component> lore = new ArrayList<>(effect.getDescriptionLines());
        lore.add(Component.empty());
        if (profile.hasGodPotionActive()) {
            lore.add(MenuIcons.kv(
                    "Remaining",
                    TabListManager.formatEffectDuration(profile.getGodPotionRemainingTicks()),
                    ChatFormatting.WHITE
            ));
        }
        lore.add(MenuIcons.kv(
                "Status",
                enabled ? "Enabled" : "Disabled",
                enabled ? ChatFormatting.GREEN : ChatFormatting.RED
        ));
        lore.add(Component.empty());
        lore.add(MenuIcons.plain(enabled ? "Click to disable!" : "Click to enable!", ChatFormatting.YELLOW));

        if (enabled) {
            return MenuIcons.coloredPotion(
                    effect.getPotionColorRgb(),
                    MenuIcons.text(effect.getDisplayName(), effect.getNameColor()),
                    lore,
                    true
            );
        }
        return MenuIcons.button(
                Items.GLASS_BOTTLE,
                MenuIcons.text(effect.getDisplayName(), ChatFormatting.RED),
                lore,
                false
        );
    }
}
