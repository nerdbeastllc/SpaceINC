package spaceinc.combat.threat;

import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ThreatHintsTest {
    @Test
    void aTributeDemandSaysHowToPayAndWhatIgnoringItMeans() {
        String text = new TributeDemand("SYNDICATE", 5000, 45.0).text();

        assertTrue(text.endsWith("0:45  [P] PAY · IGNORE = RAID"), text);
    }

    @Test
    void firstContactSaysHowToFight() {
        GameState s = TestGames.sol();

        s.combat.threat.firstContact(s);

        assertTrue(s.statusMsg.startsWith("FIRST CONTACT"), s.statusMsg);
        assertTrue(s.statusMsg.endsWith("T LOCK · G FIRE"), s.statusMsg);
    }
}
