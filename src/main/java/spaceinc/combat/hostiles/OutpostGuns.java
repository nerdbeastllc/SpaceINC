package spaceinc.combat.hostiles;

import spaceinc.combat.allies.AlliedGunnery;
import spaceinc.combat.allies.DroneDamage;
import spaceinc.combat.weapons.DamageModel;
import spaceinc.combat.weapons.WeaponMount;
import spaceinc.combat.weapons.WeaponSpec;
import spaceinc.config.FrontierRules;
import spaceinc.config.HostileRules;
import spaceinc.drones.Drone;
import spaceinc.game.GameState;
import spaceinc.game.Peril;

import org.joml.Vector3f;

/**
 * An outpost's defences: its guns fire on the player's ship when it is in reach, or else
 * on the nearest drone, and its warlord comes out once the ship draws near.
 */
final class OutpostGuns {
    private OutpostGuns() {}

    /** @return how many shots were fired */
    static int fire(GameState s, Outpost outpost, double dt) {
        for (WeaponMount mount : outpost.mounts) mount.tick(dt);
        Prey prey = target(s, outpost);
        if (prey == null) return 0;
        DamageModel.Shooter from = new DamageModel.Shooter(outpost.position(), AlliedGunnery.STILL);
        int shots = 0;
        for (WeaponMount mount : outpost.mounts) {
            if (!mount.isReady() || !DamageModel.inRange(mount.weapon, from, prey)) continue;
            mount.fire();
            shots++;
            shoot(s, mount.weapon, from, prey);
        }
        return shots;
    }

    /** The ship if it is in reach, else the nearest drone in reach, else null. */
    static Prey target(GameState s, Outpost outpost) {
        double reach = outpost.reach();
        if (s.peril == Peril.NONE && s.ship.position.distance(outpost.position()) <= reach) return new ShipPrey(s.ship);
        Drone drone = HostileBrain.nearestDrone(s, outpost.position());
        return drone != null && drone.position.distance(outpost.position()) <= reach ? new DronePrey(drone) : null;
    }

    private static void shoot(GameState s, WeaponSpec weapon, DamageModel.Shooter from, Prey prey) {
        double accuracy = FrontierRules.get().outpost().accuracy();
        Vector3f muzzle = new Vector3f(from.position());
        if (s.combat.random.nextDouble() >= DamageModel.hitChance(weapon, from, prey, accuracy)) {
            s.combat.fx.hostileMiss(weapon, muzzle, new Vector3f(prey.position()).add(prey.radius() * 2f + 1f, 0f, 0f));
            return;
        }
        Prey.Strike strike = new Prey.Strike(weapon, weapon.damage() * DamageModel.blastFactor(weapon, prey));
        boolean onShield = prey instanceof DronePrey drone
            ? DroneDamage.takeHit(s, drone.drone(), strike)
            : prey.takeHit(s, null, strike);
        s.combat.fx.hostileShot(weapon, muzzle, prey.position(), onShield);
    }

    /** The warlord comes out, once, when the ship is within the guard distance. @return it, or null */
    static Hostile callWarlord(GameState s, Outpost outpost) {
        if (outpost.warlordCalled || s.peril != Peril.NONE) return null;
        if (s.ship.position.distance(outpost.position()) > FrontierRules.get().outpost().guardKm()) return null;
        String hull = HostileRules.get().hulls().values().stream()
            .filter(h -> h.role() == HostileRules.Role.WARLORD).map(HostileRules.HullSpec::key).findFirst().orElse(null);
        outpost.warlordCalled = true;
        if (hull == null) return null;
        HostileSpawner.Party party = new HostileSpawner.Party(outpost.faction, java.util.List.of(hull), Hostile.Mode.RAID, 0.0);
        Vector3f at = HostileSpawner.pointAround(s, outpost.position(), Outpost.RADIUS * 3f);
        Hostile warlord = HostileSpawner.arriveAt(s, party, at).stream().findFirst().orElse(null);
        if (warlord != null) s.setStatus(warlord.name() + " COMES OUT OF THE " + outpost.name() + " TO MEET YOU");
        return warlord;
    }
}
