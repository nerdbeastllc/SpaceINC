package spaceinc.choir;

import spaceinc.config.ChoirRules;
import spaceinc.world.StarSystemConfig;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Drifters grazing together in a system's asteroid belt. They drift slowly round their grazing
 * spots, scatter when one is shot and then regroup, and after a kill they flee the system.
 */
public final class Herd {
    public enum Mood { GRAZING, SCATTERED, FLEEING }

    /** How fast the grazing spots turn round the herd's middle, in radians a second. */
    static final float GRAZE_TURN = 0.03f;

    final Vector3f centre;
    final List<ChoirCreature> drifters = new ArrayList<>();
    private final List<Vector3f> spots = new ArrayList<>();
    private Mood mood = Mood.GRAZING;
    private double moodLeft;
    private float turned;

    Herd(Vector3f centre) {
        this.centre = new Vector3f(centre);
    }

    /** A herd of drifters at a place in the belt, which the random numbers choose. */
    static Herd gather(Random random, ChoirRules.Drifters rules) {
        ChoirRules.Herding herding = rules.herding();
        double angle = random.nextDouble() * Math.PI * 2;
        float belt = (float) herding.beltRadius() * StarSystemConfig.distanceScale();
        Herd herd = new Herd(new Vector3f((float) Math.cos(angle) * belt, 0f, (float) Math.sin(angle) * belt));
        int count = herding.fewest() + random.nextInt(herding.most() - herding.fewest() + 1);
        for (int i = 0; i < count; i++) {
            ChoirCreature d = new ChoirCreature(ChoirCreature.Kind.DRIFTER, "DRIFTER-" + (i + 1), rules.body());
            Vector3f spot = new Vector3f(random.nextFloat() - 0.5f, (random.nextFloat() - 0.5f) * 0.2f, random.nextFloat() - 0.5f)
                .mul((float) herding.spread() * 2f);
            herd.spots.add(spot);
            d.position.set(spot).add(herd.centre);
            herd.drifters.add(d);
        }
        return herd;
    }

    public Mood mood() {
        return mood;
    }

    public List<ChoirCreature> drifters() {
        return drifters;
    }

    public Vector3f centre() {
        return centre;
    }

    /** Scatters a grazing herd; a fleeing one keeps fleeing. */
    void scatter(ChoirRules.Motion motion) {
        if (mood == Mood.FLEEING) return;
        mood = Mood.SCATTERED;
        moodLeft = motion.scatterSeconds();
    }

    void flee(ChoirRules.Motion motion) {
        mood = Mood.FLEEING;
        moodLeft = motion.fleeSeconds();
    }

    /** True once a fleeing herd is out of sight, or every drifter is dead. */
    boolean isGone() {
        return drifters.isEmpty() || (mood == Mood.FLEEING && moodLeft <= 0);
    }

    void remove(ChoirCreature drifter) {
        int i = drifters.indexOf(drifter);
        if (i < 0) return;
        drifters.remove(i);
        spots.remove(i);
    }

    void update(ChoirRules.Drifters rules, float dt) {
        moodLeft -= dt;
        if (mood == Mood.SCATTERED && moodLeft <= 0) mood = Mood.GRAZING;
        turned += GRAZE_TURN * dt;
        ChoirRules.Motion motion = rules.motion();
        for (int i = 0; i < drifters.size(); i++) {
            ChoirCreature d = drifters.get(i);
            switch (mood) {
                case GRAZING -> graze(d, spots.get(i), rules, dt);
                case SCATTERED -> away(d, motion.scatterSpeed(), dt);
                case FLEEING -> away(d, motion.fleeSpeed(), dt);
            }
        }
    }

    /** Drifts toward its grazing spot, slowly once there and faster while regrouping. */
    private void graze(ChoirCreature d, Vector3f spot, ChoirRules.Drifters rules, float dt) {
        Vector3f target = new Vector3f(spot).rotateY(turned).add(centre);
        boolean far = d.position.distance(target) > rules.herding().spread();
        d.steer(target, far ? rules.motion().scatterSpeed() * 0.5 : rules.motion().grazeSpeed(), dt);
    }

    /** Swims straight away from the herd's middle. */
    private void away(ChoirCreature d, double speed, float dt) {
        Vector3f out = new Vector3f(d.position).sub(centre);
        if (out.lengthSquared() < 1e-6f) out.set(1f, 0f, 0f);
        d.steer(out.normalize(1000f).add(d.position), speed, dt);
    }
}
