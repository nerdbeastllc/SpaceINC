package spaceinc.ui;

import spaceinc.combat.CombatTarget;
import spaceinc.combat.Wreck;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.render.RayPick;

import org.joml.Vector3f;

/**
 * Clicking on things in a fight: targets to shoot, and wrecks to salvage.
 */
final class CombatPicking {
    private CombatPicking() {}

    /** The nearest target or wreck the click's ray passes through, or null. */
    static TargetInfo pick(GameState s, Vector3f rayOrigin, Vector3f rayDir) {
        CombatTarget bestTarget = null;
        float bestT = Float.MAX_VALUE;
        for (CombatTarget t : s.combat.targets(s)) {
            float along = RayPick.distanceAlong(t.position(), t.radius(), rayOrigin, rayDir);
            if (along < bestT) {
                bestT = along;
                bestTarget = t;
            }
        }
        Wreck wreck = s.combat.wrecks.pick(s.currentSystemId, rayOrigin, rayDir);
        boolean wreckCloser = wreck != null
            && RayPick.distanceAlong(wreck.position, Wreck.RADIUS, rayOrigin, rayDir) < bestT;
        if (wreckCloser) return wreck.toTarget();
        return bestTarget == null ? null : TargetInfo.forCombatTarget(bestTarget);
    }
}
