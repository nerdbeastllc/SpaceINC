package spaceinc.save;

import spaceinc.combat.CombatWorld;
import spaceinc.combat.allies.EscortHire;
import spaceinc.proto.EscortHireState;
import spaceinc.proto.ThreatState;

/**
 * The allies a save keeps: only a running escort hire. Patrols, militia and convoys in flight are
 * not saved; an ESCORT contract's convoy sets out again once the ship is back at its start.
 */
final class AllySaves {
    private AllySaves() {}

    static void addEscorts(ThreatState.Builder b, CombatWorld world) {
        EscortHire.Saved hire = world.allies.escorts.saved();
        if (hire.faction() == null) return;
        b.setEscortHire(EscortHireState.newBuilder().setFaction(hire.faction()).setUntil(hire.until()).setAlive(hire.alive()));
    }

    static void restoreEscorts(ThreatState saved, CombatWorld into) {
        if (!saved.hasEscortHire()) {
            into.allies.escorts.restore(EscortHire.Saved.NONE);
            return;
        }
        EscortHireState hire = saved.getEscortHire();
        into.allies.escorts.restore(new EscortHire.Saved(hire.getFaction(), hire.getUntil(), hire.getAlive()));
    }
}
