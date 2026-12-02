package spaceinc;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Goods a raider took from the player's structures. They go back where they came from
 * when it is destroyed, or to the ship if that structure is gone or full; a raider that
 * gets away keeps them.
 */
final class StolenGoods {
    /** Separates the structure id from the item id in a saved key. */
    private static final char SEPARATOR = '/';

    /** Where the goods came from, and what they are. */
    record Haul(String structureId, String itemId) {}

    private final Map<Haul, Integer> taken = new LinkedHashMap<>();

    void take(String structureId, String itemId, int count) {
        if (count > 0) taken.merge(new Haul(structureId, itemId), count, Integer::sum);
    }

    boolean isEmpty() {
        return taken.isEmpty();
    }

    int units() {
        return taken.values().stream().mapToInt(Integer::intValue).sum();
    }

    /**
     * Puts everything back, in its structure if it is still here with room, else in the ship.
     *
     * @return the units returned
     */
    int giveBack(GameState s) {
        int returned = 0;
        for (Map.Entry<Haul, Integer> entry : taken.entrySet()) {
            ShipInventory.ItemSpec spec = ItemCatalog.get().items.get(entry.getKey().itemId());
            if (spec != null && store(s, entry.getKey().structureId(), spec, entry.getValue())) {
                returned += entry.getValue();
            }
        }
        taken.clear();
        return returned;
    }

    private static boolean store(GameState s, String structureId, ShipInventory.ItemSpec spec, int count) {
        for (PlayerStructure ps : s.playerStructures) {
            if (ps.id.equals(structureId) && ps.inventory.addOrStack(spec, count)) return true;
        }
        return s.ship.inventory.addOrStack(spec, count);
    }

    /** For a save: "structure id/item id" to units. */
    Map<String, Integer> toSave() {
        Map<String, Integer> saved = new LinkedHashMap<>();
        taken.forEach((haul, count) -> saved.put(haul.structureId() + SEPARATOR + haul.itemId(), count));
        return saved;
    }

    /** Takes back what a save holds; keys without a separator are skipped. */
    void restore(Map<String, Integer> saved) {
        taken.clear();
        saved.forEach((key, count) -> {
            int at = key.lastIndexOf(SEPARATOR);
            if (at > 0) take(key.substring(0, at), key.substring(at + 1), count);
        });
    }
}
