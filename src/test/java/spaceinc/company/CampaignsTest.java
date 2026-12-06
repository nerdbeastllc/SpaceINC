package spaceinc.company;

import spaceinc.combat.threat.ThreatDirector;
import spaceinc.config.CampaignRules;
import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.story.Mission;
import spaceinc.story.Missions;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.structures.Goods;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Campaigns offered at rank 4, their stages, their endings and what winning one changes. */
class CampaignsTest {
    private final CampaignRules rules = CampaignRules.get();

    /** A rank 4 company in this system. */
    private static GameState game(String systemId) {
        GameState s = TestGames.in(systemId);
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        rank(s, 4);
        return s;
    }

    private static void rank(GameState s, int rank) {
        s.company.restore(new Company.Saved(rank, "", Company.NO_LIVERY, false, 0, 1, List.of()));
    }

    /** The campaign held at the start of this stage, as a save would leave it. */
    private static void at(GameState s, String id, int stage) {
        s.company.campaigns.restore(new Campaigns.Saved(id, stage, 0, "", List.of(), List.of("LANTERN", "RIGEL_LINE"), -1.0));
    }

    /** The campaign is over, won this way, and the credits are as expected. */
    private static void assertWon(GameState s, String wonAs, int credits) {
        assertNull(s.company.campaigns.active());
        assertEquals(List.of(wonAs), s.company.campaigns.won());
        assertEquals(credits, s.credits);
    }

    private static void heard(GameState s, StoryEvent event, String subject, int times) {
        for (int i = 0; i < times; i++) s.company.campaigns.heard(s, event, subject);
    }

    private static boolean withdrawn(GameState s, String systemId, String faction) {
        Double until = s.combat.threat.tributeUntil.get(ThreatDirector.tributeKey(systemId, faction));
        return until != null && until.isInfinite();
    }

    @Test
    void nothingIsOfferedBelowRankFour() {
        GameState s = game("SOL");
        rank(s, 3);

        s.company.campaigns.update(s);

        assertTrue(s.company.campaigns.offers(s).isEmpty());
        assertTrue(s.company.campaigns.saved().offered().isEmpty());
    }

    @Test
    void atRankFourBothAreOfferedOnceEach() {
        GameState s = game("SOL");

        for (int i = 0; i < 4; i++) s.company.campaigns.update(s);

        assertEquals(2, s.company.campaigns.offers(s).size());
        assertEquals(List.of("LANTERN", "RIGEL_LINE"), s.company.campaigns.saved().offered());
    }

    @Test
    void onlyOneCampaignIsHeldAtATime() {
        GameState s = game("SOL");

        String said = s.company.campaigns.accept(s, "LANTERN");

        assertTrue(said.startsWith("CAMPAIGN ACCEPTED: OPERATION LANTERN") && said.endsWith("0 / 4"), said);
        String second = s.company.campaigns.accept(s, "RIGEL_LINE");

        assertEquals("THE COMPANY IS ALREADY ON A CAMPAIGN", second);
        assertTrue(s.company.campaigns.offers(s).isEmpty());
    }

    @Test
    void killsCountOnlyForTheStagesFactionInItsSystem() {
        GameState s = game("ALDEBARAN");
        s.company.campaigns.accept(s, "LANTERN");
        int before = s.credits;

        heard(s, StoryEvent.HOSTILE_KILLED, "SCAVENGERS", 2);
        assertEquals(0, s.company.campaigns.progress());

        heard(s, StoryEvent.HOSTILE_KILLED, "SYNDICATE", 4);

        assertEquals(1, s.company.campaigns.stageNumber());
        assertEquals(before + rules.campaign("LANTERN").stages().get(0).pay(), s.credits);
        assertEquals(CampaignRules.Kind.HOLD, s.company.campaigns.current().kind());
    }

    @Test
    void killsElsewhereDoNotCount() {
        GameState s = game("SOL");
        s.company.campaigns.accept(s, "LANTERN");

        heard(s, StoryEvent.HOSTILE_KILLED, "SYNDICATE", 4);

        assertEquals(0, s.company.campaigns.stageNumber());
        assertEquals(0, s.company.campaigns.progress());
    }

    @Test
    void anOutpostDestroyedForACampaignIsNeverRebuilt() {
        GameState s = game("ALDEBARAN");
        at(s, "LANTERN", 2);

        heard(s, StoryEvent.OUTPOST_DESTROYED, "SYNDICATE", 1);

        assertEquals(3, s.company.campaigns.stageNumber());
        assertTrue(s.combat.outposts.rebuildAt().get("ALDEBARAN").isInfinite());
    }

    @Test
    void aHoldStageCallsItsRaidsAndCountsThoseDrivenOff() {
        GameState s = game("PROXIMA");
        at(s, "LANTERN", 1);

        s.company.campaigns.update(s);
        assertTrue(s.combat.threat.pending.containsKey("PROXIMA"), "the stage calls a raid");

        heard(s, StoryEvent.ENCOUNTER_ENDED, "SYNDICATE", 1);
        assertEquals(0, s.company.campaigns.progress(), "a raid still on its way has not been driven off");

        s.combat.threat.pending.remove("PROXIMA");
        heard(s, StoryEvent.ENCOUNTER_ENDED, "SYNDICATE", 1);
        assertEquals(1, s.company.campaigns.progress());
        assertEquals("RAIDS 1 / 2", s.company.campaigns.objective().replaceFirst(".* · ", ""));

        s.company.campaigns.update(s);
        assertFalse(s.combat.threat.pending.containsKey("PROXIMA"), "the next raid waits for the gap");
    }

    @Test
    void aHoldStageCallsNoRaidAwayFromItsSystem() {
        GameState s = game("SOL");
        at(s, "LANTERN", 1);

        s.company.campaigns.update(s);

        assertTrue(s.combat.threat.pending.isEmpty());
    }

    @Test
    void voidCoresAreDeliveredAtCentauri() {
        GameState s = game("CENTAURI");
        at(s, "RIGEL_LINE", 2);
        s.ship.position.set(ContractStations.here(s, "CENTAURI_MARKET").position).add(5f, 0f, 0f);

        assertTrue(s.company.campaigns.deliver(s).startsWith("NO "));

        s.ship.inventory.addOrStack(ItemCatalog.get().items.get("VOID_CORE"), 1);
        s.company.campaigns.deliver(s);

        assertEquals(3, s.company.campaigns.stageNumber());
        assertEquals(0, Goods.count(s.ship.inventory, "VOID_CORE"));
    }

    @Test
    void lanternWaitsForAChoiceAfterItsLastStage() {
        GameState s = game("EPSILON");
        at(s, "LANTERN", 3);

        heard(s, StoryEvent.HOSTILE_KILLED, "SYNDICATE", 5);

        assertTrue(s.company.campaigns.atChoice());
        assertNull(s.company.campaigns.current());
        assertEquals("LANTERN", s.company.campaigns.active().id());
    }

    @Test
    void warAddsAStageThenWithdrawsTheSyndicateFromTheTowns() {
        GameState s = game("EPSILON");
        at(s, "LANTERN", 4);
        int before = s.credits;

        s.company.campaigns.choose(s, "WAR");
        assertEquals("DESTROY THE SYNDICATE OUTPOST AT AEGIR", s.company.campaigns.objective());
        heard(s, StoryEvent.OUTPOST_DESTROYED, "SYNDICATE", 1);

        assertWon(s, "LANTERN:WAR", before + 40000 + rules.campaign("LANTERN").pay());
        assertEquals(List.of(true, true, false), List.of(withdrawn(s, "ALDEBARAN", "SYNDICATE"),
            withdrawn(s, "PROXIMA", "SYNDICATE"), withdrawn(s, "EPSILON", "SYNDICATE")));
        assertEquals(1, Goods.count(s.ship.inventory, "BP_RAILGUN_MK2"));
    }

    @Test
    void theDealCostsCreditsAndEndsAtOnce() {
        GameState s = game("EPSILON");
        at(s, "LANTERN", 4);
        s.credits = 1000;

        assertTrue(s.company.campaigns.choose(s, "DEAL").contains("NEEDS"));
        assertTrue(s.company.campaigns.atChoice());

        s.credits = 600000;
        s.company.campaigns.choose(s, "DEAL");

        assertWon(s, "LANTERN:DEAL", 600000 - 500000 + rules.campaign("LANTERN").pay());
        assertTrue(withdrawn(s, "EPSILON", "SYNDICATE"));
        assertTrue(s.company.campaigns.hasWon("LANTERN"));
    }

    @Test
    void abandoningCostsStandingWithWhoeverAsked() {
        GameState s = game("SOL");
        s.company.campaigns.accept(s, "LANTERN");
        double before = s.story.reputation.of("HOLDOUTS");

        s.company.campaigns.abandon(s);

        assertNull(s.company.campaigns.active());
        assertEquals(before - rules.abandonStanding(), s.story.reputation.of("HOLDOUTS"), 1e-9);
        assertEquals(2, s.company.campaigns.offers(s).size(), "it can be taken on again");
    }

    @Test
    void winningACampaignEarnsRankFive() {
        GameState s = game("RIGEL");
        at(s, "RIGEL_LINE", 3);

        int before = s.credits;

        heard(s, StoryEvent.OUTPOST_DESTROYED, "VOID", 1);
        assertWon(s, "RIGEL_LINE", before + 40000 + rules.campaign("RIGEL_LINE").pay());
        assertTrue(withdrawn(s, "RIGEL", "VOID"));
        s.story.missions.restore(new Missions.Saved(Map.of("THE_HEARING", new Mission.Saved(Mission.Status.DONE, 0, 0, 0.0)), Map.of()));
        s.company.update(s);

        assertEquals(5, s.company.rank(), "with THE HEARING answered, as STORY asks");
        assertEquals(List.of("LANTERN", "FOUNDRY"),
            s.company.campaigns.offers(s).stream().map(CampaignRules.Campaign::id).toList(),
            "Lantern is left, and the Foundry opens");
    }

    @Test
    void theFoundryWaitsForTheRigelLine() {
        GameState s = game("SOL");

        assertFalse(s.company.campaigns.offers(s).stream().anyMatch(c -> c.id().equals("FOUNDRY")));

        s.company.campaigns.restore(new Campaigns.Saved("", 0, 0, "", List.of("RIGEL_LINE"), List.of(), -1.0));
        assertTrue(s.company.campaigns.offers(s).stream().anyMatch(c -> c.id().equals("FOUNDRY")));
    }

    @Test
    void eachStageSaysWhenItStarts() {
        GameState s = game("SOL");
        s.company.campaigns.restore(new Campaigns.Saved("", 0, 0, "", List.of("RIGEL_LINE"), List.of(), -1.0));
        s.story.comms.restore(java.util.Set.of("vo_okafor_first_contact_01")); // Okafor was met on the Rigel Line
        s.story.log.restore(List.of());

        assertTrue(s.company.campaigns.accept(s, "FOUNDRY").startsWith("CAMPAIGN ACCEPTED"));
        for (int i = 0; i < 6; i++) StoryEvents.update(s, 20f, false);

        assertTrue(s.story.log.newestFirst().stream().anyMatch(m -> m.resource().contains("vo_foreman_foundry_survey_01")),
            "FOREMAN speaks as the Foundry's first stage starts");
    }

    @Test
    void aSaveKeepsTheCampaignWhereItWas() {
        GameState s = game("SOL");
        s.company.campaigns.restore(new Campaigns.Saved("LANTERN", 4, 0, "WAR", List.of(), List.of(), 99.0));
        Campaigns.Saved saved = s.company.campaigns.saved();

        Campaigns back = new Campaigns(rules);
        back.restore(saved);

        assertEquals(saved, back.saved());
        assertEquals("LANTERN", back.active().id());
        assertEquals(CampaignRules.Kind.OUTPOST, back.current().kind());
    }
}
