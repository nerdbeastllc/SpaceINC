package spaceinc.ship;

import spaceinc.game.GameState;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.ScreenScenes;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A tow or rescue goes to the player's own base station when there is one. */
class TowToBaseTest {
    private GameState game;

    @BeforeEach
    void newGame() {
        TestSandbox.empty();
        game = TestGames.sol();
    }

    @Test
    void aBaseInThisSystemIsPreferredToAnNpcStation() {
        PlayerStructure base = ScreenScenes.structure(game, StructureType.PLAYER_STATION, true);
        base.position.set(9000f, 0f, 9000f);
        game.ship.position.set(ScreenScenes.station(game).position);

        String place = SurvivalController.towToStation(game);

        assertEquals("PLAYER BASE STATION", place);
        assertTrue(game.ship.position.distance(base.position) < 22f);
        assertNull(game.activeStation);
    }

    @Test
    void anOfflineBaseIsPassedOver() {
        PlayerStructure base = ScreenScenes.structure(game, StructureType.PLAYER_STATION, true);
        base.offline = true;

        SurvivalController.towToStation(game);

        assertNotNull(game.activeStation);
    }

    @Test
    void aDepotIsNotABase() {
        ScreenScenes.structure(game, StructureType.STORAGE_DEPOT, true);

        SurvivalController.towToStation(game);

        assertNotNull(game.activeStation);
    }

    @Test
    void theRescueSaysWhereItWent() {
        ScreenScenes.structure(game, StructureType.PLAYER_STATION, true);
        game.credits = 1000;

        SurvivalController.rescue(game);

        assertTrue(game.statusMsg.startsWith("RESCUED TO PLAYER BASE STATION FOR "), game.statusMsg);
    }

    @Test
    void fromASystemWithNoStationTheTowGoesToABaseElsewhere() {
        PlayerStructure base = ScreenScenes.structure(game, StructureType.PLAYER_STATION, true);
        game.jumpToSystem(game.galaxyMap.findById("CENTAURI"));
        game.starSystem.marketStations.clear();

        String place = SurvivalController.towToStation(game);

        assertEquals("SOL", game.currentSystemId);
        assertEquals("PLAYER BASE STATION", place);
        assertTrue(game.ship.position.distance(base.position) < 22f);
    }
}
