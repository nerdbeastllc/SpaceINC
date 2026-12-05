package spaceinc.world;

import spaceinc.config.StationRules;
import spaceinc.testsupport.WorldTestSupport;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Loading a star system and moving its bodies. */
class StarSystemTest {
    private final GalaxyMap map = new GalaxyMap();
    private StarSystem system;

    @BeforeEach
    void newSystem() {
        system = new StarSystem();
    }

    static Stream<String> allSystems() {
        return new GalaxyMap().systems.stream().map(node -> node.id);
    }

    static Stream<String> coreSystems() {
        return new GalaxyMap().systems.stream().filter(node -> node.isCoreFederation).map(node -> node.id);
    }

    static Stream<String> frontierSystems() {
        return new GalaxyMap().systems.stream().filter(node -> !node.isCoreFederation).map(node -> node.id);
    }

    private StarSystem load(String id) {
        system.loadSystem(map.findById(id), map);
        return system;
    }

    private StarSystem.Planet planet(String name) {
        return system.planets.stream().filter(p -> p.name.equals(name)).findFirst().orElseThrow();
    }

    /** Where every moving thing in the loaded system is. */
    private static List<Vector3f> positions(StarSystem s) {
        List<Vector3f> all = new ArrayList<>();
        s.stars.forEach(b -> all.add(new Vector3f(b.position)));
        for (StarSystem.Planet p : s.planets) {
            all.add(new Vector3f(p.position));
            p.moons.forEach(m -> all.add(new Vector3f(m.position)));
        }
        s.marketStations.forEach(st -> all.add(new Vector3f(st.position)));
        return all;
    }

    private static void assertSamePlaces(List<Vector3f> expected, List<Vector3f> actual, float tolerance) {
        assertEquals(expected.size(), actual.size());
        for (int i = 0; i < expected.size(); i++) {
            WorldTestSupport.assertNear(expected.get(i), actual.get(i), tolerance);
        }
    }

    @Test
    void aFreshSystemIsSolWithNothingBuiltInIt() {
        assertEquals("SOL SYSTEM", system.systemName);
        assertEquals(9, system.planets.size());
        assertEquals(1, system.stars.size());
        assertTrue(system.jumpGates.isEmpty() && system.marketStations.isEmpty());
        assertEquals(0.0, system.orbitSeconds());
    }

    @ParameterizedTest
    @MethodSource("allSystems")
    void everySystemOnTheMapCanBeLoaded(String id) {
        GalaxyMap.SystemNode node = map.findById(id);

        load(id);

        assertAll(
            () -> assertEquals(node.name, system.systemName),
            () -> assertEquals(node.isCoreFederation, system.isCoreFederation),
            () -> assertFalse(system.stars.isEmpty()),
            () -> assertEquals(system.stars.get(0).starType, system.starType),
            () -> assertEquals(system.stars.get(0).position, system.starPos));
    }

    @ParameterizedTest
    @MethodSource("coreSystems")
    void aCoreSystemHasAGateForEachLink(String id) {
        load(id);

        List<String> targets = system.jumpGates.stream().map(g -> g.targetSystemId).toList();
        assertEquals(map.findById(id).gateLinks, targets);
        for (StarSystem.JumpGate gate : system.jumpGates) {
            assertEquals(map.findById(gate.targetSystemId).name, gate.targetSystemName);
            assertFalse(gate.isFrontier);
            assertEquals(StarSystemConfig.jumpGateStyle().radius(), gate.radius);
        }
    }

    @ParameterizedTest
    @MethodSource("coreSystems")
    void gatesStandBeyondEveryPlanetAndStarOrbit(String id) {
        load(id);

        double outermost = Stream.concat(system.planets.stream().map(p -> p.orbitRadius),
            system.stars.stream().map(b -> b.orbitRadius)).mapToDouble(Float::doubleValue).max().orElseThrow();
        for (StarSystem.JumpGate gate : system.jumpGates) {
            assertTrue(gate.position.length() > outermost, gate.targetSystemName);
            assertEquals(0f, gate.position.y);
        }
    }

    @ParameterizedTest
    @MethodSource("coreSystems")
    void aCoreSystemHasATradeExchange(String id) {
        load(id);

        StarSystem.MarketStation market = system.marketStations.get(0);
        assertEquals(id + "_MARKET", market.id);
        assertFalse(market.isFactory);
        assertTrue(system.planets.contains(market.hostPlanet));
        assertTrue(market.orbitRadius > market.hostPlanet.radius + market.radius);
    }

    @Test
    void solAlsoHasAFabricationYardAtMars() {
        load("SOL");

        assertEquals(2, system.marketStations.size());
        assertSame(planet("EARTH"), system.marketStations.get(0).hostPlanet);
        StarSystem.MarketStation yard = system.marketStations.get(1);
        assertEquals("SOL_FACTORY", yard.id);
        assertTrue(yard.isFactory);
        assertSame(planet("MARS"), yard.hostPlanet);
    }

    @Test
    void otherCoreSystemsPutTheirOnlyStationAtTheFirstPlanet() {
        load("SIRIUS");

        assertEquals(1, system.marketStations.size());
        assertSame(system.planets.get(0), system.marketStations.get(0).hostPlanet);
    }

    @ParameterizedTest
    @MethodSource("frontierSystems")
    void theFrontierHasNoGatesAndOnlyTheStationsConfigAdds(String id) {
        load(id);

        assertTrue(system.jumpGates.isEmpty());
        assertEquals(StationRules.get().addedIn(id).size(), system.marketStations.size());
    }

    @Test
    void theHoldoutsKeepAMarketAtTauCeti() {
        load("TAU_CETI");

        StarSystem.MarketStation market = system.marketStations.get(0);
        assertEquals("TAU_CETI_MARKET", market.id);
        assertEquals("THE LONG TABLE", market.name);
        assertSame(planet("TAU CETI E"), market.hostPlanet);
    }

    @Test
    void aCoreSystemWithoutPlanetsHasGatesButNowhereForAStation() {
        GalaxyMap.SystemNode empty = new GalaxyMap.SystemNode("EMPTY", "EMPTY", StarSystem.StarType.WHITE_DWARF,
            true, 0f, 0f, 1L, "SOL", "VEGA");

        system.loadSystem(empty, map);

        assertTrue(system.planets.isEmpty() && system.marketStations.isEmpty());
        assertEquals(List.of(false, true), system.jumpGates.stream().map(g -> g.isFrontier).toList());
        assertTrue(system.jumpGates.get(0).position.length() > 135f * StarSystemConfig.distanceScale());
    }

    @Test
    void aStationIsNotAFactoryUnlessSaidToBe() {
        load("SOL");

        StarSystem.MarketStation station =
            new StarSystem.MarketStation("X", "OUTPOST", planet("MARS"), 40f, 1f);

        assertFalse(station.isFactory);
        assertEquals(1.0, station.angle);
        assertEquals(40f, station.orbitRadius);
    }

    @Test
    void loadingASystemClearsTheLastOne() {
        load("SOL");

        load("RIGEL");

        assertTrue(system.jumpGates.isEmpty() && system.marketStations.isEmpty());
        assertTrue(system.planets.stream().noneMatch(p -> p.name.equals("EARTH")));
        assertEquals(3, system.stars.size());
    }

    @Test
    void moonOresArePurerOnTheFrontier() {
        load("SOL");
        int core = planet("EARTH").moons.get(0).deposits.get(0).purityPercent;
        load("RIGEL");
        int frontier = planet("RIGEL II").moons.get(0).deposits.get(0).purityPercent;

        assertTrue(core < 30, "core purity " + core);
        assertTrue(frontier >= 65, "frontier purity " + frontier);
    }

    @Test
    void planetOresArePurerOnTheFrontier() {
        load("SOL");
        StarSystem.Planet jupiter = planet("JUPITER");

        assertEquals(18, jupiter.getDeposits(true).get(0).purityPercent);
        assertEquals(72, jupiter.getDeposits(false).get(0).purityPercent);
    }

    @Test
    void timeMovesPlanetsAlongTheirOrbits() {
        load("SOL");
        StarSystem.Planet earth = planet("EARTH");
        double before = earth.angle;

        system.update(150f);

        assertEquals(150.0, system.orbitSeconds());
        assertEquals(150f, system.orbitTime());
        assertEquals(before + 150.0 / 3.0 * StarSystem.ORBIT_TIME_SCALE * earth.orbitSpeed, earth.angle, 1e-5);
        assertEquals(earth.orbitRadius, earth.position.length(), 0.01f);
    }

    @Test
    void moonsStayTheirOrbitRadiusFromTheirPlanet() {
        load("SOL");
        system.update(500f);

        for (StarSystem.Planet p : system.planets) {
            if (p.isBinaryPluto) continue;
            for (StarSystem.Moon m : p.moons) {
                assertEquals(m.orbitRadius, m.position.distance(p.position), 0.01f, m.name);
            }
        }
    }

    @Test
    void plutoAndCharonSwingOnOppositeSidesOfTheirCommonCentre() {
        load("SOL");
        system.update(500f);
        StarSystem.Planet pluto = planet("PLUTO & CHARON");

        Vector3f toPluto = new Vector3f(pluto.position).sub(pluto.barycenter);
        Vector3f toCharon = new Vector3f(pluto.moons.get(0).position).sub(pluto.barycenter);

        assertEquals(-1f, toPluto.normalize().dot(new Vector3f(toCharon).normalize()), 0.001f);
        assertTrue(toCharon.length() > pluto.binaryOffset);
        assertEquals(pluto.orbitRadius, pluto.barycenter.length(), 0.1f);
    }

    @Test
    void aBinaryWithoutItsPartnerOrbitsAsASinglePlanet() {
        load("SOL");
        StarSystem.Planet pluto = planet("PLUTO & CHARON");
        pluto.moons.clear();

        system.update(10f);

        assertEquals(pluto.barycenter, pluto.position);
    }

    @Test
    void planetsOfAStarCircleThatStarAsItMoves() {
        load("CENTAURI");
        system.update(900f);
        StarSystem.StarBody b = system.findStar("B");

        assertEquals(planet("CENTAURI I").orbitRadius, planet("CENTAURI I").position.distance(b.position), 0.1f);
        assertEquals(planet("CHIRON").orbitRadius, planet("CHIRON").position.length(), 0.1f);
    }

    @Test
    void theMainStarsPositionFollowsTheFirstStar() {
        load("CENTAURI");
        Vector3f before = new Vector3f(system.starPos);

        system.update(900f);

        assertEquals(system.stars.get(0).position, system.starPos);
        assertTrue(before.distance(system.starPos) > 1f);
    }

    @Test
    void stationsCircleTheirPlanet() {
        load("SOL");
        StarSystem.MarketStation station = system.marketStations.get(0);
        double before = station.angle;

        system.update(60f);

        assertEquals(before + 20.0 * station.orbitSpeed, station.angle, 1e-5);
        Vector3f host = station.hostPlanet.position;
        assertEquals(station.orbitRadius,
            (float) Math.hypot(station.position.x - host.x, station.position.z - host.z), 0.01f);
        assertEquals(0.8f, station.position.y);
    }

    @ParameterizedTest
    @MethodSource("coreSystems")
    void loadingAtALaterTimeMatchesHavingWatchedThatLong(String id) {
        load(id);
        for (int i = 0; i < 3600; i++) system.update(1f);
        StarSystem later = new StarSystem();
        later.setOrbitSeconds(system.orbitSeconds());

        later.loadSystem(map.findById(id), map);

        assertSamePlaces(positions(system), positions(later), 0.5f);
    }

    @Test
    void timeKeepsPassingInASystemLeftBehind() {
        load("SOL");
        load("CRAB");
        system.update(600f);
        load("SOL");
        List<Vector3f> afterReturning = positions(system);

        StarSystem stayed = new StarSystem();
        stayed.loadSystem(map.findById("SOL"), map);
        stayed.update(600f);

        assertSamePlaces(positions(stayed), afterReturning, 0.1f);
    }

    @Test
    void starsAreFoundById() {
        load("CENTAURI");

        assertNotNull(system.findStar("C"));
        assertEquals("PROXIMA CENTAURI", system.findStar("C").name);
        assertNull(system.findStar("Z"));
        assertNull(system.findStar(null));
    }

    @Test
    void disposingASystemThatWasNeverDrawnNeedsNoGraphics() {
        load("SOL");

        system.dispose();

        assertTrue(system.planets.stream().allMatch(p -> p.orbitMesh == null));
    }
}
