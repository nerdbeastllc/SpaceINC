package spaceinc.ui.objectlist;

import spaceinc.combat.TrainingHulk;
import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileBrainTest;
import spaceinc.drones.Drone;
import spaceinc.drones.DroneType;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.ScreenScenes;
import spaceinc.testsupport.TestGames;
import spaceinc.combat.Wreck;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ObjectListTabTest {
    private GameState game;

    @BeforeEach
    void sol() {
        game = TestGames.sol();
    }

    private List<ObjectListTab.Row> rows(ObjectListTab tab) {
        return tab.rows(game);
    }

    private ObjectListTab.Row row(ObjectListTab tab, String name) {
        return rows(tab).stream().filter(r -> r.name().equals(name)).findFirst().orElseThrow();
    }

    private Drone drone(int id, String system) {
        Drone drone = new Drone(id, DroneType.fromItemId("DRONE_MINING"), system, new Vector3f());
        game.deployedDrones.add(drone);
        return drone;
    }

    @ParameterizedTest
    @EnumSource(ObjectListTab.class)
    void everyTabHasALabelAndAMessageForWhenItIsEmpty(ObjectListTab tab) {
        assertEquals(tab.name(), tab.label);
        assertTrue(tab.emptyMessage.startsWith("NO " + tab.name()), tab.emptyMessage);
    }

    @Test
    void planetsAreListedWithTheirMoonsUnderThem() {
        List<String> names = rows(ObjectListTab.PLANETS).stream().map(ObjectListTab.Row::name).toList();

        assertEquals(List.of("MERCURY", "VENUS", "EARTH", "LUNA", "MARS", "PHOBOS", "DEIMOS", "JUPITER"),
            names.subList(0, 8));
        long moons = game.starSystem.planets.stream().mapToLong(p -> p.moons.size()).sum();
        assertEquals(game.starSystem.planets.size() + moons, names.size());
    }

    @ParameterizedTest
    @CsvSource({"MERCURY, NO_CHILDREN", "EARTH, EXPANDED", "LUNA, CHILD"})
    void rowsAreStyledByWhatTheyAre(String name, ObjectListTab.Style style) {
        assertEquals(style, row(ObjectListTab.PLANETS, name).style());
    }

    @Test
    void onlyPlanetsWithMoonsCanBeFolded() {
        assertNull(row(ObjectListTab.PLANETS, "MERCURY").foldKey());
        assertNull(row(ObjectListTab.PLANETS, "LUNA").foldKey());
        assertEquals("SOL/EARTH", row(ObjectListTab.PLANETS, "EARTH").foldKey());
    }

    @Test
    void aFoldedPlanetHidesItsMoonsOnly() {
        int open = rows(ObjectListTab.PLANETS).size();
        game.objectList.toggleCollapsed("SOL/MARS");

        List<ObjectListTab.Row> folded = rows(ObjectListTab.PLANETS);

        assertEquals(open - 2, folded.size());
        assertEquals(ObjectListTab.Style.COLLAPSED, row(ObjectListTab.PLANETS, "MARS").style());
        assertTrue(folded.stream().anyMatch(r -> r.name().equals("LUNA")));
        assertFalse(folded.stream().anyMatch(r -> r.name().equals("PHOBOS")));
    }

    @Test
    void aFoldBelongsToItsSystem() {
        game.objectList.toggleCollapsed("SIRIUS/ASGARD");
        game.jumpToSystem(game.galaxyMap.findById("SIRIUS"));

        assertEquals(ObjectListTab.Style.COLLAPSED, row(ObjectListTab.PLANETS, "ASGARD").style());
        assertEquals(ObjectListTab.Style.EXPANDED, row(ObjectListTab.PLANETS, "SIRIUS III").style());
    }

    @ParameterizedTest
    @CsvSource({"EARTH", "LUNA"})
    void aRowLeadsToItsBody(String name) {
        TargetInfo target = row(ObjectListTab.PLANETS, name).target().get();

        assertEquals(name, target.name);
        assertFalse(target.deposits.isEmpty());
    }

    @Test
    void stationsListTheSystemsMarkets() {
        List<ObjectListTab.Row> rows = rows(ObjectListTab.STATIONS);

        assertEquals(List.of("EARTH HIGH EXCHANGE", "SOL FABRICATION YARD"),
            rows.stream().map(ObjectListTab.Row::name).toList());
        assertEquals(ObjectListTab.Style.PLAIN, rows.get(1).style());
        assertSame(game.starSystem.marketStations.get(1), rows.get(1).target().get().marketStation);
    }

    @Test
    void thePlayersStructuresFollowTheMarketsAndUnfinishedOnesAreMarked() {
        PlayerStructure building = ScreenScenes.structure(game, StructureType.ORBITAL_FACTORY, false);
        PlayerStructure built = ScreenScenes.structure(game, StructureType.SHIELD_ARRAY, true);

        List<ObjectListTab.Row> rows = rows(ObjectListTab.STATIONS);

        assertEquals(4, rows.size());
        assertEquals(StructureType.ORBITAL_FACTORY.displayName, rows.get(2).name());
        assertEquals(ObjectListTab.UNFINISHED, rows.get(2).note());
        assertSame(building, rows.get(2).target().get().playerStructure);
        assertEquals(StructureType.SHIELD_ARRAY.displayName, rows.get(3).name());
        assertNull(rows.get(3).note());
        assertSame(built, rows.get(3).target().get().playerStructure);
    }

    @Test
    void structuresInOtherSystemsAreNotListed() {
        game.playerStructures.add(new PlayerStructure("PSTRUCT_9", "VEGA", StructureType.SHIELD_ARRAY, new Vector3f()));

        assertEquals(2, rows(ObjectListTab.STATIONS).size());
    }

    @Test
    void theShipsTabHoldsThePlayersShipFirst() {
        List<ObjectListTab.Row> rows = rows(ObjectListTab.SHIPS);

        assertEquals("PLAYER CORVETTE", rows.get(0).name());
        assertTrue(rows.get(0).target().get().isPlayerShip);
    }

    @Test
    void theShipsTabListsTheHulkAsATarget() {
        ObjectListTab.Row hulk = row(ObjectListTab.SHIPS, TrainingHulk.NAME);

        assertEquals(ObjectListTab.TARGET, hulk.note());
        assertSame(game.combat.hulk, hulk.target().get().combatTarget);

        game.combat.lock.lock(game.combat.hulk);
        assertEquals(ObjectListTab.LOCKED, row(ObjectListTab.SHIPS, TrainingHulk.NAME).note());
    }

    @Test
    void theShipsTabListsHostilesAsHostile() {
        Hostile h = HostileBrainTest.hostile(game, 1, Hostile.Mode.RAID, new Vector3f(50f, 0f, 0f));

        ObjectListTab.Row row = row(ObjectListTab.SHIPS, h.name());

        assertEquals(ObjectListTab.HOSTILE, row.note());
        assertSame(h, row.target().get().combatTarget);
        assertEquals("SKIFF // PATROLLING", row.target().get().category);
        assertEquals("BELT SCAVENGERS", row.target().get().faction);
    }

    @Test
    void theShipsTabListsWrecksHere() {
        Wreck wreck = game.combat.wrecks.leave(new Wreck.Site("SOL", new Vector3f(), "DRONE HULK"), 5, 0.0);
        game.combat.wrecks.leave(new Wreck.Site("VEGA", new Vector3f(), "DRONE HULK"), 5, 0.0);

        ObjectListTab.Row row = row(ObjectListTab.SHIPS, wreck.name);

        assertEquals(ObjectListTab.WRECK, row.note());
        assertEquals(3, rows(ObjectListTab.SHIPS).size());
    }

    @Test
    void outsideSolOnlyThePlayersShipIsListed() {
        game = TestGames.in("VEGA");

        assertEquals(1, rows(ObjectListTab.SHIPS).size());
    }

    @Test
    void onlyDronesInThisSystemAreListed() {
        Drone here = drone(1, "SOL");
        drone(2, "SIRIUS");

        List<ObjectListTab.Row> rows = rows(ObjectListTab.DRONES);

        assertEquals(1, rows.size());
        assertEquals(here.type.displayName + " #1", rows.get(0).name());
        assertSame(here, rows.get(0).target().get().drone);
        assertNotNull(rows.get(0).target().get().getPosition());
    }

    @ParameterizedTest
    @CsvSource({"STATIONS", "DRONES"})
    void aFrontierSystemWithNothingBuiltListsNone(ObjectListTab tab) {
        game = TestGames.in("VEGA");

        assertTrue(rows(tab).isEmpty());
    }
}
