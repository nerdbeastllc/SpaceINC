package spaceinc.choir;

import spaceinc.combat.CombatTarget;
import spaceinc.config.ChoirRules;
import spaceinc.config.CombatRules;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.TestGames;
import spaceinc.ui.CombatKeys;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Herds and leviathans appearing, harvested gently, and hunted. */
class ChoirTest {
    private static final String RESIN = "CHOIR_RESIN";
    private final ChoirRules rules = ChoirRules.get();

    /** A game in a system, with the Choir there already arrived. */
    private static GameState game(String systemId) {
        GameState s = TestGames.in(systemId);
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        s.choir.update(s, 0.01f);
        return s;
    }

    /** Puts the leviathan here up out of its world, circling. */
    private void raiseLeviathan(GameState s) {
        Choir choir = s.choir;
        choir.leviathan = new Leviathan(choir.leviathan.planet, rules.leviathans().body(), Leviathan.Phase.UP, 200.0);
        choir.update(s, 0.01f);
    }

    private static int resin(GameState s) {
        return TestGames.count(s.ship.inventory, RESIN);
    }

    @Test
    void aLivingWellsSystemHasAHerdThatIsNotHostile() {
        GameState s = game("RIGEL");

        Herd herd = s.choir.herd();
        assertNotNull(herd);
        int size = herd.drifters().size();
        assertTrue(size >= rules.drifters().herding().fewest() && size <= rules.drifters().herding().most(), "size " + size);
        for (ChoirCreature d : herd.drifters()) {
            assertTrue(d.isChoir());
            assertFalse(d.isHostile());
            assertEquals("CHOIR", d.faction());
        }
    }

    @Test
    void theCoreHasNoHerd() {
        assertNull(game("SOL").choir.herd());
    }

    @Test
    void aGateOnALivingWellKeepsHerdsAway() {
        GameState s = game("RIGEL");
        s.playerStructures.add(new PlayerStructure("PSTRUCT_9", "RIGEL", StructureType.JUMP_GATE, new Vector3f()));

        assertFalse(s.choir.herdComes(s));
        s.choir.update(s, 0.01f);
        assertEquals(Herd.Mood.FLEEING, s.choir.herd().mood());
    }

    @Test
    void theChoirCanBeShotButIsNeverTheNearestTarget() {
        GameState s = game("RIGEL");

        assertTrue(s.combat.targets(s).containsAll(s.choir.herd().drifters()));
        CombatTarget nearest = s.combat.nearestTarget(s);
        assertTrue(nearest == null || !nearest.isChoir());
    }

    @Test
    void theFirstPickSelectsAndTheSecondLocksOn() {
        GameState s = game("RIGEL");
        ChoirCreature drifter = s.choir.herd().drifters().get(0);

        CombatKeys.select(s, TargetInfo.forCombatTarget(drifter));
        assertFalse(s.combat.lock.isOn(drifter));
        assertEquals(drifter, s.selectedTarget.combatTarget);

        CombatKeys.select(s, TargetInfo.forCombatTarget(drifter));
        assertTrue(s.combat.lock.isOn(drifter));
    }

    @Test
    void stayingNearAHerdShedsResinAtNoCost() {
        GameState s = game("RIGEL");
        s.ship.position.set(s.choir.herd().centre());
        double holdouts = s.story.reputation.of("HOLDOUTS");

        s.choir.update(s, (float) rules.drifters().harvest().shedSeconds());

        assertEquals(rules.drifters().harvest().shedResin(), resin(s));
        assertEquals(holdouts, s.story.reputation.of("HOLDOUTS"), 1e-9);
        assertEquals(0, s.wells.choirHarm());
    }

    @Test
    void farFromTheChoirNothingIsShed() {
        GameState s = game("RIGEL");
        s.ship.position.set(s.choir.herd().centre()).add(5000f, 0f, 0f);

        s.choir.update(s, (float) rules.drifters().harvest().shedSeconds());

        assertEquals(0, resin(s));
        assertEquals(-1.0, s.choir.shedIn(s));
    }

    @Test
    void shootingADrifterScattersTheHerd() {
        GameState s = game("RIGEL");
        ChoirCreature drifter = s.choir.herd().drifters().get(0);

        drifter.hitpoints().takeHit(10.0, new CombatRules.Multipliers(1.0, 1.0), drifter.capacity());
        s.choir.update(s, 0.01f);

        assertEquals(Herd.Mood.SCATTERED, s.choir.herd().mood());
    }

    @Test
    void killingADrifterPaysResinAndCostsStandingAndHarm() {
        GameState s = game("RIGEL");
        ChoirCreature drifter = s.choir.herd().drifters().get(0);
        double holdouts = s.story.reputation.of("HOLDOUTS");
        ChoirRules.Cost kill = rules.drifters().kill();

        drifter.hitpoints().restore(0.0, drifter.capacity().hull());
        s.choir.update(s, 0.01f);

        assertEquals(kill.resin(), resin(s));
        assertEquals(holdouts + kill.standing().get("HOLDOUTS"), s.story.reputation.of("HOLDOUTS"), 1e-9);
        assertEquals(kill.harm(), s.wells.choirHarm());
        assertEquals(Herd.Mood.FLEEING, s.choir.herd().mood());
        assertFalse(s.choir.herd().drifters().contains(drifter));
        assertFalse(s.choir.herdComes(s));
    }

    @Test
    void aHurtLeviathanBleedsResinAtACost() {
        GameState s = game("RIGEL");
        raiseLeviathan(s);
        ChoirCreature body = s.choir.leviathan().body;
        ChoirRules.Hurt hurt = rules.leviathans().hurt();
        double holdouts = s.story.reputation.of("HOLDOUTS");

        body.hitpoints().restore(0.0, hurt.damage() * 2);
        s.choir.update(s, 0.01f);

        assertEquals(hurt.cost().resin() * 2, resin(s));
        assertEquals(holdouts + hurt.cost().standing().get("HOLDOUTS") * 2, s.story.reputation.of("HOLDOUTS"), 1e-9);
        assertEquals(hurt.cost().harm() * 2, s.wells.choirHarm());
        assertTrue(s.choir.leviathan().isUp());
    }

    @Test
    void aLeviathanHurtBadlyDivesAndStaysDown() {
        GameState s = game("RIGEL");
        raiseLeviathan(s);
        Leviathan leviathan = s.choir.leviathan();
        double hull = leviathan.body.capacity().hull();

        leviathan.body.hitpoints().restore(0.0, hull * 0.6);
        s.choir.update(s, 0.01f);

        assertEquals(Leviathan.Phase.SINKING, leviathan.phase());
        assertTrue(s.choir.isDived(s));
        ChoirRules.Cycle cycle = rules.leviathans().cycle();
        for (int i = 0; i < 10; i++) s.choir.update(s, (float) (cycle.riseSeconds() + cycle.downSeconds()));
        assertEquals(Leviathan.Phase.DOWN, leviathan.phase());
        assertFalse(s.choir.here(s).contains(leviathan.body));
    }

    @Test
    void aLeviathanRisesAgainWhole() {
        GameState s = game("RIGEL");
        Choir choir = s.choir;
        choir.leviathan = new Leviathan(choir.leviathan.planet, rules.leviathans().body(), Leviathan.Phase.DOWN, 0.0);
        choir.leviathan.body.hitpoints().restore(0.0, 100.0);

        choir.update(s, 0.01f);

        assertEquals(Leviathan.Phase.RISING, choir.leviathan().phase());
        assertEquals(1.0, choir.leviathan().body.hullShare(), 1e-9);
    }

    @Test
    void aSavedChoirComesBack() {
        GameState s = game("RIGEL");
        s.choir.fled(s);

        GameState other = game("VEGA");
        other.choir.restore(s.choir.saved());

        assertEquals(s.choir.saved(), other.choir.saved());
        assertNull(other.choir.herd());
    }
}
