package spaceinc.structures;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StructureTypeTest {
    @ParameterizedTest
    @CsvSource({"PLAYER_STATION, PLAYER BASE STATION, 8, 340", "STORAGE_DEPOT, ORBITAL STORAGE DEPOT, 4, 180",
        "ORBITAL_FACTORY, ORBITAL FACTORY, 6, 240", "WEAPON_BATTERY, ORBITAL WEAPON BATTERY, 6, 208",
        "SHIELD_ARRAY, AREA SHIELD GENERATOR, 6, 236"})
    void eachStructureHasANameAndABillOfParts(StructureType type, String name, int kinds, int parts) {
        assertEquals(name, type.displayName);
        assertEquals(kinds, type.cost.size());
        assertEquals(parts, type.cost.values().stream().mapToInt(Integer::intValue).sum());
    }

    @ParameterizedTest
    @EnumSource(StructureType.class)
    void everyStructureHasASizeADescriptionAndOnlyRealQuantities(StructureType type) {
        assertTrue(type.radius > 0f && !type.description.isBlank());
        assertTrue(type.cost.values().stream().allMatch(count -> count > 0));
    }

    @ParameterizedTest
    @EnumSource(StructureType.class)
    void aBillOfPartsCannotBeChanged(StructureType type) {
        assertThrows(UnsupportedOperationException.class, () -> type.cost.put("SUB_HULL_PLATE", 1));
    }

    @Test
    void partsAreListedInTheOrderTheyAreWritten() {
        assertEquals(List.of("SUB_STRUCTURAL_BEAM", "SUB_HULL_PLATE", "SUB_DECK_PLATING", "SUB_WIRE_HARNESS"),
            List.copyOf(StructureType.STORAGE_DEPOT.cost.keySet()));
    }
}
