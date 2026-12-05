package spaceinc.wells;

import spaceinc.config.WellRules;
import spaceinc.drones.Drone;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The wells the company knows of, the well-glass fields beside them, and the choir harm tally. A
 * well is known once the ship has been in its system; every field regrows, wherever the ship is.
 */
public final class Wells {
    public final WellRules rules;
    private final Set<String> known = new LinkedHashSet<>();
    private final Map<String, GlassField> fields = new LinkedHashMap<>();
    /** Harm done to the Choir, kept for the endings in phase 9. */
    private int choirHarm;

    /** What a save keeps. */
    public record Saved(List<String> known, int choirHarm, Map<String, GlassField.Saved> fields) {
        public static final Saved NONE = new Saved(List.of(), 0, Map.of());
    }

    public Wells() {
        this(WellRules.get());
    }

    public Wells(WellRules rules) {
        this.rules = rules;
        int living = rules.glass().units().get(WellRules.Kind.LIVING);
        for (WellRules.Well w : rules.wells()) fields.put(w.system(), new GlassField(rules.glass().units().get(w.kind()), living));
    }

    public Saved saved() {
        Map<String, GlassField.Saved> byWell = new LinkedHashMap<>();
        fields.forEach((system, field) -> byWell.put(system, field.saved()));
        return new Saved(List.copyOf(known), choirHarm, Map.copyOf(byWell));
    }

    public void restore(Saved saved) {
        known.clear();
        saved.known().stream().filter(id -> rules.in(id) != null).forEach(known::add);
        choirHarm = Math.max(0, saved.choirHarm());
        fields.forEach((system, field) -> {
            GlassField.Saved f = saved.fields().get(system);
            field.restore(f == null ? new GlassField.Saved(field.most(), 0.0) : f);
        });
    }

    /** True once the ship has been in the well's system. */
    public boolean isKnown(String systemId) {
        return known.contains(systemId);
    }

    /** The wells known, in the order they were found. */
    public List<WellRules.Well> known() {
        List<WellRules.Well> list = new ArrayList<>();
        for (String id : known) list.add(rules.in(id));
        return list;
    }

    public int choirHarm() {
        return choirHarm;
    }

    public void harm(int by) {
        choirHarm += by;
    }

    /** The well-glass field at a system's well, or null if it has no well. */
    public GlassField field(String systemId) {
        return fields.get(systemId);
    }

    /** The middle of a well's glass field. */
    public Vector3f fieldCentre(WellRules.Well well) {
        return WellTargets.fieldCentre(rules, well);
    }

    /** The well in the system the ship is in, or null. */
    public WellRules.Well here(GameState s) {
        return rules.in(s.currentSystemId);
    }

    /** Every frame: the well here becomes known, fields regrow (fuller and faster once the wells stir), and player gates keep their links. */
    public void update(GameState s, double dt) {
        know(s);
        boolean stir = Stir.isOn(s);
        double regrow = Stir.regrowSeconds(s, rules.glass());
        for (GlassField field : fields.values()) {
            if (stir) field.widen();
            field.grow(dt, regrow);
        }
        PlayerGates.update(s);
    }

    /** The well here as a target, or null if there is none. */
    public TargetInfo wellHere(GameState s) {
        WellRules.Well well = here(s);
        return well == null ? null : WellTargets.wellTarget(s, well);
    }

    /** The well-glass field here as a target, or null if there is no well. */
    public TargetInfo fieldHere(GameState s) {
        WellRules.Well well = here(s);
        return well == null ? null : WellTargets.fieldTarget(s, this, well);
    }

    /** The well here or its glass field, if the ray passes through either; else null. */
    public TargetInfo pick(GameState s, Vector3f rayOrigin, Vector3f rayDir) {
        return WellTargets.pick(s, this, rayOrigin, rayDir);
    }

    /** @return true if the drone was mining a glass field, now linked back to it */
    public boolean relink(GameState s, Drone d) {
        return WellTargets.relink(s, this, d);
    }

    private void know(GameState s) {
        WellRules.Well well = here(s);
        if (well == null || !known.add(well.system())) return;
        if (well.kind() == WellRules.Kind.CORE) return;
        s.setStatus((Stir.isLiving(s, well) ? "LIVING WELL" : "WELL") + " FOUND · WELL-GLASS NEARBY");
        StoryEvents.raise(s, StoryEvent.WELL_FOUND, well.kind().name());
    }
}
