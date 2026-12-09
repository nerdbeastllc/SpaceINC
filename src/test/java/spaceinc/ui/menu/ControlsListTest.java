package spaceinc.ui.menu;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ControlsListTest {
    private static List<String> keys() {
        return ControlsMenu.sections().stream().flatMap(s -> s.bindings().stream()).map(ControlsMenu.Binding::keys).toList();
    }

    @Test
    void theContractsArchiveAndScanKeysAreListed() {
        assertTrue(keys().containsAll(List.of("H", "U", "HOLD V")), keys().toString());
    }

    @Test
    void bothColumnsStillFit() {
        float room = ControlsMenu.PANEL_H - 48f - ControlsMenu.COLUMNS_Y;

        assertTrue(ControlsMenu.height(ControlsMenu.LEFT) <= room);
        assertTrue(ControlsMenu.height(ControlsMenu.RIGHT) <= room);
    }
}
