package spaceinc.choir;

import spaceinc.combat.CombatTarget;
import spaceinc.config.ChoirRules;
import spaceinc.config.CombatRules;
import spaceinc.config.WellRules;
import spaceinc.directive.PostGame;
import spaceinc.game.GameState;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.wells.PlayerGates;
import spaceinc.wells.Stir;
import spaceinc.world.StarSystem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The Choir in the system the ship is in: a herd of drifters in the belt, perhaps, and a leviathan in
 * one of three gas giants. They appear on arrival and are not saved; what is saved is which herds
 * fled and which leviathans dived, and until when.
 */
public final class Choir {
    private static final double HOUR = 3600.0;

    public final ChoirRules rules = ChoirRules.get();
    final Random random = new Random();
    /** The system the herd and leviathan below are in. */
    private String systemId;
    Herd herd;
    Leviathan leviathan;
    private final Map<String, Double> fledUntil = new HashMap<>();
    private final Map<String, Double> divedUntil = new HashMap<>();
    /** Seconds the ship has stayed near a herd or leviathan since resin was last shed. */
    double nearSeconds;
    /** Seconds until the sensors next hear the Choir. */
    double singIn;
    /** True once a leviathan has been seen up out of its world. */
    private boolean leviathanSeen;
    /** Resin gathered gently, by staying near, over the whole game. */
    int gentleResin;

    /**
     * Until when, in seconds of play, herds stay away from systems and leviathans stay down; and how
     * the company has met the Choir, which Rewrite the directive asks after.
     */
    public record Saved(Map<String, Double> fledUntil, Map<String, Double> divedUntil, boolean leviathanSeen, int gentleResin) {
        public static final Saved NONE = new Saved(Map.of(), Map.of(), false, 0);
    }

    public Saved saved() {
        return new Saved(Map.copyOf(fledUntil), Map.copyOf(divedUntil), leviathanSeen, gentleResin);
    }

    /** Takes back a saved game's Choir; the creatures appear again once the ship is somewhere. */
    public void restore(Saved saved) {
        fledUntil.clear();
        fledUntil.putAll(saved.fledUntil());
        divedUntil.clear();
        divedUntil.putAll(saved.divedUntil());
        leviathanSeen = saved.leviathanSeen();
        gentleResin = Math.max(0, saved.gentleResin());
        systemId = null;
        herd = null;
        leviathan = null;
    }

    public Herd herd() {
        return herd;
    }

    public Leviathan leviathan() {
        return leviathan;
    }

    /** True once a leviathan has been seen up out of its world. */
    public boolean leviathanSeen() {
        return leviathanSeen;
    }

    /** Resin gathered gently, by staying near, over the whole game. */
    public int gentleResin() {
        return gentleResin;
    }

    /** The drifters and leviathan here that can be seen and shot. */
    public List<ChoirCreature> here(GameState s) {
        List<ChoirCreature> here = new ArrayList<>();
        if (!s.currentSystemId.equals(systemId)) return here;
        if (herd != null) herd.drifters.stream().filter(d -> !d.isDestroyed()).forEach(here::add);
        if (leviathan != null && leviathan.isUp() && !leviathan.body.isDestroyed()) here.add(leviathan.body);
        return here;
    }

    /** The creature here a combat target is, or null if it is none of them. */
    public ChoirCreature creature(GameState s, CombatTarget target) {
        return here(s).stream().filter(c -> c == target).findFirst().orElse(null);
    }

    /** Seconds until staying near sheds resin, or -1 if the ship is near no grazing herd or risen leviathan. */
    public double shedIn(GameState s) {
        ChoirRules.Harvest near = ChoirHarvest.nearHarvest(s, this);
        return near == null ? -1.0 : Math.max(0.0, near.shedSeconds() - nearSeconds);
    }

    public void update(GameState s, float dt) {
        if (!s.currentSystemId.equals(systemId)) arrive(s);
        updateHerd(s, dt);
        updateLeviathan(s, dt);
        ChoirHunting.update(s, this);
        ChoirHarvest.update(s, this, dt);
    }

    private void arrive(GameState s) {
        systemId = s.currentSystemId;
        nearSeconds = 0.0;
        singIn = rules.singEverySeconds() * 0.2;
        herd = herdComes(s) ? Herd.gather(random, rules.drifters()) : null;
        leviathan = leviathanHere(s);
        if (herd != null) StoryEvents.raise(s, StoryEvent.CHOIR_HERD_FOUND, null);
        if (leviathan != null && leviathan.isUp()) risen(s);
    }

    /**
     * True if a herd grazes here on arrival: never while one has fled; always in the frontier after
     * Rewrite; always at a living well once the wells stir, gate or not; otherwise never while a gate
     * stands on a living well, and by the tier's odds elsewhere.
     */
    boolean herdComes(GameState s) {
        if (fledUntil.getOrDefault(s.currentSystemId, 0.0) > s.playClock.seconds()) return false;
        if (PostGame.choirEverywhere(s)) return true;
        WellRules.Well well = s.wells.rules.in(s.currentSystemId);
        if (well != null && Stir.isLiving(s, well)) return Stir.isOn(s) || PlayerGates.gateAt(s, well.system()) == null;
        int tier = CombatRules.get().tierOf(s.galaxyMap.findById(s.currentSystemId));
        return random.nextDouble() < rules.drifters().herding().chance(tier);
    }

    /** True if a company gate stands on this system's well, a living one, and the wells have not stirred. */
    static boolean livingGateHere(GameState s) {
        WellRules.Well well = s.wells.rules.in(s.currentSystemId);
        return well != null && well.isLiving() && !Stir.isOn(s) && PlayerGates.gateAt(s, well.system()) != null;
    }

    private void updateHerd(GameState s, float dt) {
        if (herd == null) return;
        if (herd.mood() != Herd.Mood.FLEEING && livingGateHere(s) && !PostGame.choirEverywhere(s)) herd.flee(rules.drifters().motion());
        herd.update(rules.drifters(), dt);
        if (herd.isGone()) herd = null;
    }

    /** The leviathan of a world here, up or down at random, or down if it dived not long ago. */
    private Leviathan leviathanHere(GameState s) {
        ChoirRules.Leviathans lev = rules.leviathans();
        ChoirRules.Home home = lev.in(s.currentSystemId);
        if (home == null || world(s, home.planet()) == null) return null;
        if (isDived(s)) return new Leviathan(home.planet(), lev.body(), Leviathan.Phase.DOWN, 0.0);
        boolean up = random.nextBoolean();
        double length = up ? lev.cycle().upSeconds() : lev.cycle().downSeconds();
        return new Leviathan(home.planet(), lev.body(), up ? Leviathan.Phase.UP : Leviathan.Phase.DOWN, random.nextDouble() * length);
    }

    private void updateLeviathan(GameState s, float dt) {
        StarSystem.Planet world = leviathan == null ? null : world(s, leviathan.planet);
        if (world == null) return;
        boolean wasUp = leviathan.isUp();
        leviathan.update(world, rules.leviathans().cycle(), !isDived(s), dt);
        if (!wasUp && leviathan.isUp()) risen(s);
    }

    /** A leviathan is up here, and so has been seen. */
    private void risen(GameState s) {
        leviathanSeen = true;
        StoryEvents.raise(s, StoryEvent.CHOIR_LEVIATHAN_RISEN, null);
    }

    boolean isDived(GameState s) {
        return divedUntil.getOrDefault(s.currentSystemId, 0.0) > s.playClock.seconds();
    }

    /** The herd here fled; none comes back for a while. */
    void fled(GameState s) {
        fledUntil.put(s.currentSystemId, s.playClock.seconds() + rules.drifters().motion().fledHours() * HOUR);
    }

    /** The leviathan here dived; it stays down for hours. */
    void dived(GameState s) {
        divedUntil.put(s.currentSystemId, s.playClock.seconds() + rules.leviathans().hurt().diveHours() * HOUR);
    }

    static StarSystem.Planet world(GameState s, String name) {
        for (StarSystem.Planet p : s.starSystem.planets) {
            if (p.name.equals(name)) return p;
        }
        return null;
    }
}
