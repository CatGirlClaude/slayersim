package catgirlclaude.slayersim.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Persistent storage for a player's owned pets and active pet selection.
 */
public final class PetStorage {

    public record PetRecord(
            String id,
            String petTypeId,
            String rarity,
            double xp,
            Optional<String> heldItemId
    ) {
        public static final Codec<PetRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("id").forGetter(PetRecord::id),
                Codec.STRING.fieldOf("pet_type_id").forGetter(PetRecord::petTypeId),
                Codec.STRING.fieldOf("rarity").forGetter(PetRecord::rarity),
                Codec.DOUBLE.optionalFieldOf("xp", 0.0).forGetter(PetRecord::xp),
                Codec.STRING.optionalFieldOf("held_item_id").forGetter(PetRecord::heldItemId)
        ).apply(instance, PetRecord::new));
    }

    public static final Codec<PetStorage> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            PetRecord.CODEC.listOf().optionalFieldOf("owned_pets", List.of()).forGetter(PetStorage::getOwnedPets),
            Codec.STRING.optionalFieldOf("active_pet_id").forGetter(PetStorage::getActivePetId)
    ).apply(instance, PetStorage::new));

    private final List<PetRecord> ownedPets;
    private Optional<String> activePetId;

    public PetStorage(List<PetRecord> ownedPets, Optional<String> activePetId) {
        this.ownedPets = new ArrayList<>(ownedPets);
        this.activePetId = activePetId == null ? Optional.empty() : activePetId;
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

    public void addOrReplacePet(PetRecord record) {
        ownedPets.removeIf(p -> p.id().equals(record.id()));
        ownedPets.add(record);
    }

    public void setActivePetId(String petId) {
        this.activePetId = Optional.ofNullable(petId);
    }
}
