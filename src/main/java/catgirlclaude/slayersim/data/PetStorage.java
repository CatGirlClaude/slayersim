package catgirlclaude.slayersim.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistent storage for a player's owned pets, active pet selection,
 * Exp Share slots, slot capacity, visibility preferences, and active Kat upgrade.
 */
public final class PetStorage {

    public static final int DEFAULT_MAX_PET_SLOTS = 28;
    public static final int SLOTS_PER_PAGE = 28;
    public static final int MAX_PET_SLOTS_CAP = 280;
    public static final int MAX_EXP_SHARE_SLOTS = 3;

    public enum PetVisibilityMode {
        SHOW_ALL("show_all", "Show all pets"),
        HIDE_ALL("hide_all", "Hide all pets"),
        ONLY_YOUR_PET("only_your_pet", "Only your pet");

        public static final Codec<PetVisibilityMode> CODEC = Codec.STRING.comapFlatMap(
                PetVisibilityMode::fromIdResult,
                PetVisibilityMode::id
        );

        private final String id;
        private final String displayName;

        PetVisibilityMode(String id, String displayName) {
            this.id = id;
            this.displayName = displayName;
        }

        public String id() {
            return id;
        }

        public String displayName() {
            return displayName;
        }

        public PetVisibilityMode next() {
            PetVisibilityMode[] all = values();
            return all[(ordinal() + 1) % all.length];
        }

        public static PetVisibilityMode fromId(String id) {
            if (id == null) {
                return SHOW_ALL;
            }
            for (PetVisibilityMode mode : values()) {
                if (mode.id.equalsIgnoreCase(id) || mode.name().equalsIgnoreCase(id)) {
                    return mode;
                }
            }
            return SHOW_ALL;
        }

        private static DataResult<PetVisibilityMode> fromIdResult(String id) {
            for (PetVisibilityMode mode : values()) {
                if (mode.id.equalsIgnoreCase(id) || mode.name().equalsIgnoreCase(id)) {
                    return DataResult.success(mode);
                }
            }
            return DataResult.error(() -> "Unknown PetVisibilityMode: " + id);
        }
    }

    public record PetRecord(
            String id,
            String petTypeId,
            String rarity,
            double xp,
            Optional<String> heldItemId,
            boolean favorite,
            int candyUsed
    ) {
        public static final Codec<PetRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("id").forGetter(PetRecord::id),
                Codec.STRING.fieldOf("pet_type_id").forGetter(PetRecord::petTypeId),
                Codec.STRING.fieldOf("rarity").forGetter(PetRecord::rarity),
                Codec.DOUBLE.optionalFieldOf("xp", 0.0).forGetter(PetRecord::xp),
                Codec.STRING.optionalFieldOf("held_item_id").forGetter(PetRecord::heldItemId),
                Codec.BOOL.optionalFieldOf("favorite", false).forGetter(PetRecord::favorite),
                Codec.INT.optionalFieldOf("candy_used", 0).forGetter(PetRecord::candyUsed)
        ).apply(instance, PetRecord::new));

        public PetRecord(
                String id,
                String petTypeId,
                String rarity,
                double xp,
                Optional<String> heldItemId
        ) {
            this(id, petTypeId, rarity, xp, heldItemId, false, 0);
        }

        public PetRecord {
            id = (id == null || id.isBlank()) ? UUID.randomUUID().toString() : id;
            petTypeId = normalizeTypeId(petTypeId);
            rarity = (rarity == null || rarity.isBlank()) ? "COMMON" : rarity.trim().toUpperCase(Locale.ROOT);
            xp = Math.max(0.0, xp);
            heldItemId = heldItemId == null ? Optional.empty() : heldItemId.map(s -> s.trim().toUpperCase(Locale.ROOT));
            candyUsed = Math.max(0, candyUsed);
        }

        public static String normalizeTypeId(String raw) {
            if (raw == null || raw.isBlank()) {
                return "ENDERMAN";
            }
            String upper = raw.trim().toUpperCase(Locale.ROOT);
            if ("WISP".equals(upper)) {
                return "SUBZERO_WISP";
            }
            return upper;
        }

        public PetRecord withXp(double nextXp) {
            return new PetRecord(id, petTypeId, rarity, nextXp, heldItemId, favorite, candyUsed);
        }

        public PetRecord withRarity(String nextRarity) {
            return new PetRecord(id, petTypeId, nextRarity, xp, heldItemId, favorite, candyUsed);
        }

        public PetRecord withHeldItem(Optional<String> nextHeldItemId) {
            return new PetRecord(id, petTypeId, rarity, xp, nextHeldItemId, favorite, candyUsed);
        }

        public PetRecord withFavorite(boolean nextFavorite) {
            return new PetRecord(id, petTypeId, rarity, xp, heldItemId, nextFavorite, candyUsed);
        }

        public PetRecord withId(String nextId) {
            return new PetRecord(nextId, petTypeId, rarity, xp, heldItemId, favorite, candyUsed);
        }
    }

    public record KatUpgrade(
            PetRecord pet,
            String targetRarity,
            long startedAtEpochMs,
            long finishesAtEpochMs,
            long totalDurationMs
    ) {
        public static final Codec<KatUpgrade> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                PetRecord.CODEC.fieldOf("pet").forGetter(KatUpgrade::pet),
                Codec.STRING.fieldOf("target_rarity").forGetter(KatUpgrade::targetRarity),
                Codec.LONG.fieldOf("started_at_epoch_ms").forGetter(KatUpgrade::startedAtEpochMs),
                Codec.LONG.fieldOf("finishes_at_epoch_ms").forGetter(KatUpgrade::finishesAtEpochMs),
                Codec.LONG.fieldOf("total_duration_ms").forGetter(KatUpgrade::totalDurationMs)
        ).apply(instance, KatUpgrade::new));

        public KatUpgrade {
            targetRarity = (targetRarity == null || targetRarity.isBlank())
                    ? "UNCOMMON"
                    : targetRarity.trim().toUpperCase(Locale.ROOT);
            totalDurationMs = Math.max(0L, totalDurationMs);
        }

        public long remainingMs(long nowEpochMs) {
            return Math.max(0L, finishesAtEpochMs - nowEpochMs);
        }

        public boolean isComplete(long nowEpochMs) {
            return nowEpochMs >= finishesAtEpochMs;
        }

        public KatUpgrade skipMs(long deltaMs) {
            if (deltaMs <= 0L) {
                return this;
            }
            long nextFinish = finishesAtEpochMs - deltaMs;
            return new KatUpgrade(pet, targetRarity, startedAtEpochMs, nextFinish, totalDurationMs);
        }
    }

    public static final Codec<PetStorage> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            PetRecord.CODEC.listOf().optionalFieldOf("owned_pets", List.of()).forGetter(PetStorage::getOwnedPets),
            Codec.STRING.optionalFieldOf("active_pet_id").forGetter(PetStorage::getActivePetId),
            Codec.STRING.listOf().optionalFieldOf("exp_share_pet_ids", List.of()).forGetter(PetStorage::getExpSharePetIds),
            Codec.INT.optionalFieldOf("max_pet_slots", DEFAULT_MAX_PET_SLOTS).forGetter(PetStorage::getMaxPetSlots),
            PetVisibilityMode.CODEC.optionalFieldOf("visibility_mode", PetVisibilityMode.SHOW_ALL).forGetter(PetStorage::getVisibilityMode),
            Codec.BOOL.optionalFieldOf("show_nametags", true).forGetter(PetStorage::isShowNametags),
            KatUpgrade.CODEC.optionalFieldOf("active_kat_upgrade").forGetter(PetStorage::getActiveKatUpgrade)
    ).apply(instance, PetStorage::new));

    private final List<PetRecord> ownedPets;
    private Optional<String> activePetId;
    private final List<String> expSharePetIds;
    private int maxPetSlots;
    private PetVisibilityMode visibilityMode;
    private boolean showNametags;
    private Optional<KatUpgrade> activeKatUpgrade;

    public PetStorage(List<PetRecord> ownedPets, Optional<String> activePetId) {
        this(ownedPets, activePetId, List.of(), DEFAULT_MAX_PET_SLOTS, PetVisibilityMode.SHOW_ALL, true, Optional.empty());
    }

    public PetStorage(
            List<PetRecord> ownedPets,
            Optional<String> activePetId,
            List<String> expSharePetIds,
            int maxPetSlots,
            PetVisibilityMode visibilityMode,
            boolean showNametags,
            Optional<KatUpgrade> activeKatUpgrade
    ) {
        this.ownedPets = new ArrayList<>(ownedPets != null ? ownedPets : List.of());
        this.activePetId = activePetId == null ? Optional.empty() : activePetId;
        this.expSharePetIds = new ArrayList<>();
        if (expSharePetIds != null) {
            for (String id : expSharePetIds) {
                if (id != null && !id.isBlank() && !this.expSharePetIds.contains(id) && this.expSharePetIds.size() < MAX_EXP_SHARE_SLOTS) {
                    this.expSharePetIds.add(id);
                }
            }
        }
        this.maxPetSlots = Math.clamp(maxPetSlots, DEFAULT_MAX_PET_SLOTS, MAX_PET_SLOTS_CAP);
        this.visibilityMode = visibilityMode == null ? PetVisibilityMode.SHOW_ALL : visibilityMode;
        this.showNametags = showNametags;
        this.activeKatUpgrade = activeKatUpgrade == null ? Optional.empty() : activeKatUpgrade;
    }

    public static PetStorage empty() {
        return new PetStorage(List.of(), Optional.empty());
    }

    public List<PetRecord> getOwnedPets() {
        return Collections.unmodifiableList(ownedPets);
    }

    public Optional<String> getActivePetId() {
        return activePetId;
    }

    public Optional<PetRecord> getActivePet() {
        if (activePetId.isEmpty()) {
            return Optional.empty();
        }
        String target = activePetId.get();
        return ownedPets.stream().filter(p -> p.id().equals(target)).findFirst();
    }

    public Optional<PetRecord> findPet(String petId) {
        if (petId == null || petId.isBlank()) {
            return Optional.empty();
        }
        return ownedPets.stream().filter(p -> p.id().equals(petId)).findFirst();
    }

    public boolean hasSpace() {
        return ownedPets.size() < maxPetSlots;
    }

    public boolean addPet(PetRecord record) {
        if (record == null || !hasSpace()) {
            return false;
        }
        PetRecord toInsert = findPet(record.id()).isPresent()
                ? record.withId(UUID.randomUUID().toString())
                : record;
        ownedPets.add(toInsert);
        return true;
    }

    public void addOrReplacePet(PetRecord record) {
        if (record == null) {
            return;
        }
        for (int i = 0; i < ownedPets.size(); i++) {
            if (ownedPets.get(i).id().equals(record.id())) {
                ownedPets.set(i, record);
                return;
            }
        }
        ownedPets.add(record);
    }

    public Optional<PetRecord> removePet(String petId) {
        if (petId == null) {
            return Optional.empty();
        }
        for (int i = 0; i < ownedPets.size(); i++) {
            if (ownedPets.get(i).id().equals(petId)) {
                PetRecord removed = ownedPets.remove(i);
                if (activePetId.isPresent() && activePetId.get().equals(petId)) {
                    activePetId = Optional.empty();
                }
                expSharePetIds.remove(petId);
                return Optional.of(removed);
            }
        }
        return Optional.empty();
    }

    public void setActivePetId(String petId) {
        this.activePetId = (petId == null || petId.isBlank()) ? Optional.empty() : Optional.of(petId);
    }

    public boolean toggleFavorite(String petId) {
        for (int i = 0; i < ownedPets.size(); i++) {
            PetRecord record = ownedPets.get(i);
            if (record.id().equals(petId)) {
                boolean next = !record.favorite();
                ownedPets.set(i, record.withFavorite(next));
                return next;
            }
        }
        return false;
    }

    public List<String> getExpSharePetIds() {
        expSharePetIds.removeIf(id -> findPet(id).isEmpty());
        return Collections.unmodifiableList(expSharePetIds);
    }

    public boolean isInExpShare(String petId) {
        return petId != null && expSharePetIds.contains(petId);
    }

    public boolean toggleExpShare(String petId) {
        if (petId == null || findPet(petId).isEmpty()) {
            return false;
        }
        if (expSharePetIds.remove(petId)) {
            return true;
        }
        if (expSharePetIds.size() >= MAX_EXP_SHARE_SLOTS) {
            return false;
        }
        expSharePetIds.add(petId);
        return true;
    }

    public void removeFromExpShare(String petId) {
        if (petId != null) {
            expSharePetIds.remove(petId);
        }
    }

    public int getMaxPetSlots() {
        return Math.max(maxPetSlots, ownedPets.size());
    }

    public boolean canExpandPetSlots() {
        return maxPetSlots < MAX_PET_SLOTS_CAP;
    }

    public boolean expandPetSlots() {
        if (!canExpandPetSlots()) {
            return false;
        }
        maxPetSlots = Math.min(MAX_PET_SLOTS_CAP, maxPetSlots + SLOTS_PER_PAGE);
        return true;
    }

    public PetVisibilityMode getVisibilityMode() {
        return visibilityMode;
    }

    public void setVisibilityMode(PetVisibilityMode visibilityMode) {
        this.visibilityMode = visibilityMode == null ? PetVisibilityMode.SHOW_ALL : visibilityMode;
    }

    public boolean isShowNametags() {
        return showNametags;
    }

    public void setShowNametags(boolean showNametags) {
        this.showNametags = showNametags;
    }

    public Optional<KatUpgrade> getActiveKatUpgrade() {
        return activeKatUpgrade;
    }

    public void setKatUpgrade(KatUpgrade upgrade) {
        this.activeKatUpgrade = Optional.ofNullable(upgrade);
    }

    public void clearKatUpgrade() {
        this.activeKatUpgrade = Optional.empty();
    }
}
