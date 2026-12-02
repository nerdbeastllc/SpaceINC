package spaceinc.combat.hostiles;

import spaceinc.combat.defence.StructureDamageTest;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StolenGoodsTest {
    private final GameState s = TestGames.sol();
    private final StolenGoods goods = new StolenGoods();

    private static int count(ShipInventory inventory, String itemId) {
        return inventory.items.stream().filter(i -> i.id.equals(itemId)).mapToInt(i -> i.count).sum();
    }

    @Test
    void goodsGoBackToTheStructureTheyCameFrom() {
        PlayerStructure depot = StructureDamageTest.built(s, StructureType.STORAGE_DEPOT, new Vector3f());
        goods.take(depot.id, "SUB_HULL_PLATE", 3);
        goods.take(depot.id, "SUB_HULL_PLATE", 2);

        assertEquals(5, goods.giveBack(s));

        assertEquals(5, count(depot.inventory, "SUB_HULL_PLATE"));
        assertTrue(goods.isEmpty());
    }

    @Test
    void goodsFromAStructureThatIsGoneGoToTheShip() {
        int before = count(s.ship.inventory, "SUB_HULL_PLATE");
        goods.take("PSTRUCT_GONE", "SUB_HULL_PLATE", 2);

        goods.giveBack(s);

        assertEquals(before + 2, count(s.ship.inventory, "SUB_HULL_PLATE"));
    }

    @Test
    void anItemConfigNoLongerDefinesIsDropped() {
        goods.take("PSTRUCT_1", "SUB_NOTHING", 4);

        assertEquals(0, goods.giveBack(s));
    }

    @Test
    void theHaulSurvivesASave() {
        goods.take("PSTRUCT_1", "SUB_HULL_PLATE", 3);
        goods.take("PSTRUCT_2", "EL_O", 1);
        StolenGoods loaded = new StolenGoods();

        loaded.restore(goods.toSave());

        assertEquals(Map.of("PSTRUCT_1/SUB_HULL_PLATE", 3, "PSTRUCT_2/EL_O", 1), loaded.toSave());
        assertEquals(4, loaded.units());
    }

    @Test
    void aSavedKeyWithNoStructureIsSkipped() {
        goods.restore(Map.of("SUB_HULL_PLATE", 3));

        assertTrue(goods.isEmpty());
    }
}
