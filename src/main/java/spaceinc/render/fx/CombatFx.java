package spaceinc.render.fx;

import spaceinc.audio.SoundCue;
import spaceinc.combat.weapons.DamageType;
import spaceinc.combat.weapons.WeaponSpec;

import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The flashes of a fight: shots streaking to their target, sparks where they land, smoke
 * behind missiles and the burst when something is destroyed. They only live a moment, so
 * they are not saved.
 */
public final class CombatFx {
    /** At most this many sparks and puffs at once; the oldest give way. */
    static final int MAX_MOTES = 1500;

    /** A shot's line from muzzle to where it landed, fading out. */
    static final class Streak {
        final Vector3f from;
        final Vector3f to;
        final ShotLook look;
        float age;

        Streak(Vector3f from, Vector3f to, ShotLook look) {
            this.from = new Vector3f(from);
            this.to = new Vector3f(to);
            this.look = look;
        }

        float fade() {
            return Math.max(0f, 1f - age / look.life());
        }
    }

    /** How a mote is drawn: its color and shape, its size and seconds it lasts. */
    record MoteLook(Vector4f color, FxBatch.Shape shape, float size, float life) {}

    /** A spark, puff of smoke or bit of debris drifting and fading. */
    static final class Mote {
        final Vector3f position;
        final Vector3f velocity;
        final MoteLook look;
        /** Fixed at birth; gives each mote its own shape and spin. */
        final float seed;
        float age;

        Mote(Vector3f position, Vector3f velocity, MoteLook look, float seed) {
            this.position = new Vector3f(position);
            this.velocity = velocity;
            this.look = look;
            this.seed = seed;
        }

        float progress() {
            return Math.min(1f, age / look.life());
        }
    }

    /** How a weapon's shot looks: its color, width and how long it lingers. */
    public record ShotLook(Vector4f color, float width, float life) {
        static final ShotLook PULSE = new ShotLook(new Vector4f(3.2f, 0.6f, 0.7f, 1f), 0.16f, 0.14f);
        static final ShotLook BEAM = new ShotLook(new Vector4f(3.0f, 1.6f, 0.4f, 1f), 0.24f, 0.45f);
        static final ShotLook TRACER = new ShotLook(new Vector4f(3.0f, 2.4f, 0.9f, 1f), 0.07f, 0.07f);
        public static final ShotLook RAIL = new ShotLook(new Vector4f(1.6f, 2.6f, 3.6f, 1f), 0.12f, 0.3f);
        /** A repair drone's mending beam: a soft green thread. */
        static final ShotLook REPAIR = new ShotLook(new Vector4f(0.5f, 2.8f, 1.2f, 0.8f), 0.1f, 0.35f);

        /** The red every hostile's shots glow, whatever the weapon. */
        static final Vector4f HOSTILE_RED = new Vector4f(3.6f, 0.28f, 0.2f, 1f);

        /** Fast-tracking weapons are the pulse laser and the autocannon; slow ones the beam and railgun. */
        public static ShotLook of(WeaponSpec weapon) {
            boolean quick = weapon.tracking() >= 0.7;
            if (weapon.type() == DamageType.ENERGY) return quick ? PULSE : BEAM;
            return quick ? TRACER : RAIL;
        }

        /** A hostile's shot: shaped like the weapon's own, but red. */
        public static ShotLook hostile(WeaponSpec weapon) {
            ShotLook look = of(weapon);
            return new ShotLook(HOSTILE_RED, look.width(), look.life());
        }
    }

    private static final Vector4f SHIELD_SPARK = new Vector4f(0.8f, 1.8f, 3.2f, 1f);
    private static final Vector4f HULL_SPARK = new Vector4f(3.2f, 1.6f, 0.4f, 1f);
    private static final Vector4f FIRE = new Vector4f(3.4f, 1.5f, 0.3f, 1f);
    private static final Vector4f SMOKE = new Vector4f(0.32f, 0.3f, 0.3f, 0.7f);
    private static final Vector4f FLASH = new Vector4f(4f, 3.2f, 2f, 1f);
    private static final Vector4f DEBRIS = new Vector4f(0.5f, 0.45f, 0.42f, 1f);
    /** A hostile's engine trail: a red glow fading behind it. */
    static final MoteLook DRONE_TRAIL = new MoteLook(new Vector4f(0.5f, 1.6f, 2.8f, 1f), FxBatch.Shape.GLOW, 0.26f, 0.45f);
    static final MoteLook HOSTILE_TRAIL = new MoteLook(new Vector4f(2.8f, 0.22f, 0.14f, 1f), FxBatch.Shape.GLOW, 0.32f, 0.55f);

    /** A sound to play, and where it comes from. */
    public record Cue(SoundCue sound, Vector3f at) {}

    /** The most sounds kept waiting; with no one playing them, as in tests, the rest are dropped. */
    static final int MAX_CUES = 64;

    private final List<Streak> streaks = new ArrayList<>();
    private final List<Cue> cues = new ArrayList<>();
    private final List<Mote> motes = new ArrayList<>();
    private final Random random;

    public CombatFx(Random random) {
        this.random = random;
    }

    public List<Streak> streaks() {
        return streaks;
    }

    List<Mote> motes() {
        return motes;
    }

    public boolean isEmpty() {
        return streaks.isEmpty() && motes.isEmpty();
    }

    public void clear() {
        streaks.clear();
        motes.clear();
        cues.clear();
    }

    /** Asks for a sound from this point. */
    public void cue(SoundCue sound, Vector3f at) {
        if (cues.size() < MAX_CUES) cues.add(new Cue(sound, new Vector3f(at)));
    }

    /** The sounds asked for since the last call, which are then forgotten. */
    public List<Cue> takeCues() {
        List<Cue> taken = List.copyOf(cues);
        cues.clear();
        return taken;
    }

    /** A shot from an instant-hit weapon, landing on the target or flying past it. */
    public void shot(WeaponSpec weapon, Vector3f from, Vector3f to, boolean onShield) {
        shot(ShotLook.of(weapon), weapon, from, to, onShield);
    }

    /** A hostile's shot, in red, landing on its prey. */
    public void hostileShot(WeaponSpec weapon, Vector3f from, Vector3f to, boolean onShield) {
        shot(ShotLook.hostile(weapon), weapon, from, to, onShield);
    }

    private void shot(ShotLook look, WeaponSpec weapon, Vector3f from, Vector3f to, boolean onShield) {
        streaks.add(new Streak(from, to, look));
        burst(from, 1, look.color(), 0.12f);
        cue(SoundCue.ofWeapon(weapon), from);
        impact(to, onShield);
    }

    /** A shot that missed: its line ends beside the target, with nothing to show where it went. */
    public void miss(WeaponSpec weapon, Vector3f from, Vector3f to) {
        miss(ShotLook.of(weapon), weapon, from, to);
    }

    /** A hostile's shot that missed, in red. */
    public void hostileMiss(WeaponSpec weapon, Vector3f from, Vector3f to) {
        miss(ShotLook.hostile(weapon), weapon, from, to);
    }

    private void miss(ShotLook look, WeaponSpec weapon, Vector3f from, Vector3f to) {
        streaks.add(new Streak(from, to, look));
        cue(SoundCue.ofWeapon(weapon), from);
    }

    /** A puff of a hostile's red engine trail, left where its engines are. */
    /** A repair drone's beam to what it mends, for a moment. */
    public void repairBeam(Vector3f from, Vector3f to) {
        streaks.add(new Streak(from, to, ShotLook.REPAIR));
    }

    /** The blue glow a drone under warp leaves behind it. */
    public void droneTrail(Vector3f at) {
        add(new Mote(at, new Vector3f(), DRONE_TRAIL, random.nextFloat()));
    }

    public void hostileTrail(Vector3f at) {
        add(new Mote(at, new Vector3f(), HOSTILE_TRAIL, random.nextFloat()));
    }

    /** Sparks where a hit lands: blue on a shield, orange on a hull. */
    public void impact(Vector3f at, boolean onShield) {
        burst(at, 6, onShield ? SHIELD_SPARK : HULL_SPARK, 0.14f);
        cue(onShield ? SoundCue.SHIELD_HIT : SoundCue.HULL_HIT, at);
    }

    /** A missile or torpedo shot down by point defence: a small white burst. */
    public void intercept(Vector3f at) {
        burst(at, 10, FLASH, 0.1f);
        cue(SoundCue.INTERCEPT, at);
    }

    /** A guided projectile's launch flash. */
    public void launch(Vector3f at) {
        burst(at, 3, FIRE, 0.14f);
        cue(SoundCue.MISSILE, at);
    }

    /** A puff of smoke left behind a missile in flight. */
    public void trail(Vector3f at) {
        Vector3f drift = randomDirection().mul(0.3f);
        add(new Mote(at, drift, new MoteLook(SMOKE, FxBatch.Shape.SMOKE, 0.18f, 0.9f), random.nextFloat()));
    }

    /** Something destroyed: a flash, a ball of fire, smoke and flying debris. */
    public void explosion(Vector3f at, float size) {
        cue(SoundCue.EXPLOSION, at);
        add(new Mote(at, new Vector3f(), new MoteLook(FLASH, FxBatch.Shape.GLOW, size * 1.6f, 0.35f), 0f));
        burst(at, 40, FIRE, size * 0.18f);
        for (int i = 0; i < 14; i++) {
            Vector3f out = randomDirection().mul(size * (0.4f + random.nextFloat()));
            float life = 2.2f + random.nextFloat();
            add(new Mote(at, out, new MoteLook(SMOKE, FxBatch.Shape.SMOKE, size * 0.35f, life), random.nextFloat()));
        }
        for (int i = 0; i < 16; i++) {
            Vector3f out = randomDirection().mul(size * (1.5f + 2f * random.nextFloat()));
            float chunk = 0.08f + 0.1f * random.nextFloat();
            add(new Mote(at, out, new MoteLook(DEBRIS, FxBatch.Shape.ROCK, chunk, 3f), random.nextFloat()));
        }
    }

    private void burst(Vector3f at, int count, Vector4f color, float size) {
        for (int i = 0; i < count; i++) {
            Vector3f out = randomDirection().mul(2f + 6f * random.nextFloat());
            float life = 0.25f + 0.35f * random.nextFloat();
            add(new Mote(at, out, new MoteLook(color, FxBatch.Shape.GLOW, size, life), random.nextFloat()));
        }
    }

    private Vector3f randomDirection() {
        Vector3f v = new Vector3f(random.nextFloat() - 0.5f, random.nextFloat() - 0.5f, random.nextFloat() - 0.5f);
        return v.lengthSquared() < 1e-6f ? v.set(0f, 1f, 0f) : v.normalize();
    }

    private void add(Mote mote) {
        if (motes.size() >= MAX_MOTES) motes.removeFirst();
        motes.add(mote);
    }

    /** Ages everything, slowing what drifts, and drops what has faded. */
    public void update(float dt) {
        for (Streak s : streaks) s.age += dt;
        streaks.removeIf(s -> s.age >= s.look.life());
        float drag = Math.max(0f, 1f - 1.5f * dt);
        for (Mote m : motes) {
            m.age += dt;
            m.position.fma(dt, m.velocity);
            m.velocity.mul(drag);
        }
        motes.removeIf(m -> m.age >= m.look.life());
    }
}
