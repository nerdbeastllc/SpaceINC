package spaceinc.world;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrbitClearanceTest {
    private static final float GAP = OrbitClearance.GAP;

    @Test
    void aMoonOrbitFarEnoughOutIsLeftAlone() {
        assertEquals(100f, OrbitClearance.moon(100f, 10f, 2f));
    }

    @Test
    void aMoonOrbitInsideItsPlanetIsMovedJustOutsideTheSurface() {
        assertEquals(10f + 2f + GAP, OrbitClearance.moon(3f, 10f, 2f));
    }

    @Test
    void moonsThatWouldCrowdTogetherStackOutwardsAndKeepTheirOrder() {
        float[] orbits = OrbitClearance.moons(new float[] {30f, 4f, 5f}, new float[] {1f, 1f, 1f}, 10f);

        assertEquals(10f + 1f + GAP, orbits[1]);
        assertEquals(orbits[1] + 1f + 1f + GAP, orbits[2]);
        assertEquals(orbits[2] + 1f + 1f + GAP, orbits[0]);
    }

    @Test
    void moonsAlreadyApartAreLeftAlone() {
        assertArrayEquals(new float[] {40f, 80f},
            OrbitClearance.moons(new float[] {40f, 80f}, new float[] {1f, 2f}, 10f));
    }

    @Test
    void aStationClearsItsPlanet() {
        assertEquals(10f + 2.4f + GAP, OrbitClearance.station(1f, 10f, 2.4f), 1e-4f);
        assertEquals(90f, OrbitClearance.station(90f, 10f, 2.4f));
    }

    @Test
    void planetsKeepOutOfTheStarAndOffEachOthersMoons() {
        float[] orbits = OrbitClearance.planets(new float[] {50f, 20f, 25f}, new float[] {4f, 30f, 3f}, 40f);

        assertEquals(40f + 30f + GAP, orbits[1]);
        assertEquals(orbits[1] + 30f + 3f + GAP, orbits[2]);
        assertTrue(orbits[0] >= orbits[2] + 3f + 4f + GAP);
    }

    @Test
    void planetsFarEnoughApartKeepTheirDistances() {
        assertArrayEquals(new float[] {200f, 400f},
            OrbitClearance.planets(new float[] {200f, 400f}, new float[] {5f, 5f}, 50f));
    }

    @Test
    void aClosePairOfStarsIsPulledApartInProportion() {
        float[] orbits = OrbitClearance.starGroup(new float[] {22f, 24f}, new float[] {92f, 74f}, 0f);

        assertTrue(orbits[0] + orbits[1] >= 92f + 74f + GAP);
        assertEquals(22f / 24f, orbits[0] / orbits[1], 1e-4f);
    }

    @Test
    void aWidePairOfStarsIsLeftAlone() {
        assertArrayEquals(new float[] {220f, 240f},
            OrbitClearance.starGroup(new float[] {220f, 240f}, new float[] {92f, 74f}, 0f));
    }

    @Test
    void aStarCirclingOutsideAGroupClearsTheGroup() {
        float[] orbits = OrbitClearance.starGroup(new float[] {48f}, new float[] {30f}, 200f);

        assertEquals(200f + 30f + GAP, orbits[0], 1e-3f);
    }
}
