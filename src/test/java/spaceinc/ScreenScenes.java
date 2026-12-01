package spaceinc;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * Situations for the screen tests: things placed in a game, and where they appear.
 */
final class ScreenScenes {
    /** A place well away from every body in a system, where only what a test puts is seen. */
    static final Vector3f EMPTY_SPACE = new Vector3f(0f, 40_000f, 0f);

    private ScreenScenes() {}

    static StarSystem.MarketStation station(GameState s) {
        return s.starSystem.marketStations.stream().filter(st -> !st.isFactory).findFirst().orElseThrow();
    }

    static StarSystem.MarketStation factoryStation(GameState s) {
        return s.starSystem.marketStations.stream().filter(st -> st.isFactory).findFirst().orElseThrow();
    }

    /** Moves the ship close enough to a station to move cargo. */
    static StarSystem.MarketStation dockAt(GameState s, StarSystem.MarketStation station) {
        s.ship.position.set(station.position).add(0f, 0f, 5f);
        s.activeStation = station;
        return station;
    }

    /** A drone of this kind ("MINING", "BUILDER" or "COMBAT") beside the ship. */
    static Drone drone(GameState s, String type) {
        Drone d = new Drone(s.nextDroneId++, DroneType.find(type), s.currentSystemId,
            new Vector3f(s.ship.position).add(4f, 0f, 0f));
        s.deployedDrones.add(d);
        return d;
    }

    static PlayerStructure structure(GameState s, StructureType type, boolean finished) {
        PlayerStructure ps = new PlayerStructure("PSTRUCT_" + s.nextStructureId++, s.currentSystemId, type,
            new Vector3f(s.ship.position).add(15f, 0f, 0f));
        ps.proto = !finished;
        s.playerStructures.add(ps);
        return ps;
    }

    /** Takes everything out of a hold. */
    static ShipInventory emptied(ShipInventory inventory) {
        inventory.items.clear();
        inventory.selectedItem = null;
        return inventory;
    }

    static ShipInventory.CargoItem item(ShipInventory inventory, String itemId) {
        return inventory.items.stream().filter(i -> i.id.equals(itemId)).findFirst()
            .orElseThrow(() -> new AssertionError("No " + itemId + " in " + inventory.items));
    }

    /** Puts an item in the given slot of an empty hold. */
    static ShipInventory.CargoItem put(ShipInventory inventory, String itemId, int count) {
        TestGames.give(inventory, itemId, count);
        return item(inventory, itemId);
    }

    /** Brings the camera to rest looking at this point. */
    static void aim(GameState s, Vector3f point) {
        s.camera.update(30f, point, (float) s.winWidth / s.winHeight);
    }

    /** Where a point in space appears on screen, in window pixels. */
    static HudOverlay.Pos onScreen(GameState s, Vector3f point) {
        Matrix4f toClip = new Matrix4f(s.camera.getProjection()).mul(s.camera.getView());
        Vector4f clip = new Vector4f(point, 1f).mul(toClip);
        return new HudOverlay.Pos((clip.x / clip.w + 1f) * 0.5f * s.winWidth,
            (1f - clip.y / clip.w) * 0.5f * s.winHeight);
    }
}
