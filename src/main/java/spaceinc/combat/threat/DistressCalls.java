package spaceinc.combat.threat;

import spaceinc.audio.CombatSounds;
import spaceinc.config.CombatRules;
import spaceinc.config.DefenceRules;
import spaceinc.config.HostileRules;
import spaceinc.game.GameState;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.structures.PlayerStructure;

import java.util.ArrayList;
import java.util.List;

/**
 * Raids on structures in other systems. Once first contact is made, every so often one of
 * the systems the player has working structures in calls for help. Arriving in time turns
 * the call into a raid announced in the usual way; otherwise the fight is settled on paper:
 * the system's weapon batteries against the raid, for at most the configured time. Losses
 * are those of a raid fought in person: structures go offline and lose a share of their
 * storage, and none is ever destroyed.
 */
final class DistressCalls {
    private DistressCalls() {}

    /** Runs the call under way, or makes a new one when it is time. */
    static void update(GameState s, double dt) {
        DefenceRules.Distress rules = DefenceRules.get().distress();
        ThreatDirector threat = s.combat.threat;
        if (!rules.isOn()) return;
        if (threat.distress != null) {
            countDown(s, dt);
            return;
        }
        double now = s.playClock.seconds();
        if (!threat.firstContactDone) return;
        boolean due = threat.nextDistressAt > 0.0 && now >= threat.nextDistressAt;
        if (threat.nextDistressAt <= 0.0 || due) threat.nextDistressAt = now + rules.everyMinutes() * 60.0;
        if (due) call(s);
    }

    private static void countDown(GameState s, double dt) {
        DistressCall call = s.combat.threat.distress;
        call.secondsLeft -= dt;
        if (call.secondsLeft > 0.0) return;
        s.combat.threat.distress = null;
        s.setStatus(settle(s, call));
    }

    /** Calls for help from a system with working structures, if there is one. @return the call, or null */
    static DistressCall call(GameState s) {
        List<String> systems = systemsAtRisk(s);
        if (systems.isEmpty()) return null;
        String systemId = systems.get(s.combat.random.nextInt(systems.size()));
        HostileRules.Faction faction = raider(s, systemId);
        if (faction == null) return null;
        double seconds = DefenceRules.get().distress().answerMinutes() * 60.0;
        DistressCall call = new DistressCall(systemId, faction.key(), EncounterBudget.budget(s, systemId), seconds);
        s.combat.threat.distress = call;
        s.setStatus(call.text(s) + " BY THE " + faction.name() + ". GET THERE IN TIME");
        StoryEvents.raise(s, StoryEvent.DISTRESS_CALL, faction.key());
        CombatSounds.alarm(s);
        return call;
    }

    /** The other systems with working structures, not left alone after a tow. */
    static List<String> systemsAtRisk(GameState s) {
        double now = s.playClock.seconds();
        List<String> systems = new ArrayList<>();
        for (PlayerStructure ps : s.playerStructures) {
            String id = ps.systemId;
            boolean elsewhere = !id.equals(s.currentSystemId) && !systems.contains(id);
            if (elsewhere && ps.isWorking() && s.combat.threat.graceUntil.getOrDefault(id, 0.0) <= now) systems.add(id);
        }
        return systems;
    }

    /** One of the factions of the system's tier not paid off there, at random; null if none. */
    static HostileRules.Faction raider(GameState s, String systemId) {
        List<HostileRules.Faction> factions = HostileRules.get().factionsIn(tierOf(s, systemId)).stream()
            .filter(f -> !s.combat.threat.isPaidOff(systemId, f.key(), s.playClock.seconds())).toList();
        return factions.isEmpty() ? null : factions.get(s.combat.random.nextInt(factions.size()));
    }

    static int tierOf(GameState s, String systemId) {
        return CombatRules.get().tierOf(s.galaxyMap.findById(systemId));
    }

    /** The player arrived where help was called: the raid is announced, coming soon. @return true if so */
    static boolean answer(GameState s) {
        DistressCall call = s.combat.threat.distress;
        if (call == null || !call.systemId.equals(s.currentSystemId)) return false;
        s.combat.threat.distress = null;
        double warning = DefenceRules.get().distress().warningSeconds();
        s.combat.threat.pending.put(call.systemId,
            new PendingRaid(warning, call.budget, ThreatEvents.raidAngle(s), call.faction));
        return true;
    }

    /** The fight without the player. @return what happened, for the status line */
    static String settle(GameState s, DistressCall call) {
        PaperFight fight = PaperFight.of(s, call);
        String place = DistressCall.systemName(s, call.systemId);
        String raider = HostileRules.get().faction(call.faction).name();
        if (fight.held()) {
            s.combat.heat.cool(s, call.systemId, fight.heatDrop());
            StoryEvents.raise(s, StoryEvent.DISTRESS_HELD, call.faction);
            return "DISTRESS: " + place + " DEFENCES HELD AGAINST THE " + raider;
        }
        PaperFight.Losses losses = fight.inflict(s);
        return String.format("DISTRESS: %s RAIDED BY THE %s. %d STRUCTURES OFFLINE, %d ITEMS LOST",
            place, raider, losses.offline(), losses.items());
    }
}
