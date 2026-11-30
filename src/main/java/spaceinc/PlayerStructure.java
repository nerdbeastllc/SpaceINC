package spaceinc;

import org.joml.Vector3f;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Static player-built structure anchored in space (proto while under construction, then operational).
 */
public class PlayerStructure {
    public final String id;
    public final String systemId;
    public final StructureType type;
    public final Vector3f position = new Vector3f();
    public boolean proto = true;
    public final Map<String, Integer> delivered = new LinkedHashMap<>();
    public final ShipInventory inventory = new ShipInventory(500_000.0, 250_000.0, false);

    public PlayerStructure(String id, String systemId, StructureType type, Vector3f position) {
        this.id = id;
        this.systemId = systemId;
        this.type = type;
        this.position.set(position);
    }

    public int totalRequired() {
        int sum = 0;
        for (int req : type.cost.values()) sum += req;
        return sum;
    }

    public int totalDelivered() {
        int sum = 0;
        for (Map.Entry<String, Integer> e : type.cost.entrySet()) {
            sum += Math.min(e.getValue(), delivered.getOrDefault(e.getKey(), 0));
        }
        return sum;
    }

    public float completionFraction() {
        int req = totalRequired();
        return (req <= 0) ? 1.0f : Math.min(1.0f, (float) totalDelivered() / req);
    }

    public int remainingFor(String itemId) {
        int req = type.cost.getOrDefault(itemId, 0);
        return Math.max(0, req - delivered.getOrDefault(itemId, 0));
    }

    public String nextNeededItemId() {
        for (String itemId : type.cost.keySet()) {
            if (remainingFor(itemId) > 0) return itemId;
        }
        return null;
    }

    public void deliver(String itemId, int qty) {
        if (!proto || qty <= 0) return;
        int take = Math.min(qty, remainingFor(itemId));
        if (take > 0) delivered.merge(itemId, take, Integer::sum);
        if (totalDelivered() >= totalRequired()) {
            proto = false;
        }
    }
}
