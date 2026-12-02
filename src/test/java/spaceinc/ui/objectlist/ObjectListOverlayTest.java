package spaceinc.ui.objectlist;

import spaceinc.game.GameState;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.Graphics;
import spaceinc.testsupport.GraphicsTest;
import spaceinc.testsupport.ScreenHud;
import spaceinc.testsupport.ScreenScenes;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;
import spaceinc.ui.hud.HudOverlay;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The object list panel as drawn: its tabs, rows and scrollbar. */
@GraphicsTest
class ObjectListOverlayTest {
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
        TestSandbox.empty();
        game = TestGames.sol();
        Graphics.resize(game, TestGames.WIDTH, TestGames.HEIGHT);
        ui = new TestUi(game);
    }

    @ParameterizedTest
    @EnumSource(ObjectListTab.class)
    void aTabClickedShowsItsRows(ObjectListTab tab) {
        ScreenScenes.drone(game, "MINING");

        hud.click(ui, tab.label);
        hud.show(game);

        assertEquals(tab, game.objectList.tab);
        assertEquals(HudOverlay.WHITE, hud.exactly(tab.label).color());
        assertTrue(hud.says(tab.rows(game).get(0).name()));
    }

    @Test
    void theOtherTabsAreMuted() {
        hud.show(game);

        assertEquals(HudOverlay.MUTED, hud.exactly("DRONES").color());
    }

    @Test
    void anEmptyTabSaysSo() {
        game.objectList.tab = ObjectListTab.DRONES;

        assertTrue(hud.show(game).says("NO DRONES DEPLOYED IN THIS SYSTEM"));
    }

    @Test
    void anUnfinishedStructureIsListedWithANoteAfterItsName() {
        ScreenScenes.structure(game, StructureType.ORBITAL_FACTORY, false);
        game.objectList.tab = ObjectListTab.STATIONS;

        hud.show(game);

        ScreenHud.Label name = hud.exactly(StructureType.ORBITAL_FACTORY.displayName);
        ScreenHud.Label note = hud.exactly(ObjectListTab.UNFINISHED);
        assertEquals(name.y(), note.y());
        assertTrue(note.x() > name.x() + HudOverlay.textWidth(name.text(), 1.35f));
        assertEquals(HudOverlay.GOLD, note.color());
    }

    @Test
    void aRowClickedIsHighlightedAsTheTarget() {
        hud.click(ui, "EARTH");
        hud.show(game);

        assertEquals("EARTH", game.selectedTarget.name);
        assertEquals(HudOverlay.CYAN, hud.exactly("EARTH").color());
        assertEquals(HudOverlay.WHITE, hud.exactly("VENUS").color());
    }

    @Test
    void moonsAreMutedAndTheirPlanetCanBeFolded() {
        game.objectList.height = 700f;
        game.objectList.y = 100f;
        assertEquals(HudOverlay.MUTED, hud.show(game).exactly("LUNA").color());
        ScreenHud.Label earth = hud.exactly("EARTH");
        ScreenHud.Label marker = hud.labels.stream()
            .filter(l -> l.y() == earth.y() && l.text().equals("[-]")).findFirst().orElseThrow();

        ui.click(marker.middleX(), marker.middleY());
        hud.show(game);

        assertFalse(hud.texts().contains("LUNA"));
        assertTrue(hud.texts().contains("[+]"));
    }

    private List<String> names() {
        ObjectListLayout at = ObjectListLayout.of(game);
        return hud.show(game).labels.stream()
            .filter(l -> l.x() > at.x() && l.y() >= at.listTop() && l.y() < at.listTop() + at.trackHeight())
            .map(ScreenHud.Label::text).filter(t -> !t.startsWith("[")).toList();
    }

    @Test
    void onlyTheRowsThatFitAreShownFromTheScrollPosition() {
        List<String> all = ObjectListTab.PLANETS.rows(game).stream().map(ObjectListTab.Row::name).toList();
        int fit = ObjectListLayout.of(game).visibleRows();
        game.objectList.scroll = 3;

        assertEquals(all.subList(3, 3 + fit), names());
    }

    private float thumbTop() {
        float x = ObjectListLayout.of(game).scrollbarX() + 1f;
        return hud.show(game).fills.stream().filter(f -> f.area().x() == x && f.area().width() == 6f)
            .map(f -> f.area().y()).findFirst().orElse(-1f);
    }

    @Test
    void theScrollbarRunsFromTheTopOfTheListToTheBottom() {
        ObjectListLayout at = ObjectListLayout.of(game);
        int rows = ObjectListTab.PLANETS.rows(game).size();

        assertEquals(at.listTop(), thumbTop());
        game.objectList.scroll = rows;

        assertEquals(at.listTop() + at.trackHeight() - at.thumbHeight(rows), thumbTop(), 0.01f);
    }

    @Test
    void aShortListHasNoScrollbar() {
        game.objectList.tab = ObjectListTab.SHIPS;

        assertEquals(-1f, thumbTop());
    }

    @Test
    void thePanelIsDrawnWhereThePlayerPutIt() {
        game.objectList.x = 100f;
        game.objectList.y = 300f;

        ScreenHud.Label title = hud.show(game).exactly("SYSTEM OBJECTS");

        assertEquals(112f, title.x());
        assertEquals(308f, title.y());
    }
}
