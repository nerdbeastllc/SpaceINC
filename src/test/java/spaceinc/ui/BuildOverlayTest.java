package spaceinc.ui;

import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.structures.Settlements;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.Graphics;
import spaceinc.testsupport.GraphicsTest;
import spaceinc.testsupport.ScreenHud;
import spaceinc.testsupport.TestGames;
import spaceinc.testsupport.TestSandbox;
import spaceinc.testsupport.TestUi;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The build menu as drawn. */
@GraphicsTest
class BuildOverlayTest {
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
    void openMenu() {
        TestSandbox.empty();
        game = TestGames.sol();
        Graphics.resize(game, TestGames.WIDTH, TestGames.HEIGHT);
        ui = new TestUi(game);
        game.buildMenuOpen = true;
    }

    /** The parts a structure takes, as its row words them. */
    private static String price(StructureType type) {
        if (type == StructureType.SETTLEMENT) return "FOUNDING: " + Settlements.costText();
        if (type.isGate()) return spaceinc.ui.company.GateWindow.costText();
        int parts = type.cost.values().stream().mapToInt(Integer::intValue).sum();
        String list = type.cost.entrySet().stream()
            .map(e -> e.getValue() + " " + ItemCatalog.get().items.get(e.getKey()).shortCode)
            .collect(Collectors.joining(" "));
        return parts + " PARTS: " + list;
    }

    @ParameterizedTest
    @EnumSource(StructureType.class)
    void everyStructureIsOfferedWithItsPurposeAndPrice(StructureType type) {
        hud.show(game);

        assertTrue(hud.texts().containsAll(List.of(type.displayName, type.description, price(type))),
            hud.texts().toString());
    }

    @ParameterizedTest
    @EnumSource(value = StructureType.class, names = {"SURFACE_MINE", "GAS_HARVESTER", "SETTLEMENT", "JUMP_GATE"}, mode = EnumSource.Mode.EXCLUDE)
    void thePlaceButtonOfEachRowChoosesThatStructure(StructureType type) {
        hud.show(game);
        ScreenHud.Label button = hud.labels.stream().filter(l -> l.text().equals("PLACE"))
            .skip(type.ordinal()).findFirst().orElseThrow();

        ui.click(button.middleX(), button.middleY());

        assertEquals(type, game.placingStructureType);
        assertFalse(hud.show(game).says("CONSTRUCTION //"));
    }

    @Test
    void everyLineFitsInsideTheMenu() {
        float right = (game.winWidth + BuildOverlay.MODAL_W) * 0.5f;
        float left = (game.winWidth - BuildOverlay.MODAL_W) * 0.5f;
        float top = (game.winHeight - BuildOverlay.MODAL_H) * 0.5f;
        WindowRect menu = new WindowRect(left, top, BuildOverlay.MODAL_W, BuildOverlay.MODAL_H);

        hud.show(game).labels.stream().filter(l -> l.text().contains("PARTS: ") || l.text().contains("ORBITAL"))
            .filter(l -> menu.contains(l.x(), l.y()))
            .forEach(l -> assertTrue(l.x() + l.area().width() <= right, l.text()));
    }

    @Test
    void theCrossClosesTheMenu() {
        hud.click(ui, "X");

        assertFalse(game.buildMenuOpen);
        assertFalse(hud.show(game).says("CONSTRUCTION //"));
    }
}
