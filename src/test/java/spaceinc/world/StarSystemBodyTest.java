package spaceinc.world;

import spaceinc.testsupport.WorldTestSupport;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The bodies a star system is made of. */
class StarSystemBodyTest {
    private static final StarSystem.BodyPalette GREY = new StarSystem.BodyPalette(
        new Vector3f(0.5f), new Vector3f(0.5f), new Vector3f(0.5f));

    private static StarSystem.OrbitSpec still() {
        return new StarSystem.OrbitSpec(10f, 0f, 0.1f, 0f);
    }

    @ParameterizedTest
    @CsvSource({
        "0, TERRAN WORLD", "1, GAS GIANT", "2, ROCKY TERRESTRIAL", "3, VENUSIAN WORLD",
        "4, MARTIAN TERRESTRIAL", "5, ICE GIANT", "7, ROCKY TERRESTRIAL"})
    void planetsAreCategorisedByType(int type, String category) {
        StarSystem.Planet p = new StarSystem.Planet("P", type, 1f, still(), 0f, false, GREY);

        assertEquals(category, p.getCategory());
    }

    @Test
    void aBinaryPlanetIsCategorisedAsSuchWhateverItsType() {
        StarSystem.Planet p = new StarSystem.Planet("P", 1, 1f, still(), 0f, false, true, 1f, GREY);

        assertEquals("BINARY DWARF PLANET", p.getCategory());
    }

    @ParameterizedTest
    @CsvSource({
        "IO, 6, VOLCANIC MOON", "TITAN, 7, HAZY HYDROCARBON MOON", "EUROPA, 7, ICY OCEAN MOON",
        "LUNA, 2, ROCKY / CRATERED MOON"})
    void moonsAreCategorisedByNameAndType(String name, int type, String category) {
        StarSystem.Moon m = new StarSystem.Moon(name, type, 1f, still(), GREY);

        assertEquals(category, m.category);
        assertTrue(m.deposits.size() >= 3);
    }

    @Test
    void addingAMoonReturnsThePlanetForChaining() {
        StarSystem.Planet p = new StarSystem.Planet("P", 0, 1f, still(), 0f, false, GREY);
        StarSystem.Moon moon = new StarSystem.Moon("M", 2, 1f, still(), GREY);

        assertEquals(1, p.addMoon(moon).moons.size());
    }

    @Test
    void paletteColoursAreBrightenedAwayFromGrey() {
        StarSystem.BodyPalette palette = new StarSystem.BodyPalette(
            new Vector3f(0.5f, 0.5f, 0.5f), new Vector3f(0.8f, 0.4f, 0.4f), new Vector3f(0f, 0f, 0f));

        WorldTestSupport.assertNear(new Vector3f(0.54f), palette.colorA, 0.001f);
        assertTrue(palette.colorB.x - palette.colorB.y > 0.4f, "contrast grows: " + palette.colorB);
    }

    @Test
    void paletteColoursStayWithinTheirLimits() {
        StarSystem.BodyPalette palette = new StarSystem.BodyPalette(
            new Vector3f(2f, 2f, 2f), new Vector3f(1f, 0f, 0f), new Vector3f(0.5f));

        assertEquals(new Vector3f(1.35f), palette.colorA);
        assertEquals(0f, palette.colorB.y);
    }

    @Test
    void aStarWithNoOrbitStaysAtTheCentre() {
        StarSystem.StarBody star = new StarSystem.StarBody("A", "A", StarSystem.StarType.G_SOL_YELLOW,
            new StarSystem.OrbitSpec(0.05f, 1f, 1f, 0.5f));

        star.updatePosition(3f);

        assertEquals(new Vector3f(), star.position);
        assertEquals(4.0, star.angle, 1e-9);
    }

    @Test
    void aStarsInclinedOrbitLiftsItOutOfThePlane() {
        StarSystem.StarBody star = new StarSystem.StarBody("C", "C", StarSystem.StarType.M_RED_DWARF,
            new StarSystem.OrbitSpec(100f, (float) (Math.PI / 2), 0f, (float) (Math.PI / 6)));

        WorldTestSupport.assertNear(new Vector3f(0f, 50f, 86.6025f), star.position, 0.001f);
    }
}
