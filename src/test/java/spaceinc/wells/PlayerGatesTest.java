package spaceinc.wells;

import spaceinc.company.Company;
import spaceinc.config.WellRules;
import spaceinc.game.GameState;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.TestGames;
import spaceinc.world.StarSystem;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Beginning, paying for, finishing and losing the company's jump gates. */
class PlayerGatesTest {
    private final WellRules rules = WellRules.get();

    /** A rank 5 company with plenty of credits, at this system's well, knowing these other wells too. */
    private static GameState game(String systemId, String... alsoKnown) {
        GameState s = TestGames.in(systemId);
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        s.company.restore(new Company.Saved(5, "", Company.NO_LIVERY, false, 0, 1, List.of()));
        s.credits = 5_000_000;
        List<String> known = new java.util.ArrayList<>(List.of(systemId));
        known.addAll(List.of(alsoKnown));
        s.wells.restore(new Wells.Saved(known, 0, java.util.Map.of()));
        s.selectedTarget = s.wells.wellHere(s);
        return s;
    }

    /** Begins and builds a gate from here, finishing it at once. */
    private static PlayerStructure built(GameState s, String to) {
        PlayerGates.begin(s);
        PlayerGates.build(s, to);
        PlayerStructure gate = PlayerGates.gateAt(s, s.currentSystemId);
        gate.proto = false;
        s.wells.update(s, 0.1);
        return gate;
    }

    private static boolean hasCompanyGate(GameState s, String to) {
        return s.starSystem.jumpGates.stream().anyMatch(g -> g.isPlayerBuilt && g.targetSystemId.equals(to));
    }

    @Test
    void aGateNeedsRankFive() {
        GameState s = game("PROXIMA", "ALDEBARAN");
        s.company.restore(new Company.Saved(4, "", Company.NO_LIVERY, false, 0, 1, List.of()));

        assertEquals("A JUMP GATE NEEDS COMPANY RANK 5", PlayerGates.begin(s));
        assertNull(s.storyWindows.gateFrom);
    }

    @Test
    void aGateNeedsAWellTargeted() {
        GameState s = game("PROXIMA", "ALDEBARAN");
        s.selectedTarget = null;

        assertEquals("TARGET A WELL TO BUILD A JUMP GATE ON IT", PlayerGates.begin(s));
    }

    @Test
    void aGateNeedsAnotherKnownWell() {
        GameState s = game("PROXIMA");

        assertTrue(PlayerGates.begin(s).startsWith("NO OTHER KNOWN WELL"));
    }

    @Test
    void beginningOpensTheGateWindowOnKnownWellsOnly() {
        GameState s = game("PROXIMA", "ALDEBARAN", "SOL");

        PlayerGates.begin(s);

        assertEquals("PROXIMA", s.storyWindows.gateFrom);
        assertEquals(List.of("ALDEBARAN", "SOL"), PlayerGates.destinations(s, "PROXIMA").stream().map(WellRules.Well::system).toList());
    }

    @Test
    void buildingPaysTheFeeAndPlacesTheGateOnTheWell() {
        GameState s = game("PROXIMA", "ALDEBARAN");
        PlayerGates.begin(s);

        String said = PlayerGates.build(s, "ALDEBARAN");

        PlayerStructure gate = PlayerGates.gateAt(s, "PROXIMA");
        assertTrue(said.startsWith("JUMP GATE TO ALDEBARAN BEGUN"), said);
        assertEquals(5_000_000 - rules.gate().fee(), s.credits);
        assertEquals(StructureType.JUMP_GATE, gate.type);
        assertEquals("ALDEBARAN", gate.gateTo);
        assertTrue(gate.proto && gate.position.distance(rules.in("PROXIMA").position()) < 1e-3f, "under construction, on the well");
    }

    @Test
    void aGateCostsMoreThanTheCompanyHas() {
        GameState s = game("PROXIMA", "ALDEBARAN");
        s.credits = 1000;
        PlayerGates.begin(s);

        assertTrue(PlayerGates.build(s, "ALDEBARAN").contains("NEEDS"));
        assertNull(PlayerGates.gateAt(s, "PROXIMA"));
    }

    @Test
    void aLivingWellAsksTwiceAndCostsStandingAndHarm() {
        GameState s = game("RIGEL", "PROXIMA");
        double holdouts = s.story.reputation.of("HOLDOUTS");
        PlayerGates.begin(s);

        assertTrue(PlayerGates.build(s, "PROXIMA").contains("CLICK AGAIN"));
        assertNull(PlayerGates.gateAt(s, "RIGEL"));
        PlayerGates.build(s, "PROXIMA");

        assertEquals(rules.gate().living().harm(), s.wells.choirHarm());
        assertEquals(holdouts + rules.gate().living().standing().get("HOLDOUTS"), s.story.reputation.of("HOLDOUTS"), 1e-9);
    }

    @Test
    void aFinishedGateLinksBothSystems() {
        GameState s = game("PROXIMA", "ALDEBARAN");

        PlayerStructure gate = built(s, "ALDEBARAN");

        PlayerStructure far = PlayerGates.gateAt(s, "ALDEBARAN");
        assertEquals("PROXIMA", far.gateTo);
        assertFalse(far.proto);
        assertTrue(PlayerGates.isLinked(s, gate) && hasCompanyGate(s, "ALDEBARAN"));
        assertEquals(List.of("ALDEBARAN"), PlayerGates.links(s, "PROXIMA"));
    }

    @Test
    void aKnockedOutEndBreaksTheLink() {
        GameState s = game("PROXIMA", "ALDEBARAN");
        built(s, "ALDEBARAN");

        PlayerGates.gateAt(s, "ALDEBARAN").offline = true;
        s.wells.update(s, 0.1);

        assertFalse(hasCompanyGate(s, "ALDEBARAN"));
        assertTrue(PlayerGates.links(s, "PROXIMA").isEmpty());
    }

    @Test
    void theCompanyGateIsThereOnArrival() {
        GameState s = game("PROXIMA", "ALDEBARAN");
        built(s, "ALDEBARAN");

        s.jumpToSystem(s.galaxyMap.findById("ALDEBARAN"));

        StarSystem.JumpGate gate = s.starSystem.jumpGates.get(0);
        assertTrue(gate.isPlayerBuilt);
        assertEquals("PROXIMA", gate.targetSystemId);
    }

    @Test
    void aWellWithAGateTakesNoOther() {
        GameState s = game("PROXIMA", "ALDEBARAN", "TEIDE");
        built(s, "ALDEBARAN");
        s.selectedTarget = s.wells.wellHere(s);

        assertEquals("THIS WELL HOLDS A GATE ALREADY", PlayerGates.begin(s));
        assertEquals(List.of("TEIDE"), PlayerGates.destinations(s, "SIRIUS_B").stream().map(WellRules.Well::system).toList());
    }
}
