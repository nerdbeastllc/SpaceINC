package spaceinc.ui.hud;

import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.ship.ShipTanks;
import spaceinc.testsupport.Graphics;
import spaceinc.testsupport.GraphicsTest;
import spaceinc.testsupport.ScreenHud;
import spaceinc.testsupport.ScreenPixels;
import spaceinc.testsupport.ScreenScenes;
import spaceinc.testsupport.TestGames;
import spaceinc.ui.WindowRect;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The oxygen, hydrogen and xenon gauges. */
@GraphicsTest
class TankGaugesTest {
    private static ScreenHud hud;

    private GameState game;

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
        ScreenScenes.emptied(game.ship.inventory);
    }

    /** The text to the right of a tank's name, this far from the left edge. */
    private String reading(ShipTanks.Tank tank, float x) {
        float y = hud.show(game).exactly(tank.name()).y();
        return hud.labels.stream().filter(l -> l.y() == y && l.x() == x).findFirst().orElseThrow().text();
    }

    @ParameterizedTest
    @CsvSource({ "1.0, 100%", "0.5, 50%", "0.501, 51%", "0.0001, 1%", "0.0, 0%" })
    void aGaugeRoundsUpSoThatOnlyAnEmptyTankReadsNothing(double level, String percent) {
        game.ship.tanks.setLevel(ShipTanks.Tank.HYDROGEN, level);

        assertEquals(percent, reading(ShipTanks.Tank.HYDROGEN, 312f));
    }

    @ParameterizedTest
    @EnumSource(ShipTanks.Tank.class)
    void eachGaugeCountsItsSpareUnits(ShipTanks.Tank tank) {
        TestGames.give(game.ship.inventory, ItemCatalog.get().survival.fuelItem(tank), 3 + tank.ordinal());

        assertEquals("X" + (3 + tank.ordinal()), reading(tank, 364f));
    }

    /** How many pixels of a gauge's bar, along its middle, have the colour of its name. */
    private int barLength(ShipTanks.Tank tank) {
        BufferedImage picture = hud.picture(game);
        ScreenHud.Label name = hud.exactly(tank.name());
        HudOverlay.Rgba color = name.color();
        int packed = Math.round(color.r * 255) << 16 | Math.round(color.g * 255) << 8 | Math.round(color.b * 255);
        return ScreenPixels.count(picture, new WindowRect(112f, name.y() + 4f, 190f, 1f), c -> c == packed);
    }

    @ParameterizedTest
    @CsvSource({ "OXYGEN, 1.0, 190", "HYDROGEN, 0.5, 95", "XENON, 0.0, 0" })
    void aBarIsAsLongAsItsTankIsFull(ShipTanks.Tank tank, double level, int length) {
        game.ship.tanks.setLevel(tank, level);

        assertEquals(length, barLength(tank), 1);
    }

    @Test
    void theGaugesSitAboveTheSpeedPanelAtAnyHeight() {
        Graphics.resize(game, 1000, 700);

        hud.show(game);

        assertTrue(hud.exactly("XENON").y() < hud.label("SPEED:").y());
        assertTrue(hud.exactly("OXYGEN").y() > 700f - 200f);
    }
}
