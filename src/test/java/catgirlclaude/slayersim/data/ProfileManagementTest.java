package catgirlclaude.slayersim.data;

import catgirlclaude.slayersim.combat.CombatXpManager;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.menu.ProfileManagementGui;
import catgirlclaude.slayersim.ui.menu.SkyblockMenuItem;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ProfileManagementTest {

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        if (!Items.PLAYER_HEAD.builtInRegistryHolder().areComponentsBound()) {
            BuiltInRegistries.DATA_COMPONENT_INITIALIZERS
                    .build(VanillaRegistries.createLookup())
                    .forEach(DataComponentInitializers.PendingComponents::apply);
        }
        ItemRegistry.registerDefaults();
    }

    @Test
    void fruitNamesPickUnusedWithoutDuplicates() {
        Random rng = new Random(42L);
        List<String> used = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 5; i++) {
            String picked = ProfileFruitNames.pickUnused(used, rng);
            assertTrue(ProfileFruitNames.all().contains(picked));
            assertTrue(seen.add(picked.toLowerCase(Locale.ROOT)), "Duplicate fruit name: " + picked);
            used.add(picked);
        }
        assertEquals(5, seen.size());

        // Exhausting all 21 official fruit names falls back cleanly without duplicating
        Set<String> allUsed = new HashSet<>(ProfileFruitNames.all());
        String overflow = ProfileFruitNames.pickUnused(allUsed, rng);
        assertNotNull(overflow);
        assertFalse(allUsed.contains(overflow));
    }

    @Test
    void playerProfilesLifecycleCreateSwitchDeleteAndGuards() {
        PlayerProfiles accounts = PlayerProfiles.createDefault();
        assertEquals(1, accounts.getProfileCount());
        assertEquals(PlayerProfiles.MAX_SLOTS, accounts.getMaxSlots());
        assertEquals(0, accounts.getActiveSlot());

        SkyblockProfile slot0 = accounts.getActiveProfile();
        assertNotNull(slot0);
        assertEquals(ProfileMode.CLASSIC, slot0.getProfileMode());
        assertTrue(slot0.isSandboxMode());
        assertTrue(slot0.isFreeHexMode());
        assertTrue(ProfileFruitNames.all().contains(slot0.getProfileName()));

        // Cannot delete active or sole profile
        assertThrows(IllegalStateException.class, () -> accounts.deleteProfileAt(0));
        assertThrows(IllegalStateException.class, () -> accounts.switchActiveSlot(0));
        assertThrows(IllegalStateException.class, () -> accounts.switchActiveSlot(1));

        Random rng = new Random(123L);
        long now = 1_700_000_000_000L;
        SkyblockProfile slot1 = accounts.createProfileInSlot(1, ProfileMode.IRONMAN, rng, now);
        assertEquals(ProfileMode.IRONMAN, slot1.getProfileMode());
        assertFalse(slot1.isSandboxMode());
        assertFalse(slot1.isFreeHexMode());
        assertEquals(SkyblockIcons.IRONMAN + " " + slot1.getProfileName(), slot1.getFormattedDisplayName());
        assertNotEquals(slot0.getProfileName(), slot1.getProfileName());
        assertEquals(2, accounts.getProfileCount());

        // Case-insensitive lookup
        assertEquals(1, accounts.findSlotByName(slot1.getProfileName().toLowerCase(Locale.ROOT)));
        assertEquals(1, accounts.findSlotByName(slot1.getProfileName().toUpperCase(Locale.ROOT)));
        assertEquals(-1, accounts.findSlotByName("NonExistent"));

        // Switch to slot 1
        SkyblockProfile switched = accounts.switchActiveSlot(1);
        assertSame(slot1, switched);
        assertEquals(1, accounts.getActiveSlot());

        // Cannot delete active slot 1, can delete inactive slot 0
        assertThrows(IllegalStateException.class, () -> accounts.deleteProfileAt(1));
        SkyblockProfile deleted = accounts.deleteProfileAt(0);
        assertSame(slot0, deleted);
        assertFalse(accounts.isSlotOccupied(0));
        assertEquals(0, accounts.findFirstEmptySlot());

        // Recreate in slot 0 and fill remaining slots up to 5
        accounts.createProfileInSlot(0, ProfileMode.CLASSIC, rng, now);
        accounts.createProfileInSlot(2, ProfileMode.CLASSIC, rng, now);
        accounts.createProfileInSlot(3, ProfileMode.IRONMAN, rng, now);
        accounts.createProfileInSlot(4, ProfileMode.CLASSIC, rng, now);
        assertEquals(5, accounts.getProfileCount());
        assertEquals(-1, accounts.findFirstEmptySlot());
        assertThrows(IllegalStateException.class, () -> accounts.createProfileInSlot(2, ProfileMode.CLASSIC, rng, now));

        Set<String> uniqueNames = new HashSet<>(accounts.getUsedProfileNames());
        assertEquals(5, uniqueNames.size());
    }

    @Test
    void legacyProfileMigrationPreservesData() {
        SkyblockProfile legacy = SkyblockProfile.createDefault();
        legacy.setCombatXp(5000.0);
        legacy.setPurse(123_456.7);
        legacy.addGodPotionTicks(20_000L);
        legacy.getStashStorage().addMaterial("ENDER_PEARL", 64L);
        legacy.setProfileName("");
        legacy.setCreatedAtMillis(0L);

        long fixedNow = 1_750_000_000_000L;
        PlayerProfiles migrated = PlayerProfiles.fromLegacyProfile(legacy, new Random(7L), fixedNow);
        assertEquals(1, migrated.getProfileCount());
        assertEquals(0, migrated.getActiveSlot());
        SkyblockProfile active = migrated.getActiveProfile();
        assertEquals(5000.0, active.getCombatXp(), 1e-6);
        assertEquals(123_456.7, active.getPurse(), 1e-6);
        assertEquals(20_000L, active.getGodPotionRemainingTicks());
        assertEquals(64L, active.getStashStorage().getMaterialCount("ENDER_PEARL"));
        assertTrue(ProfileFruitNames.all().contains(active.getProfileName()));
    }

    @Test
    void inventorySnapshotAndPlayerProfilesCodecRoundTrip() {
        List<ItemStack> main = new ArrayList<>();
        for (int i = 0; i < ProfileInventorySnapshot.MAIN_INVENTORY_SIZE; i++) {
            main.add(ItemStack.EMPTY);
        }
        ItemStack katana = ItemRegistry.createStack("ATOMSPLIT_KATANA");
        main.set(0, katana);
        main.set(SkyblockMenuItem.HOTBAR_SLOT, SkyblockMenuItem.createMenuStar()); // excluded by snapshot invariant

        List<ItemStack> armor = List.of(
                ItemRegistry.createStack("FINAL_DESTINATION_HELMET"),
                ItemStack.EMPTY,
                ItemRegistry.createStack("FINAL_DESTINATION_LEGGINGS"),
                ItemStack.EMPTY
        );
        List<ItemStack> ender = List.of(new ItemStack(Items.ENDER_PEARL, 16));

        ProfileInventorySnapshot snapshot = new ProfileInventorySnapshot(main, armor, ender, 3);
        assertTrue(snapshot.mainInventory().get(SkyblockMenuItem.HOTBAR_SLOT).isEmpty());
        assertEquals(3, snapshot.selectedHotbarSlot());
        assertEquals(2, snapshot.getNonEmptyArmor().size());
        assertEquals(4, snapshot.countNonEmptyItems());

        PlayerProfiles accounts = PlayerProfiles.createDefault();
        accounts.getActiveProfile().setInventorySnapshot(snapshot);
        accounts.getActiveProfile().setPurse(500_000.0);
        SkyblockProfile second = accounts.createProfileInSlot(2, ProfileMode.IRONMAN, new Random(99L), 1_700_000_000_000L);
        second.setPurse(42.0);
        accounts.switchActiveSlot(2);

        var encoded = PlayerProfiles.CODEC.encodeStart(JsonOps.INSTANCE, accounts);
        assertTrue(encoded.result().isPresent(), () -> "Encode failed: " + encoded.error());

        var decoded = PlayerProfiles.CODEC.parse(JsonOps.INSTANCE, encoded.result().get());
        assertTrue(decoded.result().isPresent(), () -> "Decode failed: " + decoded.error());

        PlayerProfiles roundTripped = decoded.result().get();
        assertEquals(2, roundTripped.getActiveSlot());
        assertEquals(2, roundTripped.getProfileCount());

        SkyblockProfile rtSlot0 = roundTripped.getProfileAt(0);
        assertNotNull(rtSlot0);
        assertEquals(500_000.0, rtSlot0.getPurse(), 1e-6);
        assertEquals(3, rtSlot0.getInventorySnapshot().selectedHotbarSlot());
        assertFalse(rtSlot0.getInventorySnapshot().mainInventory().get(0).isEmpty());
        assertTrue(rtSlot0.getInventorySnapshot().mainInventory().get(SkyblockMenuItem.HOTBAR_SLOT).isEmpty());
        assertEquals(2, rtSlot0.getInventorySnapshot().getNonEmptyArmor().size());
        assertEquals(16, rtSlot0.getInventorySnapshot().enderChest().getFirst().getCount());

        SkyblockProfile rtSlot2 = roundTripped.getProfileAt(2);
        assertNotNull(rtSlot2);
        assertEquals(ProfileMode.IRONMAN, rtSlot2.getProfileMode());
        assertEquals(42.0, rtSlot2.getPurse(), 1e-6);
    }

    @Test
    void profileManagerCodecMigratesLegacyProfilesMap() {
        UUID playerId = UUID.randomUUID();
        SkyblockProfile legacy = SkyblockProfile.createDefault();
        legacy.setPurse(999_999.0);
        legacy.setCombatXp(CombatXpManager.getXpForLevel(25));

        var legacyEncoded = SkyblockProfile.CODEC.encodeStart(JsonOps.INSTANCE, legacy).result().orElseThrow();
        JsonObject legacyProfilesMap = new JsonObject();
        legacyProfilesMap.add(playerId.toString(), legacyEncoded);
        JsonObject root = new JsonObject();
        root.add("profiles", legacyProfilesMap);

        var parsed = ProfileManager.CODEC.parse(JsonOps.INSTANCE, root);
        assertTrue(parsed.result().isPresent(), () -> "Legacy ProfileManager decode failed: " + parsed.error());

        ProfileManager manager = parsed.result().get();
        PlayerProfiles migratedAccounts = manager.getOrCreateAccounts(playerId);
        assertEquals(1, migratedAccounts.getProfileCount());
        assertEquals(0, migratedAccounts.getActiveSlot());
        assertEquals(999_999.0, migratedAccounts.getActiveProfile().getPurse(), 1e-6);
        assertEquals(25, migratedAccounts.getActiveProfile().getSkillLevel(SkillType.COMBAT));

        // Re-encoding writes new "accounts" format and preserves everything cleanly
        var reEncoded = ProfileManager.CODEC.encodeStart(JsonOps.INSTANCE, manager).result().orElseThrow();
        var reDecoded = ProfileManager.CODEC.parse(JsonOps.INSTANCE, reEncoded).result().orElseThrow();
        assertEquals(999_999.0, reDecoded.getOrCreateProfile(playerId).getPurse(), 1e-6);
    }

    @Test
    void profileManagementGuiFormattingAndLoreHelpers() {
        assertEquals("Just now", ProfileManagementGui.formatProfileAge(15_000L));
        assertEquals("1 minute", ProfileManagementGui.formatProfileAge(60_000L));
        assertEquals("12 minutes", ProfileManagementGui.formatProfileAge(12 * 60_000L));
        assertEquals("3 hours, 15 minutes", ProfileManagementGui.formatProfileAge((3 * 60 + 15) * 60_000L));
        assertEquals("27 days, 13 hours", ProfileManagementGui.formatProfileAge((27L * 24 + 13) * 3_600_000L));
        assertEquals("6 months, 4 days", ProfileManagementGui.formatProfileAge((6L * 30 + 4) * 86_400_000L));
        assertEquals("1 year", ProfileManagementGui.formatProfileAge(365L * 86_400_000L));

        assertEquals(ChatFormatting.AQUA, ProfileManagementGui.ageColor(1000L));
        assertEquals(ChatFormatting.BLUE, ProfileManagementGui.ageColor(10L * 86_400_000L));
        assertEquals(ChatFormatting.DARK_GREEN, ProfileManagementGui.ageColor(90L * 86_400_000L));
        assertEquals(ChatFormatting.DARK_PURPLE, ProfileManagementGui.ageColor(400L * 86_400_000L));

        assertEquals("0", ProfileManagementGui.formatPercent(0.0));
        assertEquals("97.8", ProfileManagementGui.formatPercent(97.8));
        assertEquals("1,003", ProfileManagementGui.formatPurse(1003.0));
        assertEquals("8,686,048.9", ProfileManagementGui.formatPurse(8_686_048.9));

        long created = 1_700_000_000_000L;
        long now = created + 60L * 86_400_000L;
        SkyblockProfile ironman = SkyblockProfile.createNew("Blueberry", ProfileMode.IRONMAN, created);
        ironman.setCombatXp(CombatXpManager.getXpForLevel(10));
        ironman.setPurse(1003.0);

        List<ItemStack> armor = List.of(ItemRegistry.createStack("FINAL_DESTINATION_HELMET"));
        List<Component> lore = ProfileManagementGui.buildProfileSlotLore(ironman, false, armor, now);
        List<String> lines = lore.stream().map(Component::getString).toList();

        assertEquals("Slot in use", lines.getFirst());
        assertTrue(lines.stream().anyMatch(l -> l.equals("Combat: Level X")));
        assertTrue(lines.stream().anyMatch(l -> l.startsWith("Collection Unlocked:")));
        assertTrue(lines.stream().anyMatch(l -> l.startsWith("Recipe Book Unlocked:")));
        assertTrue(lines.stream().anyMatch(l -> l.contains("Final Destination Helmet")));
        assertTrue(lines.stream().anyMatch(l -> l.equals("Purse Coins: 1,003")));
        assertTrue(lines.stream().anyMatch(l -> l.equals("Age: 2 months")));
        assertTrue(lines.stream().anyMatch(l -> l.contains("cannot trade with players")));
        assertEquals("Click to manage!", lines.getLast());

        List<Component> selectedLore = ProfileManagementGui.buildProfileSlotLore(ironman, true, List.of(), now);
        assertEquals("Selected slot", selectedLore.getFirst().getString());
        assertEquals("You are playing on this profile!", selectedLore.getLast().getString());
    }
}
