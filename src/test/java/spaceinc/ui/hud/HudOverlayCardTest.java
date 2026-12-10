package spaceinc.ui.hud;

import spaceinc.combat.Wreck;
import spaceinc.drones.Drone;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.ship.StationRepair;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.Graphics;
import spaceinc.testsupport.GraphicsTest;
import spaceinc.testsupport.ScreenHud;
import spaceinc.testsupport.ScreenScenes;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestUi;
import spaceinc.ui.discovery.BodyCard;
import spaceinc.world.StarSystem;
import spaceinc.config.ItemCatalog;
import spaceinc.economy.MarketCatalog;
import spaceinc.items.MineralRegistry;
import spaceinc.items.ModSpec;
import spaceinc.items.ShipInventory;

import org.joml.Vector3f;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the info panel says about each kind of target, and the buttons it offers. */
@GraphicsTest
class HudOverlayCardTest {
    private static ScreenHud hud;

    private GameState game;
    private TestUi ui;

    @BeforeAll
    static void createHud() {
        hud = new ScreenHud();
    }

    @AfterAll
    static void dispose() {
        if (hud != null) hud.dispose();
    }

    @BeforeEach
    void newGame() {
        game = TestGames.sol();
        Graphics.resize(game, TestGames.WIDTH, TestGames.HEIGHT);
        ui = new TestUi(game);
    }

    /** The height of the panel, the first rectangle in the top right corner. */
    private float cardHeight() {
        return hud.fills.stream().filter(f -> f.area().x() == TestGames.WIDTH - 608f && f.area().y() == 18f)
            .findFirst().orElseThrow().area().height();
    }

    private TargetInfo gate() {
        StarSystem.JumpGate gate = game.starSystem.jumpGates.get(0);
        return new TargetInfo("GATE", "STARGATE", List.of(), "FEDERATION", gate.radius,
            gate.targetSystemId, () -> gate.position);
    }

    @ParameterizedTest
    @CsvSource({ "true, AT THE GATE: READY TO JUMP", "false, 'FLY TO THE GATE (GO TO) TO JUMP'" })
    void aGateSaysWhetherTheShipIsNearEnoughToUseIt(boolean there, String advice) {
        game.selectedTarget = gate();
        if (there) game.ship.position.set(game.selectedTarget.getPosition());

        hud.show(game);

        assertTrue(hud.says(advice), hud.texts().toString());
        assertEquals(116f, cardHeight());
    }

    @ParameterizedTest
    @CsvSource({ "5, DOCKING PROXIMITY: IN RANGE (TRANSFER READY)",
        "100, PROXIMITY: APPROACH <= 22.0 KM TO TRANSFER" })
    void aStationSaysWhetherCargoCanBeMoved(float distance, String message) {
        StarSystem.MarketStation station = ScreenScenes.station(game);
        game.ship.position.set(station.position).add(distance, 0f, 0f);
        game.selectedTarget = game.starSystem.describe(station);

        hud.show(game);

        assertTrue(hud.says(message), hud.texts().toString());
        assertTrue(hud.says("REFINERY"));
        assertFalse(hud.says("DRONE DROPOFF"));
    }

    @Test
    void aStationOffersAHullRepairThatWorksWhereItIsDrawn() {
        StarSystem.MarketStation station = ScreenScenes.station(game);
        game.ship.position.set(station.position);
        game.selectedTarget = game.starSystem.describe(station);
        game.ship.hitpoints.restore(0.0, 40.0);
        game.credits = 1_000;

        hud.show(game);

        assertEquals(StationRepair.CARD_HEIGHT, cardHeight());
        hud.click(ui, "REPAIR HULL (40 HP): 200 CR");
        assertEquals(0.0, game.ship.hitpoints.hullDamage());
        assertEquals(800, game.credits);
    }

    @Test
    void aFactoryStationOffersItsFactoryAndCountsTheMiners() {
        ScreenScenes.drone(game, "MINING");
        ScreenScenes.drone(game, "MINING");
        game.selectedTarget = game.starSystem.describe(ScreenScenes.factoryStation(game));

        hud.show(game);

        assertTrue(hud.says("FACTORY"));
        assertTrue(hud.says("DRONE DROPOFF (2)"));
    }

    @ParameterizedTest
    @CsvSource({ "BUY, marketMode", "SELL, marketMode", "INVENTORY, hangar", "REFINERY, refinery" })
    void theStationButtonsAreWhereTheyAreDrawn(String label, String opens) {
        game.selectedTarget = game.starSystem.describe(ScreenScenes.station(game));

        hud.click(ui, label);

        boolean done = switch (opens) {
            case "marketMode" -> label.equals(game.marketMode);
            case "hangar" -> game.stationHangarOpen;
            default -> game.refineryOpen;
        };
        assertTrue(done, label);
    }

    @Test
    void theShipCardOffersDroneButtonsOnlyWhenThereAreDrones() {
        game.selectedTarget = TargetInfo.forPlayerShip(game.ship);

        hud.show(game);

        assertTrue(hud.says("DEPLOYED DRONES: 0"));
        assertTrue(hud.says(String.format("CARGO: %.0f / %.0f KG",
            game.ship.inventory.getUsedMassKg(), game.ship.inventory.maxMassKg)));
        assertFalse(hud.says("RECALL ALL") || hud.says("DRONE DROPOFF"));
    }

    @Test
    void theShipCardsDroneButtonsDoWhatTheySay() {
        Drone miner = ScreenScenes.drone(game, "MINING");
        miner.assignDepositStation(ScreenScenes.station(game));
        game.selectedTarget = TargetInfo.forPlayerShip(game.ship);

        hud.click(ui, "DRONE DROPOFF (1)");
        assertEquals(Drone.DepositMode.PLAYER_SHIP, miner.depositMode);
        game.selectedTarget = TargetInfo.forPlayerShip(game.ship);
        hud.click(ui, "RECALL ALL");

        assertEquals(Drone.State.RECALLING, miner.state);
    }

    @ParameterizedTest
    @CsvSource({ "INVENTORY", "FITTING" })
    void theShipCardsWindowButtonsAreWhereTheyAreDrawn(String label) {
        game.selectedTarget = TargetInfo.forPlayerShip(game.ship);

        hud.click(ui, label);

        assertEquals(label.equals("INVENTORY"), game.inventoryOpen);
        assertEquals(label.equals("FITTING"), game.fittingOpen);
    }

    private PlayerStructure select(StructureType type, boolean finished) {
        PlayerStructure ps = ScreenScenes.structure(game, type, finished);
        game.selectedTarget = TargetInfo.forStructure(ps);
        return ps;
    }

    @Test
    void aBuildingSiteShowsProgressAndTheNextPartNeeded() {
        PlayerStructure site = select(StructureType.STORAGE_DEPOT, false);
        site.deliver("SUB_STRUCTURAL_BEAM", 55);

        hud.show(game);

        assertTrue(hud.says("CONSTRUCTION: 55 / 180 PARTS (31%)"), hud.texts().toString());
        assertTrue(hud.says("NEXT NEEDED: STRUCTURAL BEAM (5 LEFT)"), hud.texts().toString());
        assertFalse(hud.says("BUILDER"));
        assertEquals(164f, cardHeight());
    }

    @Test
    void aSiteWithEveryPartSaysComplete() {
        PlayerStructure site = select(StructureType.STORAGE_DEPOT, false);
        site.type.cost.forEach((item, count) -> site.delivered.put(item, count));

        hud.show(game);

        assertTrue(hud.says("NEXT NEEDED: COMPLETE"));
    }

    @Test
    void theAssignBuildersButtonIsWhereItIsDrawn() {
        PlayerStructure site = select(StructureType.STORAGE_DEPOT, false);
        Drone builder = ScreenScenes.drone(game, "BUILDER");

        hud.click(ui, "ASSIGN BUILDERS (1)");

        assertEquals(site.id, builder.buildStructureId);
    }

    @Test
    void aSiteSaysWhyThereIsNoButtonWhenTheSelectionLeavesOutEveryBuilder() {
        select(StructureType.STORAGE_DEPOT, false);
        ScreenScenes.drone(game, "BUILDER");
        game.fleet.toggleSelected(ScreenScenes.drone(game, "MINING").id);

        hud.show(game);

        assertTrue(hud.says("NO BUILDER DRONES SELECTED IN FLEET COMMAND"));
        assertFalse(hud.says("ASSIGN BUILDERS"));
    }

    @ParameterizedTest
    @CsvSource({ "ORBITAL_FACTORY, true", "SHIELD_ARRAY, false" })
    void aFinishedStructureOffersStorageAndOnlyAFactoryItsFactory(StructureType type, boolean factory) {
        select(type, true);

        hud.show(game);

        assertTrue(hud.says("STATUS: OPERATIONAL // STATIC ANCHOR"));
        assertTrue(hud.says("INVENTORY"));
        assertEquals(factory, hud.texts().contains("FACTORY"));
    }

    private void selectCargo(String itemId, int count) {
        ShipInventory.CargoItem stack = ScreenScenes.put(ScreenScenes.emptied(game.ship.inventory), itemId, count);
        showItem(TargetInfo.forCargoItem(stack, game.ship));
    }

    /** Items show in their own card while the cargo hold is open; no world target here. */
    private void showItem(TargetInfo item) {
        game.selectedTarget = null;
        game.itemCard = item;
        game.inventoryOpen = true;
    }

    @Test
    void cargoShowsItsWeightAndWhatItSellsFor() {
        selectCargo("EL_H", 10);
        MarketCatalog.MarketListing listed = MarketCatalog.findById("EL_H");

        hud.show(game);

        assertTrue(hud.says("UNIT:   0.20 KG / 0.10 M3   STACKABLE: YES"), hud.texts().toString());
        assertTrue(hud.says("TOTAL:  2.0 KG / 1.0 M3   QTY: 10"), hud.texts().toString());
        assertTrue(hud.says("MARKET VALUE: " + listed.sellPrice + " CR / UNIT"));
        assertEquals(156f, cardHeight());
    }

    @Test
    void oreSaysWhatItRefinesInto() {
        String ore = ItemCatalog.get().items.values().stream()
            .filter(i -> i.kind.equals("ORE")).findFirst().orElseThrow().id;
        selectCargo(ore, 1);

        hud.show(game);

        assertTrue(hud.says("REFINES INTO: " + MineralRegistry.oreForItem(ore).elementListText));
    }

    private MarketCatalog.MarketListing selectForSale(String itemId) {
        MarketCatalog.MarketListing listing = MarketCatalog.findById(itemId);
        showItem(TargetInfo.forMarketListing(listing, ScreenScenes.station(game)));
        return listing;
    }

    @Test
    void aFittingForSaleShowsItsPriceSlotAndDescription() {
        MarketCatalog.MarketListing listing = selectForSale("MOD_AFTERBURNER");
        ModSpec mod = ItemCatalog.get().mods.get("MOD_AFTERBURNER");
        List<String> lines = ItemInfoCard.descriptionLines("MOD_AFTERBURNER");

        hud.show(game);

        assertTrue(hud.says("PRICE:  " + listing.buyPrice + " CR / UNIT   STATIONS PAY: " + listing.sellPrice + " CR"),
            hud.texts().toString());
        assertTrue(hud.says("FITS: PROPULSION SLOT // " + mod.summary()));
        assertFalse(lines.isEmpty());
        lines.forEach(line -> assertTrue(hud.texts().contains(line), line));
        assertTrue(cardHeight() > 156f);
        assertFalse(hud.says("GO TO"));
    }

    @Test
    void aRefineryModSaysWhereItGoesAndWhatItDoes() {
        selectForSale("RMOD_SPEED");

        hud.show(game);

        assertTrue(hud.says("FITS: REFINERY MODIFIER NODE // REFINES TWICE AS FAST"), hud.texts().toString());
        ItemInfoCard.descriptionLines("RMOD_SPEED").forEach(line -> assertTrue(hud.texts().contains(line), line));
    }

    @Test
    void everyFittingAndRefineryModHasADescription() {
        ItemCatalog catalog = ItemCatalog.get();
        assertAll(java.util.stream.Stream.concat(catalog.mods.keySet().stream(), catalog.refineryMods.keySet().stream())
            .map(id -> () -> assertFalse(ItemInfoCard.descriptionLines(id).isEmpty(), id)));
    }

    @Test
    void anItemWithoutADescriptionKeepsTheShortPanel() {
        selectForSale("EL_H");

        hud.show(game);

        assertEquals(156f, cardHeight());
    }

    /** An item the market does not list, described by what it is. */
    private void selectUnlisted(String id, String kind) {
        ShipInventory.ItemSpec spec = new ShipInventory.ItemSpec(id, "ODDMENT", "ODD", kind, false, 1.0, 1.0);
        showItem(TargetInfo.forCargoItem(new ShipInventory.CargoItem(spec, 1, 0, 0), game.ship));
    }

    @ParameterizedTest
    @CsvSource({ "DRONE, ROLE: AUTONOMOUS ODDMENT UNIT", "RELIC, CODE: ODD (RELIC)", "ORE, CODE: ODD (ORE)" })
    void otherCargoIsDescribedByItsKind(String kind, String description) {
        selectUnlisted("NOT_SOLD", kind);

        hud.show(game);

        assertTrue(hud.says(description), hud.texts().toString());
        assertTrue(hud.says("STACKABLE: NO"));
    }

    private TargetInfo selectMoon() {
        game.selectedTarget = game.starSystem.describe(TestGames.planet(game, "EARTH").moons.get(0));
        return game.selectedTarget;
    }

    @Test
    void aBodyListsItsOresAndOwner() {
        TargetInfo moon = selectMoon();

        hud.show(game);

        for (MineralRegistry.OreDeposit deposit : moon.deposits) {
            assertTrue(hud.says("- " + deposit.ore.displayName + " (" + deposit.percent + "% @ "
                + deposit.purityPercent + "%)"), deposit.ore.displayName);
        }
        assertTrue(hud.says("OWNER:  " + moon.faction));
        assertFalse(hud.says("ASSIGN DRONES") || hud.says("DRONES SELECTED"));
        assertEquals(128f + moon.deposits.size() * 20f + BodyCard.HEIGHT, cardHeight());
        assertTrue(hud.says("UNSURVEYED · HOLD V WITHIN"), hud.texts().toString());
    }

    @Test
    void theAssignDronesButtonIsWhereItIsDrawn() {
        TargetInfo moon = selectMoon();
        Drone miner = ScreenScenes.drone(game, "MINING");

        hud.click(ui, "ASSIGN DRONES (1)");

        assertEquals(moon.name, miner.targetName);
        assertEquals(160f + moon.deposits.size() * 20f + BodyCard.HEIGHT, cardHeight());
        assertFalse(hud.says(SalvageAllButton.LABEL));
    }

    @Test
    void aWrecksCardPutsTheMinersToSalvagingEveryWreck() {
        Drone miner = ScreenScenes.drone(game, "MINING");
        Wreck near = game.combat.wrecks.leave(new Wreck.Site("SOL", new Vector3f(miner.position).add(20f, 0f, 0f), "DRONE HULK"), 5, 0.0);
        Wreck far = game.combat.wrecks.leave(new Wreck.Site("SOL", new Vector3f(miner.position).add(900f, 0f, 0f), "DRONE HULK"), 5, 0.0);
        game.selectedTarget = far.toTarget();

        hud.click(ui, SalvageAllButton.LABEL);

        assertTrue(miner.salvaging);
        assertEquals(near.name, miner.targetName);
    }

    @Test
    void aBodySaysWhyThereIsNoButtonWhenTheSelectionLeavesOutEveryMiner() {
        selectMoon();
        ScreenScenes.drone(game, "MINING");
        game.fleet.toggleSelected(ScreenScenes.drone(game, "BUILDER").id);

        hud.show(game);

        assertTrue(hud.says("NO MINING DRONES SELECTED IN FLEET COMMAND"));
        assertFalse(hud.says("ASSIGN DRONES"));
    }

    @Test
    void aDroneShowsItsStateAndCargoAndItsButtonsWork() {
        Drone miner = ScreenScenes.drone(game, "MINING");
        miner.targetName = "LUNA";
        miner.state = Drone.State.ORBIT_MINING;
        game.selectedTarget = TargetInfo.forDrone(miner);

        hud.show(game);

        assertAll(() -> assertTrue(hud.says("STATE:  MINING -> LUNA")),
            () -> assertTrue(hud.says("CARGO:  " + miner.getCargoSummary())),
            () -> assertEquals(148f, cardHeight()));
        hud.click(ui, "SELECT");
        assertTrue(game.fleet.isSelected(miner.id));
        hud.click(ui, "FLEET COMMAND");
        assertTrue(game.fleet.open);
    }

    @Test
    void goToAndLookAtAreOfferedForThingsInSpace() {
        selectMoon();

        hud.click(ui, "LOOK AT");
        assertEquals(game.selectedTarget.name, game.cameraFocus.name());
        hud.click(ui, "GO TO");
        assertTrue(game.ship.autopilot.isActive());
        hud.click(ui, "LOOK AT SHIP");

        assertTrue(game.cameraFocus.isOnShip());
    }

    @Test
    void goToADisabledDroneFliesCloseEnoughToTowIt() {
        Drone wreck = ScreenScenes.drone(game, "MINING");
        wreck.state = Drone.State.DISABLED;
        game.selectedTarget = TargetInfo.forDrone(wreck);

        hud.click(ui, "GO TO");

        assertTrue(game.ship.autopilot.isActive());
        assertTrue(game.statusMsg.contains("TO TAKE IT IN TOW"), game.statusMsg);
    }

    @Test
    void withNothingTargetedThereIsNoPanel() {
        hud.show(game);

        assertFalse(hud.says("TARGET:"));
    }
}
