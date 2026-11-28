package catgirlclaude.slayersim.data;

import catgirlclaude.slayersim.items.ItemCategory;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EquipmentAndLoadoutLogicTest {

    @Test
    void mapsItemCategoriesToEquipmentSlotTypes() {
        assertEquals(EquipmentStorage.EquipmentSlotType.NECKLACE,
                EquipmentStorage.EquipmentSlotType.fromCategory(ItemCategory.NECKLACE));
        assertEquals(EquipmentStorage.EquipmentSlotType.CLOAK,
                EquipmentStorage.EquipmentSlotType.fromCategory(ItemCategory.CLOAK));
        assertEquals(EquipmentStorage.EquipmentSlotType.BELT,
                EquipmentStorage.EquipmentSlotType.fromCategory(ItemCategory.BELT));
        assertEquals(EquipmentStorage.EquipmentSlotType.GLOVES,
                EquipmentStorage.EquipmentSlotType.fromCategory(ItemCategory.GLOVES));
        assertNull(EquipmentStorage.EquipmentSlotType.fromCategory(ItemCategory.SWORD));
    }

    @Test
    void loadoutStorageSavesLooksUpDeletesAndEnforcesCap() {
        LoadoutStorage storage = LoadoutStorage.empty();
        for (int i = 1; i <= LoadoutStorage.MAX_LOADOUTS; i++) {
            assertTrue(storage.save(new LoadoutPreset(
                    "Set_" + i,
                    List.of(), List.of(), List.of(),
                    1000, "hurtful", Map.of(), 0.0, Optional.empty()
            )));
        }
        assertEquals(LoadoutStorage.MAX_LOADOUTS, storage.size());
        assertFalse(storage.save(new LoadoutPreset(
                "Overflow",
                List.of(), List.of(), List.of(),
                1000, "hurtful", Map.of(), 0.0, Optional.empty()
        )));

        assertNotNull(storage.get("set_1"));
        assertTrue(storage.delete("SET_1"));
        assertNull(storage.get("Set_1"));
        assertEquals(LoadoutStorage.MAX_LOADOUTS - 1, storage.size());
    }
}
