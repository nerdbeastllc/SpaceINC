package spaceinc.structures;

import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.items.ElementRarity;
import spaceinc.testsupport.ScreenScenes;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The player's base station refines free, runs more refineries and loses less than an NPC station. */
class PlayerStationRefineryTest {
    private GameState game;
    private PlayerStructure base;

    @BeforeEach
    void build() {
        TestSandbox.empty();
        game = TestGames.sol();
        base = ScreenScenes.structure(game, StructureType.PLAYER_STATION, true);
    }

    @Test
    void openingItsRefineryShowsItsOwnLayout() {
        RefinerySite.of(base).open(game);

        assertTrue(game.refineryOpen);
        assertEquals(base.id, game.refinerySite().id());
        assertSame(base.inventory, game.refinerySite().hangar());
        RefineryGraph graph = game.refinerySite().graph(game);
        assertSame(graph, game.stationRefineries.get(base.id));
    }

    @Test
    void itStartsAtSixtyPercentAndYieldsMore() {
        RefineryGraph own = RefinerySite.of(base).graph(game);
        RefineryGraph npc = RefinerySite.of(game, ScreenScenes.station(game)).graph(game);

        assertEquals(60, own.getEfficiencyPercent());
        assertEquals(40, own.getLossPercent());
        assertEquals(50, npc.getEfficiencyPercent());
        assertTrue(own.getYield(ElementRarity.COMMON) > npc.getYield(ElementRarity.COMMON));
    }

    @Test
    void itsTermsSayNoFeeEightRefineriesAndTheLoss() {
        RefinerySite site = RefinerySite.of(base);

        String terms = site.terms(game, site.graph(game));

        assertTrue(terms.startsWith("UP TO 8 REFINERIES HERE   NO FEE   EFFICIENCY 60%  LOSS 40%"), terms);
    }

    @Test
    void anNpcStationsTermsShowTheFeeAndItsLoss() {
        RefinerySite site = RefinerySite.of(game, ScreenScenes.station(game));

        String terms = site.terms(game, site.graph(game));

        int fee = ItemCatalog.get().economy.refining().feePerOre();
        assertTrue(terms.startsWith("UP TO 3 REFINERIES HERE   COST: " + fee + " CR / CYCLE   EFFICIENCY 50%  LOSS 50%"), terms);
    }

    @Test
    void aRefineryCycleThereCostsNothing() {
        RefineryGraph graph = RefinerySite.of(base).graph(game);
        RefineryNode refinery = graph.nodes.stream().filter(n -> n.kind == RefineryNodeKind.REFINERY).findFirst().orElseThrow();

        assertEquals(0, RefineryController.cycleFee(game, graph, refinery, base.id));
    }

    @Test
    void withNoSiteChosenTheWindowShowsTheActiveStation() {
        game.activeStation = ScreenScenes.station(game);

        assertEquals(game.activeStation.id, game.refinerySite().id());
    }

    @Test
    void aJumpForgetsTheSite() {
        RefinerySite.of(base).open(game);

        game.jumpToSystem(game.galaxyMap.findById("CENTAURI"));

        assertEquals(null, game.refinerySite);
    }
}
