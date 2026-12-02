package spaceinc.world;

import spaceinc.items.ElementRarity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AsteroidTypeTest {
    @ParameterizedTest
    @CsvSource({"STONY, BELT ASTEROID, STONY ASTEROID, 0", "ICY_COMET, OORT COMET, ICY PLANETESIMAL, 1",
        "METALLIC, METALLIC ASTEROID, METALLIC ASTEROID, 2"})
    void eachKindHasItsNamesAndItsSurfaceInTheShader(AsteroidType type, String prefix, String category,
                                                     float surface) {
        assertEquals(prefix, type.namePrefix);
        assertEquals(category, type.category);
        assertEquals(surface, type.shaderSurfaceType);
    }

    @ParameterizedTest
    @EnumSource(AsteroidType.class)
    void everyKindsColoursStayVisible(AsteroidType type) {
        assertTrue(type.baseTone > 0f && type.toneSpan > 0f);
        assertTrue(type.mulR > 0f && type.mulG > 0f && type.mulB > 0f);
    }

    @Test
    void cometsLookBlueAndStonyAsteroidsWarm() {
        assertTrue(AsteroidType.ICY_COMET.mulB > AsteroidType.ICY_COMET.mulR);
        assertTrue(AsteroidType.STONY.mulR > AsteroidType.STONY.mulB);
    }

    @Test
    void elementsRunFromCommonToRare() {
        assertEquals(List.of(ElementRarity.COMMON, ElementRarity.UNCOMMON, ElementRarity.RARE),
            Arrays.asList(ElementRarity.values()));
    }
}
