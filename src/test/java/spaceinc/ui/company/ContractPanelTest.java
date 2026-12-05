package spaceinc.ui.company;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** How long a contract has, in minutes under an hour and in hours past it. */
class ContractPanelTest {
    @Test
    void underAnHourIsShownInMinutes() {
        assertEquals("41 MIN", ContractPanel.duration(41));
    }

    @Test
    void wholeHoursAreShownInHours() {
        assertEquals("8 H", ContractPanel.duration(480));
    }

    @Test
    void longerTimesAreShownInHoursAndMinutes() {
        assertEquals("8 H 20 MIN", ContractPanel.duration(500));
    }
}
