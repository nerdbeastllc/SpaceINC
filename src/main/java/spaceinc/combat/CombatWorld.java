package spaceinc.combat;

import spaceinc.combat.allies.Allies;
import spaceinc.combat.allies.FederationPatrol;
import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileFleet;
import spaceinc.combat.hostiles.Outpost;
import spaceinc.combat.hostiles.Outposts;
import spaceinc.combat.threat.SystemHeat;
import spaceinc.combat.threat.ThreatDirector;
import spaceinc.combat.weapons.ProjectileField;
import spaceinc.combat.weapons.ShipWeapons;
import spaceinc.combat.weapons.TargetLock;
import spaceinc.game.GameState;
import spaceinc.render.fx.CombatFx;
import spaceinc.ship.PlayerWrecks;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Everything to do with fighting in the game: the ship's weapons and what they are locked
 * onto, missiles in flight, wrecks, the training hulk and the flashes of a fight.
 */
public final class CombatWorld {
    public final Random random = new Random();
    public final TargetLock lock = new TargetLock();
    public final ShipWeapons weapons = new ShipWeapons(random);
    public final ProjectileField projectiles = new ProjectileField();
    public final WreckField wrecks = new WreckField();
    public final CombatFx fx = new CombatFx(random);
    public final TrainingHulk hulk = new TrainingHulk();
    public final HostileFleet hostiles = new HostileFleet();
    public final ThreatDirector threat = new ThreatDirector();
    /** The faction outposts of the lawless systems. */
    public final Outposts outposts = new Outposts();
    /** How busy the player has been in each system. */
    public final SystemHeat heat = new SystemHeat();
    /** Federation ships answering raiders in the core. */
    public final FederationPatrol patrol = new FederationPatrol();
    /** Hired escorts, the Holdout militia and convoys. */
    public final Allies allies = new Allies();
    public final PlayerWrecks playerWrecks = new PlayerWrecks();
    /** The warning that the ship or a drone is being shot at. */
    public final AttackAlert alert = new AttackAlert();
    /** Hull a repair kit at work has still to mend; never saved. */
    public double kitHullLeft;
    /** While false the weapons hold their fire, even when locked on. */
    public boolean weaponsFree = true;

    /** What there is to shoot at in the current system. */
    public List<CombatTarget> targets(GameState s) {
        List<CombatTarget> here = new ArrayList<>();
        if (hulk.isPresent(s)) here.add(hulk);
        Outpost outpost = outposts.here(s);
        if (outpost != null && !outpost.isDestroyed()) here.add(outpost);
        for (Hostile h : hostiles.all()) {
            if (!h.isDestroyed()) here.add(h);
        }
        here.addAll(s.choir.here(s));
        return here;
    }

    /** The target nearest the ship here, or null when there is none. The Choir is never the nearest: it is locked onto on purpose. */
    public CombatTarget nearestTarget(GameState s) {
        CombatTarget best = null;
        float bestDistance = Float.MAX_VALUE;
        for (CombatTarget t : targets(s)) {
            if (t.isChoir()) continue;
            float d = t.position().distance(s.ship.position);
            if (d < bestDistance) {
                bestDistance = d;
                best = t;
            }
        }
        return best;
    }

    /** Lets go of everything in the system being left; wrecks stay where they are. */
    public void leaveSystem() {
        lock.clear();
        projectiles.clear();
        fx.clear();
        alert.clear();
        hostiles.clear();
        patrol.clear();
        allies.leaveSystem();
    }
}
