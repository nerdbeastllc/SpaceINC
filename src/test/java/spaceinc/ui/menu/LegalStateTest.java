package spaceinc.ui.menu;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LegalStateTest {
    private final LegalState legal = new LegalState();

    @Test
    void theScreenStartsClosed() {
        assertFalse(legal.isOpen());
    }

    @ParameterizedTest
    @EnumSource(value = LegalState.Mode.class, names = {"ACCEPT", "ABOUT"})
    void openingShowsTheTopOfTheAgreement(LegalState.Mode mode) {
        legal.show(LegalState.Page.THIRD_PARTY);
        legal.scroll = 9;

        legal.open(mode);

        assertTrue(legal.isOpen());
        assertEquals(LegalState.Page.AGREEMENT, legal.page);
        assertEquals(0, legal.scroll);
    }

    @Test
    void closingShutsTheScreen() {
        legal.open(LegalState.Mode.ABOUT);

        legal.close();

        assertFalse(legal.isOpen());
    }
}
