package spaceinc.ship;

import spaceinc.items.ModSlotType;
import spaceinc.items.ModSpec;

import java.util.EnumMap;
import java.util.Map;

/**
 * Categorized ship modification slots. Slot counts vary per ship hull.
 */
public class ShipFitting {
    private final Map<ModSlotType, ModSpec[]> slots = new EnumMap<>(ModSlotType.class);

    public ShipFitting(int weaponSlots, int shieldSlots, int propulsionSlots, int utilitySlots) {
        slots.put(ModSlotType.WEAPON, new ModSpec[weaponSlots]);
        slots.put(ModSlotType.SHIELD, new ModSpec[shieldSlots]);
        slots.put(ModSlotType.PROPULSION, new ModSpec[propulsionSlots]);
        slots.put(ModSlotType.UTILITY, new ModSpec[utilitySlots]);
    }

    public int slotCount(ModSlotType type) {
        ModSpec[] arr = slots.get(type);
        return (arr != null) ? arr.length : 0;
    }

    public ModSpec get(ModSlotType type, int index) {
        ModSpec[] arr = slots.get(type);
        if (arr == null || index < 0 || index >= arr.length) return null;
        return arr[index];
    }

    public boolean canFit(ModSlotType type, int index, ModSpec mod) {
        ModSpec[] arr = slots.get(type);
        return mod != null && mod.slotType() == type && arr != null && index >= 0 && index < arr.length;
    }

    public ModSpec fit(ModSlotType type, int index, ModSpec mod) {
        if (!canFit(type, index, mod)) return null;
        ModSpec[] arr = slots.get(type);
        ModSpec previous = arr[index];
        arr[index] = mod;
        return previous;
    }

    public ModSpec unfit(ModSlotType type, int index) {
        ModSpec[] arr = slots.get(type);
        if (arr == null || index < 0 || index >= arr.length) return null;
        ModSpec removed = arr[index];
        arr[index] = null;
        return removed;
    }

    public int findEmptySlot(ModSlotType type) {
        ModSpec[] arr = slots.get(type);
        if (arr == null) return -1;
        for (int i = 0; i < arr.length; i++) {
            if (arr[i] == null) return i;
        }
        return -1;
    }

    public double sumStat(String statKey) {
        double total = 0.0;
        for (ModSpec[] arr : slots.values()) {
            for (ModSpec mod : arr) {
                if (mod != null) total += mod.stat(statKey);
            }
        }
        return total;
    }

    /** Damage per second of every fitted weapon, if every shot hits. */
    public double weaponDps() {
        double total = 0.0;
        ModSpec[] arr = slots.get(ModSlotType.WEAPON);
        if (arr == null) return total;
        for (ModSpec mod : arr) {
            if (mod != null) total += mod.stat("damage") * mod.stat("fireRate");
        }
        return total;
    }

    public boolean hasShieldGenerator() {
        ModSpec[] arr = slots.get(ModSlotType.SHIELD);
        if (arr == null) return false;
        for (ModSpec mod : arr) {
            if (mod != null && mod.isShieldGenerator()) return true;
        }
        return false;
    }

    public int fittedCount(ModSlotType type) {
        ModSpec[] arr = slots.get(type);
        if (arr == null) return 0;
        int count = 0;
        for (ModSpec mod : arr) {
            if (mod != null) count++;
        }
        return count;
    }

    public void clear() {
        for (ModSpec[] arr : slots.values()) {
            java.util.Arrays.fill(arr, null);
        }
    }
}
