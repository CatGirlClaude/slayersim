package catgirlclaude.slayersim.data;

import catgirlclaude.slayersim.combat.ShortbowManager;
import catgirlclaude.slayersim.items.AbilityDispatcher;
import catgirlclaude.slayersim.items.ItemLoreBuilder;
import catgirlclaude.slayersim.items.ItemRequirement;
import catgirlclaude.slayersim.logging.SlayerSimLogger;
import catgirlclaude.slayersim.pets.PetCombatHooks;
import catgirlclaude.slayersim.pets.PetEntityManager;
import catgirlclaude.slayersim.pets.PetInteractionHandler;
import catgirlclaude.slayersim.slayer.SlayerQuestManager;
import catgirlclaude.slayersim.stats.PlayerBuffManager;
import catgirlclaude.slayersim.stats.PlayerVitals;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ActionBarManager;
import catgirlclaude.slayersim.ui.ScoreboardManager;
import catgirlclaude.slayersim.ui.ServerSignInput;
import catgirlclaude.slayersim.ui.TabListManager;
import catgirlclaude.slayersim.ui.menu.HexGui;
import catgirlclaude.slayersim.ui.menu.KatGui;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import catgirlclaude.slayersim.ui.menu.ShopSellSupport;
import catgirlclaude.slayersim.world.BreakableBlockManager;
import catgirlclaude.slayersim.world.IslandId;
import catgirlclaude.slayersim.world.IslandProtectionManager;
import catgirlclaude.slayersim.world.SkyblockWorldScope;
import catgirlclaude.slayersim.world.WarpManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Coordinates atomic profile creation, switching, and deletion for live {@link ServerPlayer}s,
 * including inventory/armor/ender-chest snapshotting, transient state cleanup, vitals reset,
 * Private Island teleportation, and HUD/scoreboard/tab-list refresh.
 */
public final class ProfileSwitchService {

    private ProfileSwitchService() {
    }

    public static boolean switchProfile(ServerPlayer player, int targetSlot) {
        if (player == null || player.hasDisconnected() || player.isRemoved()) {
            return false;
        }

        PlayerProfiles accounts = ProfileManager.getAccounts(player);
        if (targetSlot < 0 || targetSlot >= PlayerProfiles.MAX_SLOTS) {
            player.sendSystemMessage(MenuIcons.plain("Invalid profile slot.", ChatFormatting.RED));
            return false;
        }
        if (targetSlot == accounts.getActiveSlot()) {
            player.sendSystemMessage(MenuIcons.plain("You are already playing on this profile!", ChatFormatting.RED));
            return false;
        }
        if (accounts.getProfileAt(targetSlot) == null) {
            player.sendSystemMessage(MenuIcons.plain("That profile slot is empty.", ChatFormatting.RED));
            return false;
        }

        // 1. Return staged GUI items & clear transient menu state before snapshotting outgoing inventory
        ServerSignInput.clear(player.getUUID());
        HexGui.returnStagedItem(player);
        KatGui.returnStagedPet(player);
        ShopSellSupport.clearPlayer(player.getUUID());

        // 2. Clear active boss/miniboss/pets/buffs/cooldowns while outgoing profile is still active
        SlayerQuestManager.onProfileSwitch(player);
        PetEntityManager.clearPlayer(player);
        PetInteractionHandler.clearPlayer(player.getUUID());
        PetCombatHooks.clearPlayer(player.getUUID());
        BreakableBlockManager.clearPlayer(player);
        PlayerBuffManager.clearPlayer(player.getUUID());
        AbilityDispatcher.clearPlayer(player.getUUID());
        ShortbowManager.clearPlayer(player.getUUID());
        ItemRequirement.clearPlayer(player.getUUID());
        ItemLoreBuilder.clearPlayer(player.getUUID());

        // 3. Snapshot outgoing profile's last island & inventory/armor/ender-chest
        SkyblockProfile oldProfile = accounts.getActiveProfile();
        IslandId currentIsland = IslandId.fromDimension(player.level().dimension());
        if (currentIsland != null) {
            oldProfile.setLastIslandId(currentIsland.getId());
        }
        oldProfile.setInventorySnapshot(ProfileInventorySnapshot.captureFrom(player));

        // 4. Switch active slot atomically
        SkyblockProfile newProfile = accounts.switchActiveSlot(targetSlot);

        // 5. Close current container and restore incoming profile's inventory/armor/ender-chest
        player.closeContainer();
        newProfile.getInventorySnapshot().applyTo(player);

        // 6. Recompute stats, reset vitals to full, sync potion effects & requirement lore
        StatPipeline.invalidate(player.getUUID());
        PlayerVitals.remove(player.getUUID());
        StatBlock stats = StatPipeline.getStats(player);
        PlayerVitals.getOrCreate(player, stats).resetToFull(stats);
        PlayerBuffManager.syncVanillaEffects(player, newProfile);
        ItemLoreBuilder.forceSyncPlayer(player, newProfile);

        // 7. Teleport to Private Island on active SkyBlock worlds
        if (SkyblockWorldScope.isActive()) {
            newProfile.setHasJoinedSkyblock(true);
            newProfile.setLastIslandId(IslandId.PRIVATE_ISLAND.getId());
            WarpManager.warp(player, "is");
        }

        // 8. Refresh protection & HUD
        IslandProtectionManager.syncPlayer(player);
        ScoreboardManager.updatePlayer(player);
        TabListManager.updatePlayer(player);
        ActionBarManager.sendNow(player, stats, newProfile);
        StashManager.sendReminderIfNonEmpty(player);

        // 9. Audio & Hypixel-style chat feedback
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7f, 1.0f);
        player.sendSystemMessage(Component.literal("Your profile was changed to: ")
                .withStyle(ChatFormatting.GREEN)
                .append(Component.literal(newProfile.getFormattedDisplayName()).withStyle(ChatFormatting.YELLOW)));
        player.sendSystemMessage(Component.literal("Profile ID: " + newProfile.getProfileId())
                .withStyle(ChatFormatting.DARK_GRAY));

        SlayerSimLogger.info(SlayerSimLogger.Category.PROFILE,
                player.getName().getString() + " switched profile: " + oldProfile.getProfileName()
                        + " -> " + newProfile.getProfileName() + " (slot #" + (targetSlot + 1) + ")");
        return true;
    }

    public static SkyblockProfile createAndSwitchProfile(ServerPlayer player, int targetSlot, ProfileMode mode) {
        if (player == null) {
            return null;
        }
        PlayerProfiles accounts = ProfileManager.getAccounts(player);
        ProfileMode resolvedMode = mode == null ? ProfileMode.CLASSIC : mode;
        SkyblockProfile created = accounts.createProfileInSlot(
                targetSlot,
                resolvedMode,
                ThreadLocalRandom.current(),
                System.currentTimeMillis()
        );
        player.sendSystemMessage(Component.literal("Created new " + resolvedMode.getDisplayName() + " profile: ")
                .withStyle(ChatFormatting.GREEN)
                .append(Component.literal(created.getFormattedDisplayName()).withStyle(ChatFormatting.YELLOW))
                .append(Component.literal("!").withStyle(ChatFormatting.GREEN)));
        switchProfile(player, targetSlot);
        return created;
    }

    public static boolean deleteProfile(ServerPlayer player, int targetSlot) {
        if (player == null) {
            return false;
        }
        PlayerProfiles accounts = ProfileManager.getAccounts(player);
        if (targetSlot < 0 || targetSlot >= PlayerProfiles.MAX_SLOTS || accounts.getProfileAt(targetSlot) == null) {
            player.sendSystemMessage(MenuIcons.plain("That profile slot is empty.", ChatFormatting.RED));
            return false;
        }
        if (targetSlot == accounts.getActiveSlot()) {
            player.sendSystemMessage(MenuIcons.plain("You cannot delete your currently active profile!", ChatFormatting.RED));
            return false;
        }
        if (accounts.getProfileCount() <= 1) {
            player.sendSystemMessage(MenuIcons.plain("You cannot delete your only remaining profile!", ChatFormatting.RED));
            return false;
        }
        SkyblockProfile deleted = accounts.deleteProfileAt(targetSlot);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.5f, 0.8f);
        player.sendSystemMessage(Component.literal("Deleted profile ")
                .withStyle(ChatFormatting.RED)
                .append(Component.literal(deleted.getFormattedDisplayName()).withStyle(ChatFormatting.YELLOW))
                .append(Component.literal(".").withStyle(ChatFormatting.RED)));
        SlayerSimLogger.info(SlayerSimLogger.Category.PROFILE,
                player.getName().getString() + " deleted profile " + deleted.getProfileName()
                        + " (slot #" + (targetSlot + 1) + ")");
        return true;
    }
}
