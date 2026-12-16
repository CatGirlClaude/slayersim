package catgirlclaude.slayersim.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Per-player multi-profile container holding up to {@value #MAX_SLOTS} SkyBlock profile slots
 * ({@code 0..4}) and tracking the currently active slot.
 */
public final class PlayerProfiles {

    public static final int MAX_SLOTS = 5;

    public static final Codec<PlayerProfiles> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("active_slot", 0).forGetter(PlayerProfiles::getActiveSlot),
            Codec.unboundedMap(Codec.STRING, SkyblockProfile.CODEC)
                    .optionalFieldOf("slots", Map.of())
                    .forGetter(PlayerProfiles::encodeSlots)
    ).apply(instance, PlayerProfiles::fromCodec));

    private final SkyblockProfile[] slots = new SkyblockProfile[MAX_SLOTS];
    private int activeSlot;
    private transient Runnable dirtyCallback;

    public PlayerProfiles() {
        this(0, Map.of(), ThreadLocalRandom.current(), System.currentTimeMillis());
    }

    private PlayerProfiles(int activeSlot, Map<Integer, SkyblockProfile> loadedSlots, Random rng, long nowMillis) {
        Set<String> usedNames = new HashSet<>();
        if (loadedSlots != null) {
            for (Map.Entry<Integer, SkyblockProfile> entry : loadedSlots.entrySet()) {
                Integer slotIdx = entry.getKey();
                SkyblockProfile profile = entry.getValue();
                if (slotIdx == null || slotIdx < 0 || slotIdx >= MAX_SLOTS || profile == null) {
                    continue;
                }
                ensureProfileMetadata(profile, usedNames, rng, nowMillis);
                slots[slotIdx] = profile;
            }
        }

        if (getProfileCount() == 0) {
            String fruit = ProfileFruitNames.pickUnused(usedNames, rng);
            slots[0] = SkyblockProfile.createNew(fruit, ProfileMode.CLASSIC, nowMillis);
            this.activeSlot = 0;
        } else {
            this.activeSlot = (activeSlot >= 0 && activeSlot < MAX_SLOTS && slots[activeSlot] != null)
                    ? activeSlot
                    : getOccupiedSlots().getFirst();
        }
    }

    private static PlayerProfiles fromCodec(int activeSlot, Map<String, SkyblockProfile> rawSlots) {
        Map<Integer, SkyblockProfile> parsed = new HashMap<>();
        if (rawSlots != null) {
            for (Map.Entry<String, SkyblockProfile> entry : rawSlots.entrySet()) {
                try {
                    int idx = Integer.parseInt(entry.getKey().trim());
                    if (idx >= 0 && idx < MAX_SLOTS && entry.getValue() != null) {
                        parsed.put(idx, entry.getValue());
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return new PlayerProfiles(activeSlot, parsed, ThreadLocalRandom.current(), System.currentTimeMillis());
    }

    public static PlayerProfiles createDefault() {
        return new PlayerProfiles();
    }

    public static PlayerProfiles fromLegacyProfile(SkyblockProfile legacy, Random rng, long nowMillis) {
        if (legacy == null) {
            return new PlayerProfiles(0, Map.of(), rng, nowMillis);
        }
        return new PlayerProfiles(0, Map.of(0, legacy), rng, nowMillis);
    }

    private static void ensureProfileMetadata(
            SkyblockProfile profile,
            Set<String> usedNames,
            Random rng,
            long nowMillis
    ) {
        if (profile.getCreatedAtMillis() <= 0L) {
            profile.setCreatedAtMillis(nowMillis > 0L ? nowMillis : System.currentTimeMillis());
        }
        String candidate = profile.hasAssignedProfileName() ? profile.getProfileName() : "";
        if (candidate.isBlank() || usedNames.contains(candidate.toLowerCase(Locale.ROOT))) {
            candidate = ProfileFruitNames.pickUnused(usedNames, rng);
            profile.setProfileName(candidate);
        }
        usedNames.add(candidate.toLowerCase(Locale.ROOT));
    }

    private Map<String, SkyblockProfile> encodeSlots() {
        Map<String, SkyblockProfile> out = new LinkedHashMap<>();
        for (int i = 0; i < MAX_SLOTS; i++) {
            if (slots[i] != null) {
                out.put(Integer.toString(i), slots[i]);
            }
        }
        return out;
    }

    public void attachDirtyCallback(Runnable callback) {
        this.dirtyCallback = callback;
        for (SkyblockProfile profile : slots) {
            if (profile != null) {
                profile.attachDirtyCallback(callback);
            }
        }
    }

    private void markDirty() {
        if (dirtyCallback != null) {
            dirtyCallback.run();
        }
    }

    public int getActiveSlot() {
        return activeSlot;
    }

    public SkyblockProfile getActiveProfile() {
        SkyblockProfile active = slots[activeSlot];
        if (active == null) {
            List<Integer> occupied = getOccupiedSlots();
            if (occupied.isEmpty()) {
                slots[0] = SkyblockProfile.createNew(ProfileFruitNames.pickUnused(List.of()), ProfileMode.CLASSIC, System.currentTimeMillis());
                slots[0].attachDirtyCallback(dirtyCallback);
                activeSlot = 0;
                markDirty();
                return slots[0];
            }
            activeSlot = occupied.getFirst();
            active = slots[activeSlot];
        }
        return active;
    }

    public SkyblockProfile getProfileAt(int slot) {
        if (slot < 0 || slot >= MAX_SLOTS) {
            return null;
        }
        return slots[slot];
    }

    public boolean isSlotOccupied(int slot) {
        return getProfileAt(slot) != null;
    }

    public int getProfileCount() {
        int count = 0;
        for (SkyblockProfile profile : slots) {
            if (profile != null) {
                count++;
            }
        }
        return count;
    }

    public int getMaxSlots() {
        return MAX_SLOTS;
    }

    public List<Integer> getOccupiedSlots() {
        List<Integer> occupied = new ArrayList<>(MAX_SLOTS);
        for (int i = 0; i < MAX_SLOTS; i++) {
            if (slots[i] != null) {
                occupied.add(i);
            }
        }
        return List.copyOf(occupied);
    }

    public int findSlotByName(String name) {
        if (name == null || name.isBlank()) {
            return -1;
        }
        String target = name.trim().toLowerCase(Locale.ROOT);
        for (int i = 0; i < MAX_SLOTS; i++) {
            if (slots[i] != null && slots[i].getProfileName().toLowerCase(Locale.ROOT).equals(target)) {
                return i;
            }
        }
        return -1;
    }

    public int findFirstEmptySlot() {
        for (int i = 0; i < MAX_SLOTS; i++) {
            if (slots[i] == null) {
                return i;
            }
        }
        return -1;
    }

    public List<String> getUsedProfileNames() {
        List<String> names = new ArrayList<>(MAX_SLOTS);
        for (SkyblockProfile profile : slots) {
            if (profile != null && profile.hasAssignedProfileName()) {
                names.add(profile.getProfileName());
            }
        }
        return List.copyOf(names);
    }

    public SkyblockProfile createProfileInSlot(int slot, ProfileMode mode, Random rng, long nowMillis) {
        if (slot < 0 || slot >= MAX_SLOTS) {
            throw new IllegalArgumentException("Profile slot out of bounds: " + slot);
        }
        if (slots[slot] != null) {
            throw new IllegalStateException("Profile slot #" + (slot + 1) + " is already in use.");
        }
        String fruitName = ProfileFruitNames.pickUnused(getUsedProfileNames(), rng);
        SkyblockProfile created = SkyblockProfile.createNew(fruitName, mode, nowMillis);
        created.attachDirtyCallback(dirtyCallback);
        slots[slot] = created;
        markDirty();
        return created;
    }

    public SkyblockProfile switchActiveSlot(int targetSlot) {
        if (targetSlot < 0 || targetSlot >= MAX_SLOTS) {
            throw new IllegalArgumentException("Profile slot out of bounds: " + targetSlot);
        }
        if (slots[targetSlot] == null) {
            throw new IllegalStateException("Profile slot #" + (targetSlot + 1) + " is empty.");
        }
        if (targetSlot == activeSlot) {
            throw new IllegalStateException("Already playing on profile slot #" + (targetSlot + 1) + ".");
        }
        activeSlot = targetSlot;
        markDirty();
        return slots[targetSlot];
    }

    public SkyblockProfile deleteProfileAt(int slot) {
        if (slot < 0 || slot >= MAX_SLOTS) {
            throw new IllegalArgumentException("Profile slot out of bounds: " + slot);
        }
        if (slots[slot] == null) {
            throw new IllegalStateException("Profile slot #" + (slot + 1) + " is empty.");
        }
        if (slot == activeSlot) {
            throw new IllegalStateException("Cannot delete your currently active profile.");
        }
        if (getProfileCount() <= 1) {
            throw new IllegalStateException("Cannot delete your only remaining profile.");
        }
        SkyblockProfile removed = slots[slot];
        slots[slot] = null;
        markDirty();
        return removed;
    }
}
