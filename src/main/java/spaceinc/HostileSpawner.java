package spaceinc;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Brings hostiles into the current system, out of sight of what they are coming for, and
 * clear of every body.
 */
final class HostileSpawner {
    /** Km from what they come for at which hostiles appear. */
    static final float ARRIVAL_DISTANCE = 160f;
    /** Km between ships in a squad as they arrive. */
    static final float SPREAD = 8f;
    static final String SKIFF = "SKIFF";
    static final String RAIDER = "RAIDER";

    private HostileSpawner() {}

    /** The tier of the current system. */
    static int tier(GameState s) {
        return CombatRules.get().tierOf(s.galaxyMap.findById(s.currentSystemId));
    }

    /** The hulls of a squad for a tier: skiffs, some of them swapped for raiders. */
    static List<String> squad(HostileRules rules, HostileRules.AiProfile profile, Random random) {
        HostileRules.Squad size = profile.squad();
        int count = size.min() + random.nextInt(size.max() - size.min() + 1);
        boolean raidersFlown = rules.hulls().containsKey(RAIDER);
        int raiders = raidersFlown ? Math.min(size.raiders(), random.nextInt(count + 1)) : 0;
        List<String> hulls = new ArrayList<>();
        for (int i = 0; i < count; i++) hulls.add(i < raiders ? RAIDER : SKIFF);
        return hulls;
    }

    /** Brings in ships of these hulls near a point. @return those that came */
    static List<Hostile> arrive(GameState s, List<String> hulls, Hostile.Mode mode, Vector3f near) {
        HostileRules rules = HostileRules.get();
        HostileRules.AiProfile profile = rules.profile(tier(s));
        Vector3f centre = arrivalPoint(s, near);
        List<Hostile> came = new ArrayList<>();
        for (int i = 0; i < hulls.size(); i++) {
            Vector3f at = new Vector3f(centre).add((i % 3 - 1) * SPREAD, 0f, (i / 3) * SPREAD);
            BodyClearance.pushOut(s.starSystem, at, 2f);
            Hostile h = s.combat.hostiles.spawn(rules.hull(hulls.get(i)), profile, mode, at);
            if (h != null) came.add(h);
        }
        return came;
    }

    /** A point the arrival distance from where they are headed, in a random direction on the plane. */
    static Vector3f arrivalPoint(GameState s, Vector3f near) {
        double angle = s.combat.random.nextDouble() * Math.PI * 2.0;
        Vector3f at = new Vector3f(near).add((float) Math.cos(angle) * ARRIVAL_DISTANCE, 0f,
            (float) Math.sin(angle) * ARRIVAL_DISTANCE);
        BodyClearance.pushOut(s.starSystem, at, 2f);
        return at;
    }
}
