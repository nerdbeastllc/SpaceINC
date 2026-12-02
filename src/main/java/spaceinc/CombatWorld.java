package spaceinc;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Everything to do with fighting in the game: the ship's weapons and what they are locked
 * onto, missiles in flight, wrecks, the training hulk and the flashes of a fight.
 */
final class CombatWorld {
    final Random random = new Random();
    final TargetLock lock = new TargetLock();
    final ShipWeapons weapons = new ShipWeapons(random);
    final ProjectileField projectiles = new ProjectileField();
    final WreckField wrecks = new WreckField();
    final CombatFx fx = new CombatFx(random);
    final TrainingHulk hulk = new TrainingHulk();
    final HostileFleet hostiles = new HostileFleet();
    final ThreatDirector threat = new ThreatDirector();
    /** The faction outposts of the lawless systems. */
    final Outposts outposts = new Outposts();
    /** How busy the player has been in each system. */
    final SystemHeat heat = new SystemHeat();
    /** Federation ships answering raiders in the core. */
    final FederationPatrol patrol = new FederationPatrol();
    final PlayerWrecks playerWrecks = new PlayerWrecks();
    /** The warning that the ship or a drone is being shot at. */
    final AttackAlert alert = new AttackAlert();
    /** Hull a repair kit at work has still to mend; never saved. */
    double kitHullLeft;
    /** While false the weapons hold their fire, even when locked on. */
    boolean weaponsFree = true;

    /** What there is to shoot at in the current system. */
    List<CombatTarget> targets(GameState s) {
        List<CombatTarget> here = new ArrayList<>();
        if (hulk.isPresent(s)) here.add(hulk);
        Outpost outpost = outposts.here(s);
        if (outpost != null && !outpost.isDestroyed()) here.add(outpost);
        for (Hostile h : hostiles.all()) {
            if (!h.isDestroyed()) here.add(h);
        }
        return here;
    }

    /** The target nearest the ship here, or null when there is none. */
    CombatTarget nearestTarget(GameState s) {
        CombatTarget best = null;
        float bestDistance = Float.MAX_VALUE;
        for (CombatTarget t : targets(s)) {
            float d = t.position().distance(s.ship.position);
            if (d < bestDistance) {
                bestDistance = d;
                best = t;
            }
        }
        return best;
    }

    /** Lets go of everything in the system being left; wrecks stay where they are. */
    void leaveSystem() {
        lock.clear();
        projectiles.clear();
        fx.clear();
        alert.clear();
        hostiles.clear();
        patrol.clear();
    }
}
