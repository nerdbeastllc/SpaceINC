package spaceinc.ui.hud;

import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.TestGames;
import spaceinc.ui.WindowRect;

import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The list of parts an unfinished structure needs, and the button that opens it. */
class MaterialsPanelTest {
    private GameState game;
    private PlayerStructure depot;

    @BeforeEach
    void anUnfinishedDepotIsSelected() {
        game = TestGames.sol();
        depot = new PlayerStructure("PSTRUCT_1", game.currentSystemId, StructureType.STORAGE_DEPOT, new Vector3f());
        game.playerStructures.add(depot);
        game.selectedTarget = TargetInfo.forStructure(depot);
    }

    private boolean clickOn(WindowRect r) {
        return MaterialsPanel.click(game, r.x() + 2f, r.y() + 2f);
    }

    private boolean clickClose() {
        WindowRect at = MaterialsPanel.area(game, depot);
        return MaterialsPanel.click(game, at.x() + at.width() - 12f, at.y() + 12f);
    }

    @Test
    void everyPartIsListedWithWhatHasArrived() {
        depot.delivered.put("SUB_STRUCTURAL_BEAM", 60);
        depot.delivered.put("SUB_HULL_PLATE", 25);

        List<MaterialsPanel.Line> lines = MaterialsPanel.lines(depot);

        assertEquals(StructureType.STORAGE_DEPOT.cost.size(), lines.size());
        assertEquals(new MaterialsPanel.Line(ItemCatalog.get().items.get("SUB_STRUCTURAL_BEAM").name, 60, 60), lines.get(0));
        assertTrue(lines.get(0).isDone());
        assertEquals("DONE", lines.get(0).status());
        assertEquals(25, lines.get(1).delivered());
        assertFalse(lines.get(1).isDone());
        assertEquals("35 LEFT", lines.get(1).status());
        assertEquals(0, lines.get(2).delivered());
    }

    @Test
    void morePartsThanNeededCountAsJustEnough() {
        depot.delivered.put("SUB_STRUCTURAL_BEAM", 75);

        assertEquals(60, MaterialsPanel.lines(depot).get(0).delivered());
    }

    @Test
    void theButtonOpensAndClosesTheList() {
        assertNull(MaterialsPanel.shown(game));

        assertTrue(clickOn(MaterialsPanel.button(game)));
        assertSame(depot, MaterialsPanel.shown(game));

        assertTrue(clickOn(MaterialsPanel.button(game)));
        assertNull(MaterialsPanel.shown(game));
    }

    @Test
    void theCrossClosesTheList() {
        clickOn(MaterialsPanel.button(game));

        assertTrue(clickClose());

        assertNull(MaterialsPanel.shown(game));
    }

    @Test
    void aClickOnTheOpenListGoesNoFurther() {
        clickOn(MaterialsPanel.button(game));
        WindowRect at = MaterialsPanel.area(game, depot);

        assertTrue(MaterialsPanel.click(game, at.x() + 40f, at.y() + at.height() - 4f));
        assertSame(depot, MaterialsPanel.shown(game));
    }

    @Test
    void theListGoesWhenAnotherTargetIsPicked() {
        clickOn(MaterialsPanel.button(game));

        game.selectedTarget = null;

        assertNull(MaterialsPanel.shown(game));
        assertFalse(clickOn(MaterialsPanel.button(game)));
    }

    @Test
    void aFinishedStructureHasNoList() {
        clickOn(MaterialsPanel.button(game));

        depot.proto = false;

        assertNull(MaterialsPanel.shown(game));
        assertFalse(clickOn(MaterialsPanel.button(game)));
    }

    @Test
    void theListHangsBelowTheInfoPanelWithARowForEachPart() {
        WindowRect at = MaterialsPanel.area(game, depot);

        assertEquals(18f + MaterialsPanel.CARD_HEIGHT, at.y(), 10f);
        assertTrue(at.y() > 18f + MaterialsPanel.CARD_HEIGHT);
        assertEquals(game.winWidth - 18f, at.x() + at.width(), 1e-3f);
    }
}
