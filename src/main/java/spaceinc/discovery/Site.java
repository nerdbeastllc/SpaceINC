package spaceinc.discovery;

import spaceinc.config.DiscoveryRules;
import spaceinc.game.TargetInfo;
import spaceinc.items.MineralRegistry;
import spaceinc.world.Bodies;
import spaceinc.world.StarSystem;
import spaceinc.world.StarSystemConfig;

import org.joml.Vector3f;

import java.util.List;
import java.util.Locale;
import java.util.Random;

/** A hand-placed point of interest, and how far the player has got with it. */
public final class Site {
    /** Hidden until its system is entered, then a signal until scanned, then found, then salvaged. */
    public enum State { HIDDEN, SIGNAL, FOUND, SALVAGED }

    /** What a save keeps of a site. */
    public record Saved(State state, int stripLeft) {}

    /** The ore Halcyon salvage is, for mining drones. */
    static final String SALVAGE_ORE = "HALCYON_SALVAGE";
    /** The orbit a site uses in a system with no planets, before the distance scale. */
    static final float BARE_ORBIT = 100f;
    static final String SIGNAL_NAME = "UNIDENTIFIED SIGNAL ";
    /** How far out from a body's centre a surface site sits, in body radii. */
    static final float SURFACE = 1.15f;

    public final DiscoveryRules.Site def;
    State state;
    int stripLeft;

    Site(DiscoveryRules.Site def) {
        this.def = def;
        this.state = def.hidden() ? State.HIDDEN : State.FOUND;
        this.stripLeft = def.strip();
    }

    public State state() {
        return state;
    }

    public int stripLeft() {
        return stripLeft;
    }

    public boolean isSignal() {
        return state == State.SIGNAL;
    }

    /** True once it has been identified: found or salvaged. */
    public boolean isKnown() {
        return state == State.FOUND || state == State.SALVAGED;
    }

    /** True if the ship can salvage it now. */
    public boolean canSalvage() {
        return state == State.FOUND && def.kind().salvageable();
    }

    Saved saved() {
        return new Saved(state, stripLeft);
    }

    void restore(Saved saved) {
        state = saved.state();
        stripLeft = Math.max(0, Math.min(saved.stripLeft(), def.strip()));
    }

    /** One unit of Halcyon salvage for a drone, or false when none is left. */
    public boolean takeUnit() {
        if (stripLeft <= 0) return false;
        stripLeft--;
        return true;
    }

    /** Where it lies in its system. */
    public Vector3f position(StarSystem sys) {
        if (def.body() != null) return onBody(sys);
        DiscoveryRules.Place p = def.place();
        float r = orbit(sys, p.planet()) * (float) p.out();
        double a = Math.toRadians(p.angle());
        return new Vector3f((float) Math.cos(a) * r, 0f, (float) Math.sin(a) * r);
    }

    /** On a body's surface, on the side away from the star, so it moves with the body. */
    private Vector3f onBody(StarSystem sys) {
        Bodies.Body body = Bodies.find(sys, def.body());
        if (body == null) return new Vector3f();
        Vector3f centre = body.position();
        Vector3f out = new Vector3f(centre.x, 0f, centre.z);
        if (out.lengthSquared() < 1e-6f) out.set(1f, 0f, 0f);
        return out.normalize().mul(body.radius() * SURFACE).add(centre);
    }

    private static float orbit(StarSystem sys, int planet) {
        if (sys.planets.isEmpty()) return BARE_ORBIT * StarSystemConfig.distanceScale();
        return sys.planets.get(Math.min(planet, sys.planets.size()) - 1).orbitRadius;
    }

    /** The centre of the sphere a signal shows as: near the site, but not on it. */
    public Vector3f signalCentre(StarSystem sys, double offset) {
        Random r = new Random(def.id().hashCode());
        Vector3f dir = new Vector3f(r.nextFloat() - 0.5f, (r.nextFloat() - 0.5f) * 0.4f, r.nextFloat() - 0.5f);
        if (dir.lengthSquared() < 1e-6f) dir.set(1f, 0f, 0f);
        dir.normalize().mul((float) offset * (0.5f + 0.5f * r.nextFloat()));
        return position(sys).add(dir);
    }

    /** The name the player sees: the site's own once found, else an unidentified signal. */
    public String displayName() {
        if (isKnown()) return def.name();
        return SIGNAL_NAME + Integer.toHexString(Math.abs(def.id().hashCode()) % 0xFFF).toUpperCase(Locale.ROOT);
    }

    /** Its size, for picking and approaching. */
    public float radius() {
        return switch (def.kind()) {
            case WRECK -> 2.4f;
            case DEAD_STATION -> 3.2f;
            case DATA_CACHE -> 1.2f;
            case ANOMALY -> 4.0f;
        };
    }

    /** Halcyon salvage for drones, while any is left and the site is known. */
    public List<MineralRegistry.OreDeposit> deposits(int purity) {
        if (!isKnown() || stripLeft <= 0) return List.of();
        return List.of(new MineralRegistry.OreDeposit(MineralRegistry.requireOre(SALVAGE_ORE), 100, purity));
    }

    /** What the target card shows. */
    public TargetInfo toTarget(StarSystem sys, DiscoveryRules rules) {
        if (!isKnown()) {
            double offset = rules.signal().offset();
            TargetInfo info = new TargetInfo(displayName(), "UNIDENTIFIED SIGNAL", List.of(), "UNKNOWN", 2f,
                () -> signalCentre(sys, offset));
            info.site = this;
            return info;
        }
        String category = def.kind().label() + (state == State.SALVAGED ? " · SALVAGED" : "");
        TargetInfo info = new TargetInfo(def.name(), category, deposits(rules.stripPurity()), "DERELICT", radius(), () -> position(sys));
        info.site = this;
        if (!info.deposits.isEmpty()) info.takeUnit = this::takeUnit;
        return info;
    }
}
