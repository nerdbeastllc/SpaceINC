package spaceinc.discovery;

import spaceinc.config.BodyRules;
import spaceinc.game.GameState;
import spaceinc.items.MineralRegistry;
import spaceinc.world.Bodies;
import spaceinc.world.StarSystemConfig;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The planets and moons the company has surveyed, and what they turned out to hold. */
public final class BodySurveys {
    public final BodyRules rules;
    private final Set<String> surveyed = new LinkedHashSet<>();
    /** How many planets and moons each system has, worked out once. */
    private final Map<String, Integer> totals = new HashMap<>();

    BodySurveys(BodyRules rules) {
        this.rules = rules;
    }

    static String key(String systemId, String body) {
        return systemId + "/" + body;
    }

    public boolean isSurveyed(String systemId, String body) {
        return surveyed.contains(key(systemId, body));
    }

    public int count() {
        return surveyed.size();
    }

    /** How many planets and moons in a system are not surveyed yet. */
    public int unsurveyedIn(String systemId) {
        int total = totals.computeIfAbsent(systemId, id -> Bodies.count(StarSystemConfig.loadSystemPlanets(id)));
        int done = 0;
        for (String key : surveyed) {
            if (key.startsWith(systemId + "/")) done++;
        }
        return Math.max(0, total - done);
    }

    /** What a survey of this body says. */
    public BodyRules.Profile profile(String systemId, Bodies.Body body) {
        return rules.profile(systemId, body.name(), body.category());
    }

    List<String> saved() {
        return List.copyOf(surveyed);
    }

    void restore(List<String> keys) {
        surveyed.clear();
        surveyed.addAll(keys);
    }

    /**
     * Marks a body surveyed and adds any hidden deposit to its ores.
     *
     * @return the ore found, or null if it hid none
     */
    MineralRegistry.OreType survey(String systemId, Bodies.Body body) {
        surveyed.add(key(systemId, body.name()));
        return addDeposit(systemId, body);
    }

    /** The ship is in a system: the bodies already surveyed there show what they hid. */
    void apply(GameState s) {
        for (Bodies.Body body : Bodies.all(s.starSystem)) {
            if (isSurveyed(s.currentSystemId, body.name())) addDeposit(s.currentSystemId, body);
        }
    }

    private MineralRegistry.OreType addDeposit(String systemId, Bodies.Body body) {
        BodyRules.Deposit d = rules.deposit(systemId, body.name());
        if (d == null) return null;
        MineralRegistry.OreType ore = MineralRegistry.requireOre(d.ore());
        body.addSurveyed(new MineralRegistry.OreDeposit(ore, d.percent(), d.purity()));
        return ore;
    }
}
