package spaceinc.ui.company;

import spaceinc.company.Campaigns;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** How long a contract has, in minutes under an hour and in hours past it, and the campaign's line. */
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

    @Test
    void noCampaignNoLine() {
        assertTrue(ContractPanel.lines(TestGames.sol()).isEmpty());
    }

    @Test
    void theCampaignComesFirstWithItsSystem() {
        GameState s = TestGames.sol();
        s.company.campaigns.restore(new Campaigns.Saved("LANTERN", 0, 1, "", List.of(), List.of(), -1.0));

        String line = ContractPanel.lines(s).get(0);

        assertTrue(line.startsWith("CAMPAIGN: "), line);
        assertTrue(line.endsWith("1 / 4 · ALDEBARAN"), line);
    }

    @Test
    void aCampaignAtItsChoiceSaysSo() {
        GameState s = TestGames.sol();
        s.company.campaigns.restore(new Campaigns.Saved("LANTERN", 4, 0, "", List.of(), List.of(), -1.0));

        assertEquals("CAMPAIGN: CHOOSE HOW OPERATION LANTERN ENDS", ContractPanel.campaignLine(s));
    }
}
