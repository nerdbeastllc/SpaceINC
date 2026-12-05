package spaceinc.combat.allies;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileBrainTest;
import spaceinc.company.Campaigns;
import spaceinc.company.Company;
import spaceinc.config.CampaignRules;
import spaceinc.game.GameState;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A campaign's allies arriving against raiders in the system of the stage under way. */
class CampaignWingTest {
    private static GameState game(String systemId) {
        GameState s = TestGames.in(systemId);
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        s.company.restore(new Company.Saved(4, "", Company.NO_LIVERY, false, 0, 1, List.of()));
        s.company.campaigns.restore(new Campaigns.Saved("LANTERN", 0, 0, "", List.of(), List.of(), -1.0));
        return s;
    }

    private static void raider(GameState s) {
        Hostile h = HostileBrainTest.hostile(s, 2, Hostile.Mode.RAID, new Vector3f(s.ship.position).add(40f, 0f, 0f));
        h.doing = Hostile.Doing.CHASE;
    }

    private static void runFor(GameState s, double seconds) {
        for (double t = 0.0; t < seconds; t += 0.1) s.combat.allies.wing.update(s, 0.1f);
    }

    @Test
    void theWingArrivesAgainstRaidersInTheStagesSystem() {
        GameState s = game("ALDEBARAN");
        raider(s);

        s.combat.allies.wing.update(s, 0.1f);
        assertTrue(s.statusMsg.contains("ALLIES INBOUND"), s.statusMsg);

        runFor(s, CampaignRules.get().allySeconds() + 0.5);

        List<AlliedShip> ships = s.combat.allies.wing.ships();
        assertEquals(2, ships.size());
        assertEquals(AlliedShip.Role.CAMPAIGN, ships.get(0).role);
    }

    @Test
    void noWingComesElsewhere() {
        GameState s = game("SOL");
        raider(s);

        runFor(s, CampaignRules.get().allySeconds() + 0.5);

        assertTrue(s.combat.allies.wing.ships().isEmpty());
    }

    @Test
    void noWingComesWithoutRaiders() {
        GameState s = game("ALDEBARAN");

        runFor(s, CampaignRules.get().allySeconds() + 0.5);

        assertTrue(s.combat.allies.wing.ships().isEmpty());
    }
}
