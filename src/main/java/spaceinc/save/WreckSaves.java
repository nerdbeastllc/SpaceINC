package spaceinc.save;

import spaceinc.combat.Wreck;
import spaceinc.combat.WreckField;
import spaceinc.game.PlayClock;

import org.joml.Vector3f;
import spaceinc.proto.CombatState;
import spaceinc.proto.WreckState;

/**
 * Turns the fight's lasting state, the play clock and the wrecks, to and from a save.
 * Missiles in flight and the lock are not kept.
 */
final class WreckSaves {
    private WreckSaves() {}

    static CombatState.Builder toProto(WreckField wrecks, PlayClock clock) {
        CombatState.Builder combat = CombatState.newBuilder()
            .setPlaySeconds(clock.seconds())
            .setNextWreckId(wrecks.nextId());
        for (Wreck w : wrecks.all()) combat.addWrecks(toProto(w));
        return combat;
    }

    static WreckState toProto(Wreck w) {
        return WreckState.newBuilder()
            .setId(w.id)
            .setSystemId(w.systemId)
            .setWhat(w.what())
            .setX(w.position.x).setY(w.position.y).setZ(w.position.z)
            .setSalvage(w.salvage())
            .setExpiresAt(w.expiresAt)
            .build();
    }

    static Wreck fromProto(WreckState p) {
        Wreck.Site site = new Wreck.Site(p.getSystemId(), new Vector3f(p.getX(), p.getY(), p.getZ()), p.getWhat());
        return new Wreck(p.getId(), site, p.getSalvage(), p.getExpiresAt());
    }

    static void read(CombatState combat, SaveManager.LoadedState into) {
        for (WreckState w : combat.getWrecksList()) into.wrecks.add(fromProto(w));
        into.nextWreckId = Math.max(1, combat.getNextWreckId());
    }
}
