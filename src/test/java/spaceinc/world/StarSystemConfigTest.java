package spaceinc.world;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Also covers {@link JumpGateStyle}, which only this configuration builds. */
class StarSystemConfigTest {
    private static final float BODY = StarSystemConfig.bodyScale();
    private static final float DISTANCE = StarSystemConfig.distanceScale();

    private static StarSystem.Planet planet(List<StarSystem.Planet> planets, String name) {
        return planets.stream().filter(p -> p.name.equals(name)).findFirst().orElseThrow();
    }

    @Test
    void worldScaleComesFromConfig() {
        assertEquals(4f, BODY);
        assertEquals(10f, DISTANCE);
    }

    @Test
    void jumpGatesLookAsConfigured() {
        JumpGateStyle style = StarSystemConfig.jumpGateStyle();

        assertEquals(new JumpGateStyle(24f, 9f, 1.7f, 4.5f, 1f), style);
    }

    @ParameterizedTest
    @EnumSource(StarSystem.StarType.class)
    void everyStarTypeIsFullyDefined(StarSystem.StarType type) {
        assertAll(
            () -> assertFalse(type.displayName.isEmpty()),
            () -> assertTrue(type.radius > 0f),
            () -> assertTrue(type.granulationScale > 0f),
            () -> assertTrue(type.hdrIntensity > 0f),
            () -> assertTrue(type.lightColor.length() > 0f),
            () -> assertTrue(type.coronaColor.length() > 0f));
    }

    @Test
    void starTypesTakeTheirConfiguredValuesWithBodiesScaled() {
        StarSystem.StarType sun = StarSystem.StarType.G_SOL_YELLOW;
        sun.radius = 0f;

        StarSystemConfig.applyStarType(sun);

        assertEquals(14.5f * BODY, sun.radius, 0.001f);
        assertEquals(new Vector3f(1.00f, 0.96f, 0.64f), sun.hotColor);
        assertEquals("SOL-CLASS G2V (YELLOW DWARF)", sun.displayName);
    }

    @Test
    void listedStarsAreLoadedWithScaledOrbits() {
        List<StarSystem.StarBody> stars =
            StarSystemConfig.loadSystemStars("CENTAURI", "ignored", StarSystem.StarType.WHITE_DWARF);

        assertEquals(3, stars.size());
        StarSystem.StarBody proxima = stars.get(2);
        assertEquals("PROXIMA CENTAURI", proxima.name);
        assertEquals(StarSystem.StarType.M_RED_DWARF, proxima.starType);
        assertEquals(480f * DISTANCE, proxima.orbitRadius, 0.01f);
        assertEquals(proxima.orbitRadius, proxima.position.length(), 0.1f);
    }

    @Test
    void anUnlistedSystemGetsOneStillStar() {
        List<StarSystem.StarBody> stars =
            StarSystemConfig.loadSystemStars("NOWHERE", "LONE STAR", StarSystem.StarType.WHITE_DWARF);

        assertEquals(1, stars.size());
        StarSystem.StarBody only = stars.get(0);
        assertEquals("A", only.id);
        assertEquals("LONE STAR", only.name);
        assertEquals(StarSystem.StarType.WHITE_DWARF, only.starType);
        assertEquals(new Vector3f(), only.position);
    }

    @Test
    void anUnlistedSystemHasNoPlanets() {
        assertTrue(StarSystemConfig.loadSystemPlanets("NOWHERE").isEmpty());
    }

    @Test
    void solHasItsPlanetsInOrderOutward() {
        List<StarSystem.Planet> planets = StarSystemConfig.loadSystemPlanets("SOL");

        assertEquals(List.of("MERCURY", "VENUS", "EARTH", "MARS", "JUPITER", "SATURN", "URANUS", "NEPTUNE",
            "PLUTO & CHARON"), planets.stream().map(p -> p.name).toList());
        for (int i = 1; i < planets.size(); i++) {
            assertTrue(planets.get(i).orbitRadius > planets.get(i - 1).orbitRadius, planets.get(i).name);
        }
    }

    @Test
    void planetsRoundTheSameCentreAreSpacedByKepler() {
        List<StarSystem.Planet> planets = StarSystemConfig.loadSystemPlanets("SOL");
        StarSystem.Planet first = planets.get(0);
        double constant = Math.pow(first.orbitRadius, 3) * first.orbitSpeed * first.orbitSpeed;

        for (StarSystem.Planet p : planets) {
            double own = Math.pow(p.orbitRadius, 3) * p.orbitSpeed * p.orbitSpeed;
            assertEquals(constant, own, constant * 1e-3, p.name);
        }
    }

    @Test
    void planetAndMoonDetailsAreReadFromConfig() {
        StarSystem.Planet earth = planet(StarSystemConfig.loadSystemPlanets("SOL"), "EARTH");

        assertEquals(2.35f * BODY, earth.radius, 0.001f);
        assertEquals(0.14f, earth.spinSpeed);
        assertFalse(earth.hasRings);
        StarSystem.Moon luna = earth.moons.get(0);
        assertEquals("LUNA", luna.name);
        assertEquals(0.62f * BODY, luna.radius, 0.001f);
        assertEquals(5.2f * DISTANCE, luna.orbitRadius, 0.001f);
    }

    @Test
    void binaryPlanetsKeepAScaledOffset() {
        StarSystem.Planet pluto = planet(StarSystemConfig.loadSystemPlanets("SOL"), "PLUTO & CHARON");

        assertTrue(pluto.isBinaryPluto);
        assertEquals(1.15f * DISTANCE, pluto.binaryOffset, 0.001f);
    }

    @Test
    void planetsMayCircleOneStarOfASystem() {
        List<StarSystem.Planet> planets = StarSystemConfig.loadSystemPlanets("CENTAURI");

        assertEquals("B", planet(planets, "CENTAURI I").parentStarId);
        assertEquals(null, planet(planets, "CHIRON").parentStarId);
    }

    @ParameterizedTest
    @CsvSource({"SOL, JUPITER, 7.0", "SOL, SATURN, 100.0", "SOL, MARS, 0.5"})
    void aSizedPlanetHasTheAskedRadiusAndMoonsToMatch(String system, String name, float radius) {
        StarSystem.Planet real = planet(StarSystemConfig.loadSystemPlanets(system), name);

        StarSystem.Planet sized = StarSystemConfig.loadPlanetSized(system, name, radius);

        assertEquals(radius, sized.radius, radius * 1e-4f);
        assertEquals(0f, sized.orbitRadius);
        assertEquals(real.moons.size(), sized.moons.size());
        float factor = radius / real.radius;
        for (int i = 0; i < real.moons.size(); i++) {
            assertEquals(real.moons.get(i).radius * factor, sized.moons.get(i).radius, radius * 1e-4f);
        }
    }

    @Test
    void aSizedPlanetWithoutMoonsHasNone() {
        assertTrue(StarSystemConfig.loadPlanetSized("SOL", "VENUS", 3f).moons.isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"SOL, VULCAN", "NOWHERE, EARTH"})
    void askingForAMissingPlanetFailsAndNamesIt(String system, String name) {
        IllegalStateException failure = assertThrows(IllegalStateException.class,
            () -> StarSystemConfig.loadPlanetSized(system, name, 1f));

        assertTrue(failure.getMessage().contains(name + " in " + system), failure.getMessage());
    }
}
