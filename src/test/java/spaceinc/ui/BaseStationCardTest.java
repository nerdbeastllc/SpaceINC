package spaceinc.ui;

import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.ScreenScenes;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The base station's card opens its refinery and sells supply packs. */
class BaseStationCardTest {
    private static final float CARD = TestGames.WIDTH - 590f - 18f;
    private static final float BUTTON_ROW = 18f + 112f + 15f;
    private static final float SUPPLY_ROW = 18f + 152f + 15f;
    private GameState game;
    private TestUi ui;

    @BeforeEach
    void selectBase() {
        TestSandbox.empty();
        game = TestGames.sol();
        ui = new TestUi(game);
        game.credits = 10_000;
    }

    private PlayerStructure select(StructureType type) {
        PlayerStructure ps = ScreenScenes.structure(game, type, true);
        game.selectedTarget = TargetInfo.forStructure(ps);
        return ps;
    }

    @Test
    void refineryOpensTheBasesOwnRefinery() {
        PlayerStructure base = select(StructureType.PLAYER_STATION);

        ui.click(CARD + 190f, BUTTON_ROW);

        assertTrue(game.refineryOpen);
        assertEquals(base.id, game.refinerySite().id());
    }

    @Test
    void theOxygenButtonBuysAPack() {
        select(StructureType.PLAYER_STATION);
        int before = TestGames.count(game.ship.inventory, "EL_O");

        ui.click(CARD + 100f, SUPPLY_ROW);

        assertEquals(before + 10, TestGames.count(game.ship.inventory, "EL_O"));
    }

    @Test
    void aDepotHasNoRefineryButton() {
        select(StructureType.STORAGE_DEPOT);

        ui.click(CARD + 190f, BUTTON_ROW);

        assertFalse(game.refineryOpen);
    }
}
