package spaceinc.combat.allies;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileSpawner;
import spaceinc.company.Contract;
import spaceinc.config.AllyRules;
import spaceinc.config.CompanyRules;
import spaceinc.config.HostileRules;
import spaceinc.game.GameState;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.structures.Settlements;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The convoys of the ship's system: now and then freighters set out between two of its stations and
 * gates, and an ESCORT contract's convoy sets out once the ship is at its start. Raiders go for some.
 * Convoys are let go when the ship leaves; a contract's convoy sets out again on its return.
 */
public final class Convoys {
    /** Subjects for what LEDGER hears about a convoy. */
    static final String CONTRACT = "CONTRACT";
    static final String NONE = "NONE";
    static final String COLONY = "COLONY";
    /** Km from the convoy at which its raiders come in. */
    static final float RAID_DISTANCE = 80f;

    private final List<Convoy> running = new ArrayList<>();
    /** Seconds until the system's next convoy of its own, or negative before the first is timed. */
    private double nextIn = -1.0;

    public List<Convoy> running() {
        return List.copyOf(running);
    }

    /** The freighters of every convoy here. */
    public List<AlliedShip> ships() {
        List<AlliedShip> ships = new ArrayList<>();
        for (Convoy c : running) ships.addAll(c.freighters);
        return ships;
    }

    public void clear() {
        running.clear();
        nextIn = -1.0;
    }

    public void update(GameState s, float dt) {
        startContracts(s);
        ColonyConvoys.start(s, this);
        startTraffic(s, dt);
        for (Convoy c : List.copyOf(running)) {
            c.fly(dt);
            raid(s, c);
            noteAttack(s, c);
            AlliedFlight.removeLost(s, c.freighters);
            if (c.isOver()) end(s, c);
        }
    }

    /** Sets out the convoy of each ESCORT contract held for here, once the ship is at its start. */
    private void startContracts(GameState s) {
        for (Contract contract : s.company.contracts.held()) {
            if (contract.terms.type() != CompanyRules.Type.ESCORT || isRunning(contract.terms.id())) continue;
            Convoy.Endpoint from = Convoy.endpoint(s, contract.terms.stationId());
            Convoy.Endpoint to = Convoy.endpoint(s, contract.terms.target());
            if (from == null || to == null) continue;
            if (from.position().get().distance(s.ship.position) <= AllyRules.get().convoys().startRange()) {
                start(s, new Convoy(new Convoy.Route(from, to), contract.terms.amount(), contract.terms.id(), raidTime(s)));
            }
        }
    }

    private boolean isRunning(int contractId) {
        return running.stream().anyMatch(c -> c.contractId == contractId);
    }

    /** Now and then, in a system with somewhere to go, a convoy of its own sets out. */
    private void startTraffic(GameState s, float dt) {
        List<Convoy.Endpoint> ends = Convoy.endpoints(s);
        if (ends.size() < 2) return;
        if (nextIn < 0.0) nextIn = wait(s);
        nextIn -= dt;
        if (nextIn > 0.0 || hasTraffic()) return;
        nextIn = wait(s);
        AllyRules.Convoys rules = AllyRules.get().convoys();
        Random random = s.combat.random;
        int first = random.nextInt(ends.size());
        int second = (first + 1 + random.nextInt(ends.size() - 1)) % ends.size();
        int ships = rules.ships()[0] + random.nextInt(rules.ships()[1] - rules.ships()[0] + 1);
        double raidAt = random.nextDouble() < rules.raidChance() ? raidTime(s) : -1.0;
        start(s, new Convoy(new Convoy.Route(ends.get(first), ends.get(second)), ships, 0, raidAt));
    }

    /** A convoy of the system's own (not a contract's, not colonists) is already under way. */
    private boolean hasTraffic() {
        return running.stream().anyMatch(c -> c.contractId == 0 && c.landing == null);
    }

    boolean isLanding(Settlements.Landing landing) {
        return running.stream().anyMatch(c -> landing.equals(c.landing));
    }

    void start(GameState s, Convoy c) {
        running.add(c);
        if (c.landing != null) s.setStatus("COLONY CONVOY INBOUND: " + c.setOut + " HOLDOUT FREIGHTERS FOR " + c.to.name());
        else s.setStatus("CONVOY SETTING OUT: " + c.setOut + " FREIGHTERS FROM " + c.from.name() + " TO " + c.to.name());
        StoryEvents.raise(s, StoryEvent.CONVOY_SPOTTED, subject(c));
    }

    private static double wait(GameState s) {
        double[] every = AllyRules.get().convoys().everyMinutes();
        return (every[0] + s.combat.random.nextDouble() * (every[1] - every[0])) * 60.0;
    }

    static double raidTime(GameState s) {
        double[] after = AllyRules.get().convoys().raidAfter();
        return after[0] + s.combat.random.nextDouble() * (after[1] - after[0]);
    }

    /** Raiders come in near the convoy, once, when its time comes. */
    private static void raid(GameState s, Convoy c) {
        if (!raidDue(c)) return;
        c.raided = true;
        List<HostileRules.Faction> raiders = HostileRules.get().factionsIn(HostileSpawner.tier(s));
        HostileRules.Faction faction = raiders.isEmpty() ? HostileRules.get().firstFaction()
            : raiders.get(s.combat.random.nextInt(raiders.size()));
        HostileSpawner.Party party = new HostileSpawner.Party(faction, AllyRules.get().convoys().raid(), Hostile.Mode.RAID, 0.0);
        HostileSpawner.arriveAt(s, party, HostileSpawner.pointAround(s, c.centre(), RAID_DISTANCE));
        s.setStatus("RAIDERS INBOUND ON THE CONVOY TO " + c.to.name());
    }

    private static boolean raidDue(Convoy c) {
        boolean planned = !c.raided && c.raidAt >= 0.0;
        return planned && c.age >= c.raidAt && !c.isOver();
    }

    /** LEDGER hears once that the convoy is under fire. */
    private static void noteAttack(GameState s, Convoy c) {
        if (!c.attacked || c.heardAttack) return;
        c.heardAttack = true;
        StoryEvents.raise(s, StoryEvent.CONVOY_ATTACKED, subject(c));
    }

    /** Every freighter has arrived or been lost: the contract is settled, and LEDGER hears how it went. */
    private void end(GameState s, Convoy c) {
        running.remove(c);
        if (c.landing != null) {
            endLanding(s, c);
            return;
        }
        if (c.arrived > 0) delivered(s, c);
        else {
            s.setStatus("CONVOY LOST: NO FREIGHTER REACHED " + c.to.name());
            StoryEvents.raise(s, StoryEvent.CONVOY_LOST, subject(c));
        }
        if (c.contractId != 0) s.company.contracts.escorted(s, c.contractId, c.arrived);
    }

    /** Colonists who came through settle; if none did, LEDGER hears the colony convoy was lost. */
    private static void endLanding(GameState s, Convoy c) {
        if (c.arrived <= 0) StoryEvents.raise(s, StoryEvent.CONVOY_LOST, COLONY);
        s.settlements.landed(s, c.landing, c.arrived);
    }

    private static void delivered(GameState s, Convoy c) {
        s.setStatus("CONVOY DELIVERED: " + c.arrived + " OF " + c.setOut + " FREIGHTERS REACHED " + c.to.name());
        if (savedByPlayer(c)) StoryEvents.standing(s, c.owner(), AllyRules.get().convoys().savedStanding());
        StoryEvents.raise(s, StoryEvent.CONVOY_DELIVERED, subject(c));
    }

    /** A local convoy that came under fire and still got through owes the player some thanks. */
    private static boolean savedByPlayer(Convoy c) {
        boolean local = c.contractId == 0 && c.owner() != null;
        return local && c.attacked;
    }

    static String subject(Convoy c) {
        if (c.landing != null) return COLONY;
        return c.contractId == 0 ? NONE : CONTRACT;
    }
}
