package spaceinc.story;

import spaceinc.config.MissionRules;
import spaceinc.game.GameState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The story missions in a game: at most one on the objective panel at a time, on offer or under
 * way; others put off wait in the comms log. A mission is offered only while no tour is showing.
 */
public final class Missions {
    private final List<Mission> all = new ArrayList<>();
    private final MissionChoices choices = new MissionChoices();

    /** What a save keeps: each mission by id, and the choices made, by "mission.step". */
    public record Saved(Map<String, Mission.Saved> missions, Map<String, String> choices) {
        public static final Saved NONE = new Saved(Map.of(), Map.of());
    }

    public Missions(MissionRules rules) {
        use(rules);
    }

    /** Puts these missions in place of the ones there, none of them yet offered: for testing. */
    void use(MissionRules rules) {
        all.clear();
        rules.missions().forEach(m -> all.add(new Mission(m, choices)));
        choices.restore(Map.of());
    }

    /** The mission with this id, or null. */
    public Mission get(String id) {
        return all.stream().filter(m -> m.id().equals(id)).findFirst().orElse(null);
    }

    /** The mission on the objective panel: on offer or under way; null if none is. */
    public Mission shown() {
        return all.stream().filter(m -> m.status() == Mission.Status.OFFERED || m.status() == Mission.Status.RUNNING)
            .findFirst().orElse(null);
    }

    /** Missions put off or dropped, waiting to be taken from the comms log. */
    public List<Mission> waiting() {
        return all.stream().filter(m -> m.status() == Mission.Status.WAITING).toList();
    }

    public boolean isDone(String id) {
        Mission m = get(id);
        return m != null && m.status() == Mission.Status.DONE;
    }

    /** Counts a mission as done without offering it or paying its reward, as for an older save. */
    public void settle(String id) {
        Mission m = get(id);
        if (m != null) m.settle();
    }

    /** The option chosen at a mission's step, or null. */
    public String choice(String missionId, String stepId) {
        return choices.of(missionId, stepId);
    }

    /** Takes a mission on offer or waiting, if no other is under way. @return what the status line says */
    public String take(GameState s, String id) {
        Mission m = get(id);
        Mission shown = shown();
        if (m == null || m.status() != Mission.Status.OFFERED && m.status() != Mission.Status.WAITING) {
            return "THAT MISSION IS NOT ON OFFER";
        }
        if (shown != null && shown != m) {
            if (shown.status() == Mission.Status.RUNNING) return "FINISH OR DROP " + shown.rules().name() + " FIRST";
            shown.putOff();
        }
        m.take(s);
        return "MISSION TAKEN: " + m.rules().name();
    }

    /** NOT NOW on the panel. */
    public void putOff() {
        Mission m = shown();
        if (m != null) m.putOff();
    }

    /** DROP on the panel, once armed. */
    public void drop(GameState s) {
        Mission m = shown();
        if (m != null) m.drop(s);
    }

    /** DELIVER on the panel. @return what the status line says */
    public String deliver(GameState s) {
        Mission m = shown();
        return m == null ? "NOTHING TO DELIVER" : m.deliver(s);
    }

    /** A choice's button on the panel. @return what the status line says */
    public String press(GameState s, String optionId) {
        Mission m = shown();
        return m == null ? "THERE IS NOTHING TO CHOOSE" : m.press(s, optionId);
    }

    void heard(GameState s, StoryEvent event, String subject) {
        for (Mission m : List.copyOf(all)) m.heard(s, event, subject);
    }

    void resume(GameState s) {
        all.forEach(m -> m.resume(s));
    }

    /** One frame: missions move on, and one falls due to be offered when nothing else is on the panel. None in FREE PLAY. */
    void update(GameState s, double dt, boolean tourShowing) {
        if (!s.mode.hasStory()) return;
        all.forEach(m -> m.update(s, dt));
        if (tourShowing || shown() != null) return;
        for (Mission m : all) {
            if (m.isDue(s, this::isDone)) {
                m.offer(s);
                return;
            }
        }
    }

    public Saved saved() {
        Map<String, Mission.Saved> saved = new LinkedHashMap<>();
        all.forEach(m -> saved.put(m.id(), m.saved()));
        return new Saved(saved, Map.copyOf(choices.all()));
    }

    /** Puts back saved missions; one the save does not have was never offered. */
    public void restore(Saved saved) {
        all.forEach(m -> m.restore(saved.missions().getOrDefault(m.id(), Mission.Saved.NONE)));
        choices.restore(saved.choices());
    }
}
