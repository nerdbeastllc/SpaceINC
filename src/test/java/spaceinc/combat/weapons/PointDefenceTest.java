package spaceinc.combat.weapons;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileBrainTest;
import spaceinc.combat.hostiles.Prey;
import spaceinc.combat.hostiles.ShipPrey;
import spaceinc.config.HostileRules;
import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.items.ModSlotType;
import spaceinc.items.ModSpec;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PointDefenceTest {
    private static final WeaponSpec MISSILE = ItemCatalog.get().weapons.get("MOD_MISSILE_POD");
    private static final ModSpec TURRET = ItemCatalog.get().mods.get("MOD_POINT_DEFENSE");
    private final GameState s = TestGames.sol();

    /** A random whose every roll is this. */
    private static Random rolling(double roll) {
        return new Random() {
            @Override
            public double nextDouble() {
                return roll;
            }
        };
    }

    /** A seed whose first roll is under this. */
    private static long seedRollingUnder(double roll) {
        long seed = 0;
        while (new Random(seed).nextDouble() >= roll) seed++;
        return seed;
    }

    private static WeaponSpec unguided() {
        return ItemCatalog.get().weapons.values().stream().filter(w -> !w.isGuided()).findFirst().orElseThrow();
    }

    @Test
    void aShipWithoutATurretShootsNothingDown() {
        assertEquals(0.0, PointDefence.shipChance(s.ship));
    }

    @Test
    void aTurretGivesTheShipItsChance() {
        s.ship.fitting.fit(ModSlotType.UTILITY, 0, TURRET);

        assertEquals(0.35, PointDefence.shipChance(s.ship), 1e-9);
    }

    @Test
    void turretsStack() {
        s.ship.fitting.fit(ModSlotType.UTILITY, 0, TURRET);
        s.ship.fitting.fit(ModSlotType.UTILITY, 1, TURRET);

        assertEquals(0.7, PointDefence.shipChance(s.ship), 1e-9);
    }

    @Test
    void onlyGuidedShotsAreShotDown() {
        assertTrue(PointDefence.intercepts(MISSILE, 0.35, rolling(0.2)));
        assertFalse(PointDefence.intercepts(MISSILE, 0.35, rolling(0.5)));
        assertFalse(PointDefence.intercepts(unguided(), 1.0, rolling(0.0)));
        assertFalse(PointDefence.intercepts(MISSILE, 0.0, rolling(0.0)));
    }

    @Test
    void aCarrierHasItsOwnPointDefence() {
        HostileRules rules = HostileRules.get();
        Hostile carrier = s.combat.hostiles.spawn(rules.hull("CARRIER"), rules.profile(4), Hostile.Mode.RAID, new Vector3f(300f, 0f, 0f));
        Hostile skiff = HostileBrainTest.hostile(s, 1, Hostile.Mode.RAID, new Vector3f(-300f, 0f, 0f));

        assertEquals(0.35, PointDefence.hostileChance(carrier), 1e-9);
        assertEquals(0.0, PointDefence.hostileChance(skiff));
    }

    @Test
    void aMissileShotDownDoesNoHarm() {
        s.ship.fitting.fit(ModSlotType.UTILITY, 0, TURRET);
        s.ship.fitting.fit(ModSlotType.UTILITY, 1, TURRET);
        s.combat.random.setSeed(seedRollingUnder(0.5));
        Hostile shooter = HostileBrainTest.hostile(s, 1, Hostile.Mode.RAID, new Vector3f(50f, 0f, 0f));

        boolean hit = new ShipPrey(s.ship).takeHit(s, shooter, new Prey.Strike(MISSILE, 500.0));

        assertFalse(hit);
        assertEquals(0.0, s.ship.hitpoints.shieldDamage() + s.ship.hitpoints.hullDamage());
    }
}
