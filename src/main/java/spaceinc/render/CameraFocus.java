package spaceinc.render;

import spaceinc.drones.Drone;
import spaceinc.game.TargetInfo;
import spaceinc.ship.Ship;
import spaceinc.world.StarSystem;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * What the camera is centred on: the player's ship, unless the player chooses to
 * look at something else. The zoom used on the ship is restored on the way back.
 */
public final class CameraFocus {
    private final IsometricCamera camera;
    /** Null while the camera is on the ship. */
    private TargetInfo viewed;
    private float shipZoom;

    public CameraFocus(IsometricCamera camera) {
        this.camera = camera;
    }

    public boolean isOnShip() {
        return viewed == null;
    }

    /** True if the camera is centred on the object at this position. */
    public boolean isViewing(Vector3f position) {
        return viewed != null && viewed.getPosition().distanceSquared(position) < 1e-4f;
    }

    public String name() {
        return viewed == null ? "PLAYER CORVETTE" : viewed.name;
    }

    public Vector3f position(Ship ship) {
        return viewed == null ? ship.position : viewed.getPosition();
    }

    /** Centres on an object, zoomed to suit its size. */
    public void lookAt(TargetInfo target) {
        if (viewed == null) shipZoom = camera.getZoom();
        viewed = target;
        camera.frame(target.radius);
    }

    public void returnToShip() {
        if (viewed == null) return;
        viewed = null;
        camera.restoreZoom(shipZoom);
    }

    /** Goes back to the ship if the camera was following a drone that no longer exists. */
    public void release(Drone drone) {
        if (viewed != null && viewed.drone == drone) returnToShip();
    }

    /** Steps through the ship, then the system's stars, then its planets. */
    public void cycle(StarSystem system, int direction) {
        List<TargetInfo> others = new ArrayList<>();
        system.stars.forEach(star -> others.add(system.describe(star)));
        system.planets.forEach(planet -> others.add(system.describe(planet)));

        // Stop 0 is the ship, so the other objects are numbered from 1.
        int current = 0;
        for (int i = 0; i < others.size(); i++) {
            if (isViewing(others.get(i).getPosition())) current = i + 1;
        }
        int next = Math.floorMod(current + direction, others.size() + 1);
        if (next == 0) returnToShip();
        else lookAt(others.get(next - 1));
    }
}
