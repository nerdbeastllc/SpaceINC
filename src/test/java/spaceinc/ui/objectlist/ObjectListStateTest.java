package spaceinc.ui.objectlist;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ObjectListStateTest {
    private final ObjectListState state = new ObjectListState();

    @Test
    void thePanelStartsOnPlanetsUntouched() {
        assertEquals(ObjectListTab.PLANETS, state.tab);
        assertEquals(0, state.scroll);
        assertEquals(ObjectListState.Drag.NONE, state.drag);
        assertEquals(ObjectListLayout.DEFAULT_WIDTH, state.width);
        assertTrue(state.x < 0f && state.y < 0f && state.height < 0f);
    }

    @Test
    void foldingTogglesOnePlanetAtATime() {
        state.toggleCollapsed("SOL/MARS");

        assertTrue(state.isCollapsed("SOL/MARS"));
        assertFalse(state.isCollapsed("SOL/EARTH"));
        state.toggleCollapsed("SOL/MARS");
        assertFalse(state.isCollapsed("SOL/MARS"));
    }
}
