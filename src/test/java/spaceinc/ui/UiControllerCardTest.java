package spaceinc.ui;

import spaceinc.drones.Drone;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.items.ShipInventory;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.ScreenScenes;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;
import spaceinc.ui.inventory.StorageWindow;
import spaceinc.world.StarSystem;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The buttons on the info panel for whatever is targeted. */
class UiControllerCardTest {
    /** The left edge of the info panel in a window of the usual size. */
    private static final float CARD = TestGames.WIDTH - 590f - 18f;
    /** Where the panel's buttons are for the ship and for stations. */
    private static final float ROW = 137f;

    private GameState game;
    private TestUi ui;

    @BeforeEach
    void newGame() {
        TestSandbox.empty();
        game = TestGames.sol();
        ui = new TestUi(game);
        // Nothing is behind the panel, so a click that misses its buttons can be told apart.
        ScreenScenes.aim(game, ScreenScenes.EMPTY_SPACE);
    }

    private void click(float fromCardLeft, float y) {
        ui.click(CARD + fromCardLeft, y);
    }

    private StarSystem.MarketStation select(StarSystem.MarketStation station) {
        game.selectedTarget = game.starSystem.describe(station);
        return station;
    }

    @ParameterizedTest
    @CsvSource({ "53, BUY", "139, SELL" })
    void theTradeButtonsOpenTheTerminal(float x, String mode) {
        StarSystem.MarketStation station = select(ScreenScenes.station(game));
        game.marketScrollRow = 4;

        click(x, ROW);

        assertEquals(mode, game.marketMode);
        assertSame(station, game.activeStation);
        assertEquals(0, game.marketScrollRow);
        assertEquals("OPENED " + station.name + " " + mode + " TERMINAL", game.statusMsg);
    }

    @Test
    void theInventoryButtonOpensTheStationHangarBesideTheCargoHold() {
        StarSystem.MarketStation station = select(ScreenScenes.station(game));

        click(243f, ROW);

        assertTrue(StorageWindow.isOpen(game));
        assertTrue(game.inventoryOpen);
        assertSame(station, game.activeStation);
    }

    @Test
    void theFourthButtonOpensARefinery() {
        select(ScreenScenes.station(game));
        game.refineryView.scrollX = 90f;

        click(362f, ROW);

        assertTrue(game.refineryOpen);
        assertFalse(game.factoryOpen);
        assertEquals(0f, game.refineryView.scrollX);
    }

    @Test
    void atAFactoryStationTheFourthButtonOpensTheFactory() {
        StarSystem.MarketStation yard = select(ScreenScenes.factoryStation(game));

        click(362f, ROW);

        assertTrue(game.factoryOpen);
        assertFalse(game.refineryOpen);
        assertEquals(yard.id, game.activeFactoryId);
    }

    @Test
    void theDropoffButtonSendsMinersToThatStation() {
        StarSystem.MarketStation station = select(ScreenScenes.station(game));
        Drone miner = ScreenScenes.drone(game, "MINING");

        click(500f, ROW);

        assertEquals(Drone.DepositMode.STATION, miner.depositMode);
        assertEquals(station.id, miner.depositStationId);
    }

    @ParameterizedTest
    @CsvSource({ "96, 137", "420, 137", "585, 137", "500, 137", "53, 118", "53, 156" })
    void elsewhereOnAStationCardNoButtonIsPressed(float x, float y) {
        select(ScreenScenes.station(game));

        click(x, y);

        assertNull(game.marketMode);
        assertFalse(game.stationHangarOpen || game.refineryOpen);
    }

    private void selectShip() {
        game.selectedTarget = TargetInfo.forPlayerShip(game.ship);
    }

    @Test
    void theShipCardOpensTheCargoHoldAndTheFittingWindow() {
        selectShip();

        click(76f, ROW);
        assertAll(() -> assertTrue(game.inventoryOpen),
            () -> assertEquals("OPENED CORVETTE CARGO HOLD", game.statusMsg));
        game.inventoryOpen = false;
        selectShip();
        click(509f, ROW);

        assertTrue(game.fittingOpen);
        assertEquals("OPENED CORVETTE SHIP FITTING", game.statusMsg);
    }

    @Test
    void theShipCardSetsTheDronesDropoffToTheShip() {
        Drone miner = ScreenScenes.drone(game, "MINING");
        miner.assignDepositStation(ScreenScenes.station(game));
        selectShip();

        click(227f, ROW);

        assertEquals(Drone.DepositMode.PLAYER_SHIP, miner.depositMode);
        assertTrue(game.selectedTarget.isPlayerShip);
    }

    @Test
    void recallAllBringsEveryDroneHome() {
        Drone miner = ScreenScenes.drone(game, "MINING");
        Drone builder = ScreenScenes.drone(game, "BUILDER");
        selectShip();

        click(378f, ROW);

        assertEquals(Drone.State.RECALLING, miner.state);
        assertEquals(Drone.State.RECALLING, builder.state);
    }

    @Test
    void recallAllKeepsTheShipTargeted() {
        ScreenScenes.drone(game, "MINING");
        selectShip();

        click(378f, ROW);

        assertNotNull(game.selectedTarget);
        assertEquals("RECALLING 1 DRONE(S) TO SHIP", game.statusMsg);
    }

    @ParameterizedTest
    @CsvSource({ "227, 137", "378, 137", "143, 137", "76, 110", "76, 160" })
    void shipCardPlacesWithoutAButtonDoNothing(float x, float y) {
        selectShip();

        click(x, y);

        assertFalse(game.inventoryOpen || game.fittingOpen);
        assertEquals("", game.statusMsg);
    }

    private PlayerStructure select(PlayerStructure ps) {
        game.selectedTarget = TargetInfo.forStructure(ps);
        return ps;
    }

    @Test
    void assignBuildersSendsThemToTheStructure() {
        PlayerStructure site = select(ScreenScenes.structure(game, StructureType.STORAGE_DEPOT, false));
        Drone builder = ScreenScenes.drone(game, "BUILDER");

        click(100f, 153f);

        assertEquals(site.id, builder.buildStructureId);
        assertSame(site, game.selectedTarget.playerStructure);
    }

    @ParameterizedTest
    @CsvSource({ "ORBITAL_FACTORY", "STORAGE_DEPOT" })
    void aFinishedStructureOpensItsStorage(StructureType type) {
        PlayerStructure built = select(ScreenScenes.structure(game, type, true));

        click(70f, 145f);

        assertTrue(StorageWindow.isOpen(game));
        assertSame(built.inventory, StorageWindow.inventory(game));
    }

    @Test
    void anOrbitalFactoryAlsoOpensItsFactory() {
        PlayerStructure factory = select(ScreenScenes.structure(game, StructureType.ORBITAL_FACTORY, true));

        click(190f, 145f);

        assertTrue(game.factoryOpen);
        assertEquals(factory.id, game.activeFactoryId);
        assertSame(factory.inventory, game.activeFactoryHangar);
    }

    @ParameterizedTest
    @CsvSource({ "STORAGE_DEPOT, true, 190", "ORBITAL_FACTORY, true, 400", "ORBITAL_FACTORY, false, 400", "STORAGE_DEPOT, false, 100" })
    void structureCardPlacesWithoutAButtonDoNothing(StructureType type, boolean finished, float x) {
        select(ScreenScenes.structure(game, type, finished));

        click(x, 145f);

        assertFalse(game.factoryOpen || game.stationHangarOpen);
    }

    private TargetInfo selectMoon() {
        StarSystem.Moon moon = TestGames.planet(game, "EARTH").moons.get(0);
        game.selectedTarget = game.starSystem.describe(moon);
        return game.selectedTarget;
    }

    private float assignButtonY(TargetInfo body) {
        return 18f + 124f + body.deposits.size() * 20f + 13f;
    }

    @Test
    void assignDronesSendsMinersToTheBody() {
        TargetInfo moon = selectMoon();
        Drone miner = ScreenScenes.drone(game, "MINING");

        click(100f, assignButtonY(moon));

        assertEquals(moon.name, miner.targetName);
        assertSame(moon, game.selectedTarget);
    }

    @Test
    void besideTheAssignButtonNothingIsAssigned() {
        TargetInfo moon = selectMoon();
        Drone miner = ScreenScenes.drone(game, "MINING");

        click(300f, assignButtonY(moon));

        assertNull(miner.targetName);
    }

    @Test
    void withNoMinersTheBodyCardHasNoButton() {
        TargetInfo moon = selectMoon();

        click(100f, assignButtonY(moon));

        assertEquals("", game.statusMsg);
    }

    @Test
    void theDroneCardRecallsItsDrone() {
        Drone miner = ScreenScenes.drone(game, "MINING");
        game.selectedTarget = TargetInfo.forDrone(miner);

        click(90f, 145f);

        assertEquals(Drone.State.RECALLING, miner.state);
    }

    @Test
    void goToEngagesTheAutopilot() {
        TargetInfo moon = selectMoon();

        ui.click(TestGames.WIDTH - 87f, 40f);

        assertTrue(game.ship.autopilot.isActive());
        assertEquals("AUTOPILOT: HEADING TO " + moon.name, game.statusMsg);
        assertSame(moon, game.selectedTarget);
    }

    @Test
    void aGateCardHasNoButtonsOfItsOwn() {
        StarSystem.JumpGate gate = game.starSystem.jumpGates.get(0);
        game.selectedTarget = new TargetInfo("GATE", "GATE", java.util.List.of(), "FEDERATION", gate.radius,
            gate.targetSystemId, () -> gate.position);
        ScreenScenes.drone(game, "MINING");

        click(100f, 160f);

        assertNull(game.deployedDrones.get(0).targetName);
    }

    @Test
    void aCargoCardHasNoButtonsOfItsOwn() {
        ShipInventory.CargoItem stack = ScreenScenes.put(ScreenScenes.emptied(game.ship.inventory), "EL_H", 2);
        game.selectedTarget = null;
        game.itemCard = TargetInfo.forCargoItem(stack, game.ship);

        click(76f, ROW);

        assertFalse(game.inventoryOpen);
    }

    /** The galaxy map covers the info panel's buttons, so a click there must not press them. */
    private void openMapOver(StarSystem.MarketStation station) {
        select(station);
        game.galaxyMapOpen = true;
        game.mapPanX = 5000f;
    }

    @Test
    void buttonsHiddenUnderTheMapCannotBePressed() {
        openMapOver(ScreenScenes.station(game));

        click(53f, ROW);

        assertNull(game.marketMode);
    }

    @Test
    void aCargoHoldOpenOverTheMapCanStillBeUsed() {
        game.inventoryOpen = true;
        game.invX = 200f;
        game.invY = 200f;
        game.galaxyMapOpen = true;
        game.mapPanX = 5000f;
        ShipInventory.CargoItem first = game.ship.inventory.getItemAt(0, 0);
        assertNotNull(first);

        ui.press(game.invX + 40f, game.invY + 100f);

        // The windows are drawn over the map, so they take the click.
        assertNotNull(game.draggingItem);
    }
}
