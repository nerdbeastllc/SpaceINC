package spaceinc;

import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Shared set-up for the tests of drones, the fleet, refineries and factories.
 */
final class AutomationKit {
    static final float STEP = 0.05f;

    private AutomationKit() {}

    /** A new game in Sol with the bodies in place and the camera looking at the ship. */
    static GameState game() {
        GameState s = TestGames.sol();
        s.starSystem.update(0f);
        s.camera.update(10f, s.ship.position, (float) s.winWidth / s.winHeight);
        return s;
    }

    /** Puts a drone of this type into space beside the ship. */
    static Drone drone(GameState s, String type) {
        Drone d = new Drone(s.nextDroneId++, DroneType.find(type), s.currentSystemId,
            new Vector3f(s.ship.position).add(2f, 0f, 0f));
        s.deployedDrones.add(d);
        return d;
    }

    /** Lets the drones work for a while. The ship stays where it is. */
    static void fly(GameState s, double seconds) {
        for (long i = 0; i < Math.round(seconds / STEP); i++) {
            s.starSystem.update(STEP);
            DroneController.updateDrones(s, STEP);
        }
    }

    /** Flies until the condition holds; false if it still does not after the time limit. */
    static boolean flyUntil(GameState s, double limit, BooleanSupplier done) {
        for (long i = 0; i < Math.round(limit / STEP); i++) {
            if (done.getAsBoolean()) return true;
            fly(s, STEP);
        }
        return done.getAsBoolean();
    }

    /** A target that stays still, offering these deposits. */
    static TargetInfo rock(String name, Vector3f at, List<MineralRegistry.OreDeposit> deposits) {
        return new TargetInfo(name, "TEST ROCK", deposits, "UNCLAIMED", 1f, () -> at);
    }

    static MineralRegistry.OreDeposit deposit(String oreKey, int percent) {
        return new MineralRegistry.OreDeposit(MineralRegistry.requireOre(oreKey), percent, 50);
    }

    static ShipInventory.ItemSpec item(String id) {
        ShipInventory.ItemSpec spec = ItemCatalog.get().items.get(id);
        if (spec == null) throw new AssertionError("No item " + id);
        return spec;
    }

    /** Empties an inventory and gives it room for anything a test might put in it. */
    static ShipInventory roomy(ShipInventory inv) {
        inv.items.clear();
        inv.maxMassKg = 1e9;
        inv.maxVolumeM3 = 1e9;
        return inv;
    }

    /** Leaves no weight to spare in an inventory. */
    static void fill(ShipInventory inv) {
        inv.maxMassKg = inv.getUsedMassKg();
    }

    /** All units of items of one category, such as ORE or SUBCOMPONENT. */
    static int unitsOfKind(ShipInventory inv, String kind) {
        return inv.items.stream().filter(i -> i.kind.equals(kind)).mapToInt(i -> i.count).sum();
    }

    static StarSystem.MarketStation market(GameState s) {
        return s.starSystem.marketStations.get(0);
    }

    /** A structure under construction this far along the x axis from the ship. */
    static PlayerStructure structure(GameState s, StructureType type, float distance) {
        PlayerStructure ps = new PlayerStructure("PSTRUCT_" + s.nextStructureId++, s.currentSystemId, type,
            new Vector3f(s.ship.position).add(distance, 0f, 0f));
        s.playerStructures.add(ps);
        return ps;
    }

    /** Runs something as if config set economy.refinery.maxRefineries to this. */
    static void withRefineryLimit(int max, Runnable body) {
        EconomyRules rules = ItemCatalog.get().economy;
        EconomyRules.Refining refining = rules.refining();
        ItemCatalog.get().economy = new EconomyRules(rules.startingCredits(), rules.demand(),
            new EconomyRules.Refining(max, refining.feePerOre(), refining.yieldShare()));
        try {
            body.run();
        } finally {
            ItemCatalog.get().economy = rules;
        }
    }

    static float midX(WindowRect area) {
        return area.x() + area.width() * 0.5f;
    }

    static float midY(WindowRect area) {
        return area.y() + area.height() * 0.5f;
    }

    /** Where on screen the camera shows this point in space. */
    static HudOverlay.Pos onScreen(GameState s, Vector3f point) {
        Vector4f clip = new Vector4f(point, 1f).mul(s.camera.getView()).mul(s.camera.getProjection());
        return new HudOverlay.Pos((clip.x / clip.w + 1f) * 0.5f * s.winWidth,
            (1f - clip.y / clip.w) * 0.5f * s.winHeight);
    }
}
