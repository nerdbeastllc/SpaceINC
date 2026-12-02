package spaceinc.ui.fleet;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FleetStateTest {
    private final FleetState state = new FleetState();

    @Test
    void theWindowStartsClosedAndUnplaced() {
        assertFalse(state.open);
        assertEquals(FleetState.Page.ROSTER, state.page);
        assertTrue(state.x < 0f && state.y < 0f);
    }

    @Test
    void togglingSelectsAndDeselects() {
        state.toggleSelected(3);
        assertTrue(state.isSelected(3));

        state.toggleSelected(3);
        assertFalse(state.isSelected(3));
    }

    @Test
    void selectingReplacesTheEarlierSelection() {
        state.toggleSelected(1);

        state.select(List.of(2, 3));

        assertEquals(List.of(false, true, true),
            List.of(state.isSelected(1), state.isSelected(2), state.isSelected(3)));
    }

    @Test
    void oneDroneCanBeDeselected() {
        state.select(List.of(1, 2));

        state.deselect(1);
        state.deselect(9);

        assertFalse(state.isSelected(1) || state.isSelected(9));
        assertTrue(state.isSelected(2));
    }

    @Test
    void showingAPageStartsAtItsTop() {
        state.scroll = 7;

        state.show(FleetState.Page.TARGETS);

        assertEquals(0, state.scroll);
        assertEquals(FleetState.Page.TARGETS, state.page);
    }

    @Test
    void resettingForgetsTheSelectionAndTheOrderButKeepsTheWindow() {
        state.open = true;
        state.select(List.of(1));
        state.show(FleetState.Page.DROPOFFS);

        state.reset();

        assertFalse(state.isSelected(1));
        assertEquals(FleetState.Page.ROSTER, state.page);
        assertTrue(state.open);
    }
}
