package spaceinc.combat.hostiles;

import spaceinc.config.FrontierRules;
import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.items.BlueprintSpec;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KillDropsTest {
    private final GameState s = TestGames.sol();

    @Test
    void swarmDronesCarryNothing() {
        Hostile drone = FrontierTestShips.ship(s, "DRONE", 5, FrontierTestShips.fromShip(s, 50f));

        for (int seed = 0; seed < 50; seed++) assertTrue(KillDrops.roll(drone, 5, new Random(seed)).isEmpty());
    }

    @Test
    void theCoreDropsNoMkIIAndNoBlueprints() {
        Hostile h = FrontierTestShips.ship(s, "RAIDER", 1, FrontierTestShips.fromShip(s, 50f));

        for (int seed = 0; seed < 200; seed++) {
            assertFalse(KillDrops.mod(1, new Random(seed)).endsWith(KillDrops.MK2));
            for (String id : KillDrops.roll(h, 1, new Random(seed))) assertTrue(id.startsWith("MOD_"), id);
        }
    }

    @Test
    void theOuterTiersDropMkIIMods() {
        boolean mk2 = false;
        for (int seed = 0; seed < 200 && !mk2; seed++) mk2 = KillDrops.mod(KillDrops.MK2_TIER, new Random(seed)).endsWith(KillDrops.MK2);

        assertTrue(mk2);
    }

    @Test
    void blueprintsAreForMkIIMods() {
        for (int seed = 0; seed < 50; seed++) {
            String blueprint = KillDrops.blueprint(new Random(seed));
            assertTrue(FrontierRules.get().drops().blueprints().contains(blueprint), blueprint);
            assertTrue(blueprint.endsWith(KillDrops.MK2), blueprint);
        }
    }

    @Test
    void whatIsFoundGoesInTheHold() {
        int before = TestGames.count(s.ship.inventory, "MOD_RAILGUN_MK2");
        String name = ItemCatalog.get().items.get("MOD_RAILGUN_MK2").name;

        String message = KillDrops.give(s, List.of("MOD_RAILGUN_MK2"));

        assertEquals(", FOUND: " + name, message);
        assertEquals(before + 1, TestGames.count(s.ship.inventory, "MOD_RAILGUN_MK2"));
        assertEquals("", KillDrops.give(s, List.of()));
    }

    @Test
    void everyMkIIModCanBeBuiltFromItsBlueprint() {
        for (String blueprint : FrontierRules.get().drops().blueprints()) {
            BlueprintSpec spec = ItemCatalog.get().blueprints.values().stream()
                .filter(b -> b.blueprintItem().id.equals(blueprint)).findFirst().orElse(null);
            assertTrue(spec != null, blueprint);
            assertTrue(ItemCatalog.get().mods.containsKey(spec.outputItem().id), spec.outputItem().id);
        }
    }
}
