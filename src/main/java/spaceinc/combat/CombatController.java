package spaceinc.combat;

import spaceinc.combat.defence.StructureDefense;
import spaceinc.combat.hostiles.Tackle;
import spaceinc.combat.weapons.DamageModel;
import spaceinc.combat.weapons.Gunnery;
import spaceinc.combat.weapons.Magazine;
import spaceinc.config.CombatRules;
import spaceinc.game.GameState;
import spaceinc.ship.DisabledShip;
import spaceinc.ship.RepairKits;

/**
 * Runs a frame of fighting: the training hulk drifts, the ship's weapons lock on and fire,
 * missiles fly, structures defend themselves, and whatever is destroyed leaves a wreck.
 */
public final class CombatController {
    /** Units of salvage the training hulk's wreck holds. */
    static final int HULK_SALVAGE = 40;

    private CombatController() {}

    public static void update(GameState s, float dt) {
        CombatWorld w = s.combat;
        w.hulk.update(s, dt);
        w.weapons.sync(s.ship.fitting);
        w.weapons.tick(dt);
        if (w.lock.update(dt)) s.setStatus(lockedMessage(w));
        if (w.weaponsFree && w.lock.isLocked()) {
            Gunnery.fire(w.weapons.fitted(), battery(s), w.lock.target(), w.projectiles);
        }
        w.projectiles.update(dt, w.fx, w.random);
        w.hostiles.update(s, dt);
        w.outposts.update(s, dt);
        Tackle.update(s);
        StructureDefense.update(s, dt);
        RepairKits.update(s, dt);
        w.heat.update(s, dt);
        w.threat.update(s, dt);
        w.patrol.update(s, dt);
        w.allies.update(s, dt);
        leaveWrecks(s);
        w.playerWrecks.update(s);
        w.wrecks.update(s.playClock.seconds());
        w.fx.update(dt);
        if (w.alert.watchShip(s.ship)) s.setStatus(w.alert.message());
        w.alert.update(dt);
        if (DisabledShip.isDisabled(s)) DisabledShip.disable(s);
    }

    /** Says the lock is made, and whether the ship's own guns will now open fire. */
    static String lockedMessage(CombatWorld w) {
        String name = w.lock.target().name();
        if (w.weapons.fitted().isEmpty()) return "LOCKED: " + name + " - NO WEAPONS FITTED";
        if (w.weaponsFree) return "LOCKED: " + name + " - YOUR WEAPONS ARE FIRING";
        return "LOCKED: " + name + " - WEAPONS ON HOLD";
    }

    /** The ship's guns, with the configured accuracy. */
    static Gunnery.Battery battery(GameState s) {
        DamageModel.Shooter from = new DamageModel.Shooter(s.ship.position, s.ship.velocity);
        return new Gunnery.Battery(from, CombatRules.get().engagement().accuracy(), s.combat.random, s.combat.fx,
            Magazine.of(s.ship.inventory));
    }

    private static void leaveWrecks(GameState s) {
        TrainingHulk hulk = s.combat.hulk;
        if (!hulk.takeDestruction()) return;
        s.combat.fx.explosion(hulk.position(), 2.4f);
        Wreck.Site site = new Wreck.Site(s.currentSystemId, hulk.position(), "DRONE HULK");
        Wreck wreck = s.combat.wrecks.leave(site, HULK_SALVAGE, s.playClock.seconds());
        if (s.selectedTarget != null && s.selectedTarget.combatTarget == hulk) s.selectedTarget = wreck.toTarget();
        s.setStatus(TrainingHulk.NAME + " DESTROYED: " + wreck.name + " LEFT WITH " + HULK_SALVAGE + " SALVAGE");
    }
}
