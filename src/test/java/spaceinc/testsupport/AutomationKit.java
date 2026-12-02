package spaceinc.testsupport;

import spaceinc.config.EconomyRules;
import spaceinc.config.ItemCatalog;
import spaceinc.drones.Drone;
import spaceinc.drones.DroneController;
import spaceinc.drones.DroneType;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.items.MineralRegistry;
import spaceinc.items.ShipInventory;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;
import spaceinc.world.StarSystem;

import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Shared set-up for the tests of drones, the fleet, refineries and factories.
 */
public final class AutomationKit {
    public static final float STEP = 0.05f;

    private AutomationKit() {}

    /** A new game in Sol with the bodies in place and the camera looking at the ship. */
    public static GameState game() {
        GameState s = TestGames.sol();
        s.starSystem.update(0f);
        s.camera.update(10f, s.ship.position, (float) s.winWidth / s.winHeight);
        return s;
    }

    /** Puts a drone of this type into space beside the ship. */
    public static Drone drone(GameState s, String type) {
        Drone d = new Drone(s.nextDroneId++, DroneType.find(type), s.currentSystemId,
            new Vector3f(s.ship.position).add(2f, 0f, 0f));
        s.deployedDrones.add(d);
        return d;
    }

    /** Lets the drones work for a while. The ship stays where it is. */
    public static void fly(GameState s, double seconds) {
        for (long i = 0; i < Math.round(seconds / STEP); i++) {
            s.starSystem.update(STEP);
            DroneController.updateDrones(s, STEP);
        }
    }

    /** Flies until the condition holds; false if it still does not after the time limit. */
    public static boolean flyUntil(GameState s, double limit, BooleanSupplier done) {
        for (long i = 0; i < Math.round(limit / STEP); i++) {
            if (done.getAsBoolean()) return true;
            fly(s, STEP);
        }
        return done.getAsBoolean();
    }

    /** A target that stays still, offering these deposits. */
    public static TargetInfo rock(String name, Vector3f at, List<MineralRegistry.OreDeposit> deposits) {
        return new TargetInfo(name, "TEST ROCK", deposits, "UNCLAIMED", 1f, () -> at);
    }

    public static MineralRegistry.OreDeposit deposit(String oreKey, int percent) {
        return new MineralRegistry.OreDeposit(MineralRegistry.requireOre(oreKey), percent, 50);
    }

    public static ShipInventory.ItemSpec item(String id) {
        ShipInventory.ItemSpec spec = ItemCatalog.get().items.get(id);
        if (spec == null) throw new AssertionError("No item " + id);
        return spec;
    }

    /** Empties an inventory and gives it room for anything a test might put in it. */
    public static ShipInventory roomy(ShipInventory inv) {
        inv.items.clear();
        inv.maxMassKg = 1e9;
        inv.maxVolumeM3 = 1e9;
        return inv;
    }

    /** Leaves no weight to spare in an inventory. */
    public static void fill(ShipInventory inv) {
        inv.maxMassKg = inv.getUsedMassKg();
    }

    /** All units of items of one category, such as ORE or SUBCOMPONENT. */
    public static int unitsOfKind(ShipInventory inv, String kind) {
        return inv.items.stream().filter(i -> i.kind.equals(kind)).mapToInt(i -> i.count).sum();
    }

    public static StarSystem.MarketStation market(GameState s) {
        return s.starSystem.marketStations.get(0);
    }

    /** A structure under construction this far along the x axis from the ship. */
    public static PlayerStructure structure(GameState s, StructureType type, float distance) {
        PlayerStructure ps = new PlayerStructure("PSTRUCT_" + s.nextStructureId++, s.currentSystemId, type,
            new Vector3f(s.ship.position).add(distance, 0f, 0f));
        s.playerStructures.add(ps);
        return ps;
    }

    /** Runs something as if config set economy.refinery.maxRefineries to this. */
    public static void withRefineryLimit(int max, Runnable body) {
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

    public static float midX(WindowRect area) {
        return area.x() + area.width() * 0.5f;
    }

    public static float midY(WindowRect area) {
        return area.y() + area.height() * 0.5f;
    }

    /** Where on screen the camera shows this point in space. */
    public static HudOverlay.Pos onScreen(GameState s, Vector3f point) {
        Vector4f clip = new Vector4f(point, 1f).mul(s.camera.getView()).mul(s.camera.getProjection());
        return new HudOverlay.Pos((clip.x / clip.w + 1f) * 0.5f * s.winWidth,
            (1f - clip.y / clip.w) * 0.5f * s.winHeight);
    }
}
