package spaceinc.combat.hostiles;

import spaceinc.combat.threat.EncounterBudget;
import spaceinc.config.FrontierRules;
import spaceinc.config.HostileRules;
import spaceinc.game.GameState;

import java.util.HashMap;
import java.util.Map;

/**
 * The squads hostiles came in. Each remembers how many ships it brought and what they
 * cost; in a lawless system a squad that loses enough of its ships calls one more wave.
 * Never saved: squads in a loaded game fight on, but call no help.
 */
final class HostileSquads {
    /** From this tier squads call reinforcements. */
    static final int REINFORCING_TIER = 5;
    /** Reinforcements come with this share of the squad's budget. */
    static final double WAVE_SHARE = 0.5;

    /** A squad as it came. */
    static final class Squad {
        final HostileSpawner.Party party;
        final boolean callsHelp;
        boolean helped;

        Squad(HostileSpawner.Party party, boolean callsHelp) {
            this.party = party;
            this.callsHelp = callsHelp;
        }
    }

    private final Map<Integer, Squad> squads = new HashMap<>();
    private int nextId = 1;

    /** Opens a new squad for a party arriving in a system of this tier. @return its number */
    int open(HostileSpawner.Party party, int tier) {
        int id = nextId++;
        squads.put(id, new Squad(party, tier >= REINFORCING_TIER && party.budget() > 0.0));
        return id;
    }

    Squad get(int id) {
        return squads.get(id);
    }

    /** Keeps squad numbers clear of those of loaded hostiles. */
    void restore(int highestLoaded) {
        squads.clear();
        nextId = Math.max(nextId, highestLoaded + 1);
    }

    void clear() {
        squads.clear();
    }

    /**
     * A squad that calls help and has lost the configured share of its ships brings in one
     * more wave, from where the survivors are.
     */
    void reinforce(GameState s, Map<Integer, Integer> alive) {
        double lostShare = FrontierRules.get().tactics().reinforceAt();
        for (Map.Entry<Integer, Squad> entry : squads.entrySet()) {
            Squad squad = entry.getValue();
            int left = alive.getOrDefault(entry.getKey(), 0);
            int came = squad.party.hulls().size();
            if (!squad.callsHelp || squad.helped || left == 0 || left > came * (1.0 - lostShare)) continue;
            squad.helped = true;
            callHelp(s, squad, entry.getKey());
        }
    }

    private static void callHelp(GameState s, Squad squad, int id) {
        HostileRules.AiProfile profile = HostileRules.get().profile(HostileSpawner.tier(s));
        double budget = squad.party.budget() * WAVE_SHARE;
        HostileSpawner.Party wave = new HostileSpawner.Party(squad.party.faction(),
            EncounterBudget.squad(budget, profile.squad(), squad.party.faction(), s.combat.random), squad.party.mode(), 0.0);
        Hostile survivor = s.combat.hostiles.leader(id);
        if (survivor == null) return;
        int came = HostileSpawner.join(s, wave, HostileSpawner.arrivalPoint(s, survivor.position), id).size();
        s.setStatus(squad.party.faction().name() + " CALLED REINFORCEMENTS: " + came + " MORE SHIPS INBOUND");
    }
}
