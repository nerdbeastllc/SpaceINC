package spaceinc.directive;

import spaceinc.audio.SoundCue;
import spaceinc.config.DirectiveRules;
import spaceinc.config.WellRules;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.render.RayPick;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;

import org.joml.Vector3f;

import java.util.List;

/**
 * The eldest: after any ending, a leviathan larger than any lies beyond the WR-104 well. It never
 * moves and weapons cannot lock onto it. While the ship stays near, it sings and listens; once it has
 * listened long enough it decides whether the wells stir, and the decision is kept.
 */
public final class Eldest {
    public static final String NAME = "THE ELDEST";
    /** Subjects of ELDEST_DECIDED. */
    public static final String STIR = "STIR";
    public static final String CLOSED = "CLOSED";
    /** Subjects of ELDEST_LISTENING, raised a third and two thirds of the way through its listening. */
    static final List<String> MARKS = List.of("ONE_THIRD", "TWO_THIRDS");

    private final DirectiveRules.Eldest rules;
    private double listened;
    private boolean decided;
    private boolean stir;
    /** Seconds until it is next heard singing; not saved. */
    private double singIn;

    /** What a save keeps: how long it has listened, and what it decided. */
    public record Saved(double listened, boolean decided, boolean stir) {
        public static final Saved NONE = new Saved(0.0, false, false);
    }

    Eldest(DirectiveRules.Eldest rules) {
        this.rules = rules;
    }

    Saved saved() {
        return new Saved(listened, decided, stir);
    }

    void restore(Saved saved) {
        listened = Math.max(0.0, saved.listened());
        decided = saved.decided();
        stir = decided && saved.stir();
        singIn = 0.0;
    }

    public boolean hasDecided() {
        return decided;
    }

    /** True once it has decided that the wells will open again. */
    public boolean wellsStir() {
        return decided && stir;
    }

    /** Share of the listening done, from 0 to 1. */
    public double listenedShare() {
        return Math.min(1.0, listened / rules.listenSeconds());
    }

    /** Where it lies: beyond its well, away from the star. */
    public Vector3f position() {
        Vector3f well = WellRules.get().in(rules.system()).position();
        return new Vector3f(well).normalize().mul((float) rules.out()).add(well);
    }

    public float radius() {
        return rules.radius();
    }

    /** True if it is in the system the ship is in: once an ending has been chosen. */
    public static boolean isHere(GameState s) {
        Directive d = s.directive;
        return d.isSettled() && d.rules.eldest().system().equals(s.currentSystemId);
    }

    /** True if the ship is near enough for it to listen. */
    public boolean isNear(GameState s) {
        return isHere(s) && s.ship.position.distance(position()) <= rules.near();
    }

    /** Every frame here: staying near, it sings, listens (LEDGER reads it as it goes), and in time decides. */
    void update(GameState s, double dt) {
        if (!isNear(s)) return;
        if (listened == 0.0) StoryEvents.raise(s, StoryEvent.ELDEST_NEAR, null);
        sing(s, dt);
        if (decided) return;
        double before = listenedShare();
        listened += dt;
        marks(s, before);
        if (listened >= rules.listenSeconds()) decide(s);
    }

    /** A third and two thirds of the way through, the listening is remarked on. */
    private void marks(GameState s, double before) {
        for (int i = 0; i < MARKS.size(); i++) {
            double mark = (i + 1) / (MARKS.size() + 1.0);
            if (before < mark && listenedShare() >= mark) StoryEvents.raise(s, StoryEvent.ELDEST_LISTENING, MARKS.get(i));
        }
    }

    private void sing(GameState s, double dt) {
        singIn -= dt;
        if (singIn > 0.0) return;
        singIn = rules.singEverySeconds();
        s.combat.fx.cue(SoundCue.CHOIR, position());
    }

    /**
     * The wells stir after Rewrite, or if the Choir was little harmed; otherwise they stay closed. The
     * Archive learns what the wells are, and those who mattered in the ending have a last word.
     */
    void decide(GameState s) {
        decided = true;
        stir = s.directive.ending() == DirectiveRules.Ending.REWRITE || s.wells.choirHarm() <= rules.harmAtMost();
        s.discoveries.archive.unlock(s, stir ? rules.stirEntry() : rules.closedEntry());
        s.setStatus(stir ? "THE ELDEST HAS DECIDED: THE WELLS STIR" : "THE ELDEST HAS DECIDED: THE WELLS STAY CLOSED");
        StoryEvents.raise(s, StoryEvent.ELDEST_DECIDED, stir ? STIR : CLOSED);
        StoryEvents.raise(s, StoryEvent.ELDEST_FAREWELL, s.directive.ending().name());
    }

    /** It as a target to look at, never to shoot; or null if it is not here. */
    public TargetInfo target(GameState s) {
        if (!isHere(s)) return null;
        Vector3f at = position();
        TargetInfo info = new TargetInfo(NAME, "LEVIATHAN · IT DOES NOT MOVE · NOT A TARGET FOR WEAPONS", List.of(), "CHOIR",
            radius(), () -> at);
        info.eldest = true;
        return info;
    }

    /** It, if the ray passes through it; else null. */
    public TargetInfo pick(GameState s, Vector3f rayOrigin, Vector3f rayDir) {
        if (!isHere(s)) return null;
        return RayPick.distanceAlong(position(), radius(), rayOrigin, rayDir) == Float.MAX_VALUE ? null : target(s);
    }
}
