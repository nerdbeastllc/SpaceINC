package spaceinc.combat.hostiles;

import spaceinc.combat.defence.StructureDamage;
import spaceinc.game.GameState;
import spaceinc.structures.PlayerStructure;

import org.joml.Vector3f;

/**
 * One of the player's finished structures as raiders see it. It is hunted while it works;
 * once knocked out it is left alone until it is mended.
 */
public record StructurePrey(PlayerStructure structure) implements Prey {
    /** Structures are big and slow, so every weapon tracks them well. */
    static final float SIGNATURE = 5.0f;
    private static final Vector3f STILL = new Vector3f();

    @Override public String name() { return structure.type.displayName; }
    @Override public Vector3f position() { return structure.position; }
    @Override public Vector3f velocity() { return STILL; }
    @Override public float signature() { return SIGNATURE; }
    @Override public float radius() { return structure.type.radius; }
    @Override public double healthFraction() { return ShipPrey.fraction(structure.hitpoints, structure.capacity()); }

    @Override
    public boolean isGone(GameState s) {
        return !s.playerStructures.contains(structure) || !structure.systemId.equals(s.currentSystemId)
            || !structure.isWorking();
    }

    @Override
    public boolean takeHit(GameState s, Hostile by, Strike strike) {
        if (s.combat.alert.report(name())) s.setStatus(s.combat.alert.message());
        return StructureDamage.takeHit(s, structure, by, strike);
    }
}
