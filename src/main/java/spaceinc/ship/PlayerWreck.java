package spaceinc.ship;

import spaceinc.combat.Wreck;
import spaceinc.game.TargetInfo;
import spaceinc.items.ShipInventory;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * What is left where the player's ship was disabled: the cargo the tow crew would not take.
 * Flying back within reach pulls it aboard, until it drifts away.
 */
public final class PlayerWreck {
    public static final String NAME = "YOUR WRECK";
    /** Km from the ship within which its cargo is pulled aboard. */
    static final float REACH = 15f;

    public final String systemId;
    public final Vector3f position;
    public final List<ShipInventory.CargoItem> cargo;
    /** Play time, in seconds, at which it drifts away. */
    public final double expiresAt;

    public PlayerWreck(String systemId, Vector3f position, List<ShipInventory.CargoItem> cargo, double expiresAt) {
        this.systemId = systemId;
        this.position = new Vector3f(position);
        this.cargo = new ArrayList<>(cargo);
        this.expiresAt = expiresAt;
    }

    boolean isGone(double playSeconds) {
        return cargo.isEmpty() || playSeconds >= expiresAt;
    }

    public int units() {
        return cargo.stream().mapToInt(c -> c.count).sum();
    }

    /** Moves into the hold every stack that fits. @return the units moved */
    int unloadInto(ShipInventory hold) {
        int moved = 0;
        var it = cargo.iterator();
        while (it.hasNext()) {
            ShipInventory.CargoItem item = it.next();
            if (!hold.addOrStack(item.spec, item.count)) continue;
            moved += item.count;
            it.remove();
        }
        return moved;
    }

    public TargetInfo toTarget() {
        return new TargetInfo(NAME, "YOUR CARGO // FLY WITHIN " + (int) REACH + " KM",
            java.util.Collections.emptyList(), "PLAYER FLEET", Wreck.RADIUS, () -> position);
    }
}
