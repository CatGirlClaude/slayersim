package catgirlclaude.slayersim.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Optional;

/**
 * Persistent storage for the 4 SkyBlock equipment slots (Necklace, Cloak, Belt, Gloves)
 * and active wardrobe preset index.
 */
public final class EquipmentStorage {

    public static final Codec<EquipmentStorage> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.optionalFieldOf("necklace").forGetter(EquipmentStorage::getNecklaceId),
            Codec.STRING.optionalFieldOf("cloak").forGetter(EquipmentStorage::getCloakId),
            Codec.STRING.optionalFieldOf("belt").forGetter(EquipmentStorage::getBeltId),
            Codec.STRING.optionalFieldOf("gloves").forGetter(EquipmentStorage::getGlovesId),
            Codec.INT.optionalFieldOf("wardrobe_slot", 0).forGetter(EquipmentStorage::getSelectedWardrobeSlot)
    ).apply(instance, EquipmentStorage::new));

    private Optional<String> necklaceId;
    private Optional<String> cloakId;
    private Optional<String> beltId;
    private Optional<String> glovesId;
    private int selectedWardrobeSlot;

    public EquipmentStorage(
            Optional<String> necklaceId,
            Optional<String> cloakId,
            Optional<String> beltId,
            Optional<String> glovesId,
            int selectedWardrobeSlot
    ) {
        this.necklaceId = necklaceId == null ? Optional.empty() : necklaceId;
        this.cloakId = cloakId == null ? Optional.empty() : cloakId;
        this.beltId = beltId == null ? Optional.empty() : beltId;
        this.glovesId = glovesId == null ? Optional.empty() : glovesId;
        this.selectedWardrobeSlot = Math.max(0, selectedWardrobeSlot);
    }

    public static EquipmentStorage empty() {
        return new EquipmentStorage(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), 0);
    }

    public Optional<String> getNecklaceId() {
        return necklaceId;
    }

    public void setNecklaceId(String id) {
        this.necklaceId = Optional.ofNullable(id);
    }

    public Optional<String> getCloakId() {
        return cloakId;
    }

    public void setCloakId(String id) {
        this.cloakId = Optional.ofNullable(id);
    }

    public Optional<String> getBeltId() {
        return beltId;
    }

    public void setBeltId(String id) {
        this.beltId = Optional.ofNullable(id);
    }

    public Optional<String> getGlovesId() {
        return glovesId;
    }

    public void setGlovesId(String id) {
        this.glovesId = Optional.ofNullable(id);
    }

    public int getSelectedWardrobeSlot() {
        return selectedWardrobeSlot;
    }

    public void setSelectedWardrobeSlot(int selectedWardrobeSlot) {
        this.selectedWardrobeSlot = Math.max(0, selectedWardrobeSlot);
    }
}
