package spaceinc.world;

import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.WorldTestSupport;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pointing at things in a star system, and what is told about them. */
class StarSystemPickingTest {
    private static final Vector3f DOWN = new Vector3f(0f, -1f, 0f);

    private GameState game;
    private StarSystem system;

    @BeforeEach
    void sol() {
        game = TestGames.sol();
        system = game.starSystem;
    }

    /** What a ray from straight above a point, passing this far beside it, hits. */
    private TargetInfo pickFromAbove(Vector3f point, float height, float aside) {
        Vector3f origin = new Vector3f(point).add(aside, height, 0f);
        return system.pickCelestial(origin, DOWN);
    }

    private TargetInfo pickAt(Vector3f point) {
        return pickFromAbove(point, 60f, 0f);
    }

    @Test
    void theStarCanBePicked() {
        TargetInfo hit = pickFromAbove(system.stars.get(0).position, 500f, 0f);

        assertEquals("SOL SYSTEM", system.systemName);
        assertEquals(system.stars.get(0).name, hit.name);
        assertEquals("SOL-CLASS G2V (YELLOW DWARF)", hit.category);
        assertEquals("FEDERATION CORE", hit.faction);
        assertEquals("GAS_HARVEST", hit.deposits.get(0).ore.key);
    }

    @ParameterizedTest
    @CsvSource({"MERCURY", "EARTH", "JUPITER", "NEPTUNE", "PLUTO & CHARON"})
    void planetsCanBePicked(String name) {
        StarSystem.Planet planet = TestGames.planet(game, name);

        TargetInfo hit = pickAt(planet.position);

        assertEquals(name, hit.name);
        assertEquals(planet.getCategory(), hit.category);
        assertEquals("SOLAR FEDERATION", hit.faction);
        assertEquals(planet.radius, hit.radius);
    }

    @Test
    void moonsCanBePicked() {
        StarSystem.Moon titan = TestGames.planet(game, "SATURN").moons.stream()
            .filter(m -> m.name.equals("TITAN")).findFirst().orElseThrow();

        TargetInfo hit = pickAt(titan.position);

        assertEquals("TITAN", hit.name);
        assertEquals("HAZY HYDROCARBON MOON", hit.category);
        assertSame(titan.deposits, hit.deposits);
        assertSame(titan.position, hit.getPosition());
    }

    @Test
    void stationsCanBePicked() {
        StarSystem.MarketStation station = system.marketStations.get(0);

        TargetInfo hit = pickFromAbove(station.position, 8f, 0f);

        assertSame(station, hit.marketStation);
        assertEquals("TRADE EXCHANGE · SOLAR FEDERATION, SOL SYSTEM", hit.category);
        assertEquals("SOLAR FEDERATION", hit.faction);
        assertTrue(hit.deposits.isEmpty());
    }

    @Test
    void federationGatesCanBePicked() {
        StarSystem.JumpGate gate = system.jumpGates.get(0);

        TargetInfo hit = pickAt(gate.position);

        assertEquals("FEDERATION GATE -> " + gate.targetSystemName, hit.name);
        assertEquals("STARGATE CONDUIT", hit.category);
        assertEquals("FEDERATION", hit.faction);
        assertEquals(gate.targetSystemId, hit.jumpTargetSystemId);
        assertSame(gate.position, hit.getPosition());
    }

    @Test
    void frontierGatesSaySo() {
        Vector3f faraway = new Vector3f(50_000f, 0f, 0f);
        system.jumpGates.add(new StarSystem.JumpGate("VEGA", "VEGA", true, faraway));

        TargetInfo hit = pickAt(faraway);

        assertEquals("FRONTIER GATE -> VEGA", hit.name);
        assertEquals("LONG-RANGE JUMP GATE", hit.category);
        assertEquals("FRONTIER LINK", hit.faction);
    }

    @Test
    void pointingAtEmptySpaceFindsNothing() {
        assertNull(pickAt(new Vector3f(0f, 0f, -90_000f)));
    }

    @Test
    void thingsBehindTheViewerCannotBePicked() {
        Vector3f above = new Vector3f(system.stars.get(0).position).add(0f, 500f, 0f);

        assertNull(system.pickCelestial(above, new Vector3f(0f, 1f, 0f)));
    }

    @Test
    void distantPlanetsAreEasierToHit() {
        StarSystem.Planet mercury = TestGames.planet(game, "MERCURY");
        float aside = mercury.radius * 3f;

        TargetInfo near = pickFromAbove(mercury.position, 60f, aside);
        TargetInfo far = pickFromAbove(mercury.position, aside * 100f, aside);

        assertNull(near);
        assertEquals("MERCURY", far.name);
    }

    @Test
    void theNearerOfTwoBodiesInLineIsPicked() {
        Vector3f planet = TestGames.planet(game, "NEPTUNE").position;
        Vector3f star = system.stars.get(0).position;
        Vector3f beyondPlanet = new Vector3f(planet).sub(star).mul(1.05f).add(star);
        Vector3f beyondStar = new Vector3f(star).sub(planet).mul(0.2f).add(star);

        TargetInfo fromPlanetSide = system.pickCelestial(beyondPlanet,
            WorldTestSupport.direction(beyondPlanet, star));
        TargetInfo fromStarSide = system.pickCelestial(beyondStar,
            WorldTestSupport.direction(beyondStar, planet));

        assertEquals("NEPTUNE", fromPlanetSide.name);
        assertEquals(system.stars.get(0).name, fromStarSide.name);
    }

    @Test
    void aPickedTargetFollowsItsBody() {
        StarSystem.Planet earth = TestGames.planet(game, "EARTH");
        TargetInfo hit = pickAt(earth.position);
        Vector3f before = new Vector3f(hit.getPosition());

        system.update(300f);

        assertEquals(earth.position, hit.getPosition());
        assertTrue(before.distance(hit.getPosition()) > 1f);
    }

    @Test
    void frontierBodiesBelongToNoOne() {
        system = TestGames.in("VEGA").starSystem;
        StarSystem.Planet planet = system.planets.get(1);

        assertEquals("UNCLAIMED", system.describe(system.stars.get(0)).faction);
        assertEquals("FRONTIER INDEPENDENT", system.describe(planet).faction);
        assertEquals("FRONTIER INDEPENDENT", system.describe(planet.moons.get(0)).faction);
        assertNotNull(pickAt(planet.position));
    }
}
