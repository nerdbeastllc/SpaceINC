package spaceinc.structures;

import spaceinc.combat.Hitpoints;
import spaceinc.combat.defence.StructureRepairs;
import spaceinc.combat.weapons.ShipWeapons;
import spaceinc.config.StructureCombatRules;
import spaceinc.items.ShipInventory;
import spaceinc.ship.ShipFitting;

import org.joml.Vector3f;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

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
    /** Damage to its shield and hull; one under construction cannot be hit. */
    public final Hitpoints hitpoints = new Hitpoints();
    /** Out of action since its hull was lost, until builders mend it. */
    public boolean offline;
    /** Parts builders still have to bring to mend it; empty when no repair is under way. */
    public final Map<String, Integer> repairRemaining = new LinkedHashMap<>();
    /** The weapon mods fitted to a weapon battery; other structures have no slots. */
    public final ShipFitting guns;
    /** The fitted weapons' mounts and their cooldowns; never saved. */
    public final ShipWeapons mounts = new ShipWeapons(new Random());
    /** For an outpost, the planet or moon it is built on; null for a structure in space. */
    public String body;
    /** For an outpost, where on its body it sits: the angle round from +x, in radians. */
    public float bodyAngle;
    /** For an outpost, the items it produces, by share. */
    public final Map<String, Integer> yields = new LinkedHashMap<>();
    /** For an outpost, how fast its body's ore comes out for its purity, fixed when it is placed. */
    public double yieldFactor = 1.0;
    /** For an outpost, part of a unit already produced. */
    public double produced;
    /** For an outpost, units produced so far, which picks the next item. */
    public long made;
    /** For a settlement, its people: level, mood and needs; null for anything else. */
    public Settlement settlement;
    /** For a jump gate, the system its far end is in; null for anything else. */
    public String gateTo;

    public PlayerStructure(String id, String systemId, StructureType type, Vector3f position) {
        this.id = id;
        this.systemId = systemId;
        this.type = type;
        this.position.set(position);
        int slots = type == StructureType.WEAPON_BATTERY ? StructureCombatRules.get().battery().weaponSlots() : 0;
        this.guns = new ShipFitting(slots, 0, 0, 0);
    }

    public Hitpoints.Capacity capacity() {
        return StructureCombatRules.get().of(type);
    }

    /** Finished and not knocked out: it stores, builds, refines and fires. */
    public boolean isWorking() {
        return !proto && !offline;
    }

    /** True while builders have parts to bring: to finish it, or to mend it. */
    public boolean needsParts() {
        return proto || !repairRemaining.isEmpty();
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

    /** Units of a part still to bring: to finish it while under construction, else to mend it. */
    public int remainingFor(String itemId) {
        if (!proto) return repairRemaining.getOrDefault(itemId, 0);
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
        if (!proto) {
            StructureRepairs.mend(this, itemId, qty);
            return;
        }
        if (qty <= 0) return;
        int take = Math.min(qty, remainingFor(itemId));
        if (take > 0) delivered.merge(itemId, take, Integer::sum);
        if (totalDelivered() >= totalRequired()) {
            proto = false;
        }
    }
}
