package spaceinc.ui;

import spaceinc.combat.CombatTarget;
import spaceinc.combat.threat.FrontierEvents;
import spaceinc.combat.weapons.ShipWeapons;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.ship.Autopilot;
import spaceinc.ship.RepairKits;

import static org.lwjgl.glfw.GLFW.GLFW_KEY_F9;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_G;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_K;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_O;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_P;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_R;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_T;

/**
 * The fighting keys: T locks onto the nearest target, G holds or frees the weapons, O
 * orbits the target at the shortest weapon's range and K keeps still at the longest's.
 * R uses a hull repair kit from the cargo, and P pays a tribute that is demanded.
 * F9 is for testing: it brings a raid of the current system's tier at once.
 */
public final class CombatKeys {
    /** The ship holds a little inside a weapon's range, so that drift does not take it out. */
    static final float RANGE_SHARE = 0.9f;
    /** The distance held from a target with no weapon fitted. */
    static final float UNARMED_RANGE = 30f;

    private CombatKeys() {}

    /** @return true if the key was a fighting key */
    public static boolean press(GameState s, int key) {
        switch (key) {
            case GLFW_KEY_T -> lockNearest(s);
            case GLFW_KEY_G -> toggleWeapons(s);
            case GLFW_KEY_O -> holdRange(s, Autopilot.RangeMode.ORBIT);
            case GLFW_KEY_K -> holdRange(s, Autopilot.RangeMode.KEEP_AT_RANGE);
            case GLFW_KEY_R -> RepairKits.use(s);
            case GLFW_KEY_P -> FrontierEvents.pay(s);
            case GLFW_KEY_F9 -> s.combat.threat.raid(s);
            default -> {
                return false;
            }
        }
        return true;
    }

    /**
     * Selects something picked from the world or the object list; something to shoot at is locked onto
     * too. The Choir is only selected at first: picking it again locks on.
     */
    public static void select(GameState s, TargetInfo picked) {
        if (picked.combatTarget != null && !needsSecondPick(s, picked.combatTarget)) {
            lockOn(s, picked.combatTarget);
            return;
        }
        if (picked.combatTarget != null) {
            s.selectedTarget = picked;
            s.setStatus(picked.name + ": NOT HOSTILE. PICK AGAIN TO LOCK ON");
            return;
        }
        s.selectedTarget = picked;
        s.setStatus("TARGET LOCKED: " + picked.name);
    }

    /** True for a drifter or leviathan that is not selected yet: a first pick only selects it. */
    static boolean needsSecondPick(GameState s, CombatTarget target) {
        if (!target.isChoir()) return false;
        return s.selectedTarget == null || s.selectedTarget.combatTarget != target;
    }

    /** Locks onto a target and selects it, so its card shows. */
    public static void lockOn(GameState s, CombatTarget target) {
        s.combat.lock.lock(target);
        s.selectedTarget = TargetInfo.forCombatTarget(target);
        s.setStatus("LOCKING ON: " + target.name());
    }

    private static void lockNearest(GameState s) {
        CombatTarget nearest = s.combat.nearestTarget(s);
        if (nearest == null) s.setStatus("NO TARGETS IN THIS SYSTEM");
        else lockOn(s, nearest);
    }

    private static void toggleWeapons(GameState s) {
        s.combat.weaponsFree = !s.combat.weaponsFree;
        s.setStatus(s.combat.weaponsFree ? "WEAPONS FREE" : "WEAPONS HOLD");
    }

    private static void holdRange(GameState s, Autopilot.RangeMode mode) {
        CombatTarget target = s.combat.lock.target();
        if (target == null) {
            s.setStatus("LOCK A TARGET FIRST");
            return;
        }
        float distance = rangeFor(s.combat.weapons, mode);
        s.ship.autopilot.engageAtRange(TargetInfo.forCombatTarget(target), distance, mode);
        String doing = mode == Autopilot.RangeMode.ORBIT ? "ORBITING " : "KEEPING AT RANGE OF ";
        s.setStatus(String.format("%s%s AT %.0f KM", doing, target.name(), distance));
    }

    /** The distance to hold: inside the shortest weapon's reach to orbit, the longest's to keep still. */
    static float rangeFor(ShipWeapons weapons, Autopilot.RangeMode mode) {
        var ranges = weapons.fitted().stream().mapToDouble(m -> m.weapon.range());
        var reach = mode == Autopilot.RangeMode.ORBIT ? ranges.min() : ranges.max();
        return reach.isPresent() ? (float) reach.getAsDouble() * RANGE_SHARE : UNARMED_RANGE;
    }
}
