package spaceinc.items;

import spaceinc.config.ItemCatalog;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ShipInventory {
    public static final int COLS = 6;
    public static final int ROWS = 12;
    public static final int VISIBLE_ROWS = 3;

    public static class ItemSpec {
        public final String id;
        public final String name;
        public final String shortCode;
        public final String kind;
        public final boolean stackable;
        public final double unitMassKg;
        public final double unitVolumeM3;

        public ItemSpec(String id, String name, String shortCode, String kind,
                        boolean stackable, double unitMassKg, double unitVolumeM3) {
            this.id = id;
            this.name = name;
            this.shortCode = shortCode;
            this.kind = kind;
            this.stackable = stackable;
            this.unitMassKg = unitMassKg;
            this.unitVolumeM3 = unitVolumeM3;
        }
    }

    public static class CargoItem {
        public final ItemSpec spec;
        public final String id;
        public final String name;
        public final String shortCode;
        public final String kind;
        public int count;
        public final boolean stackable;
        public final double unitMassKg;
        public final double unitVolumeM3;
        public int gridCol;
        public int gridRow;

        public CargoItem(ItemSpec spec, int count, int gridCol, int gridRow) {
            this.spec = spec;
            this.id = spec.id;
            this.name = spec.name;
            this.shortCode = spec.shortCode;
            this.kind = spec.kind;
            this.count = count;
            this.stackable = spec.stackable;
            this.unitMassKg = spec.unitMassKg;
            this.unitVolumeM3 = spec.unitVolumeM3;
            this.gridCol = gridCol;
            this.gridRow = gridRow;
        }

        public double getTotalMassKg() {
            return count * unitMassKg;
        }

        public double getTotalVolumeM3() {
            return count * unitVolumeM3;
        }
    }

    /** One stack of the cargo a new ship starts with. */
    public static final class StarterStack {
        public final ItemSpec item;
        public final int count;
        public final int col;
        public final int row;

        public StarterStack(ItemSpec item, int count, int col, int row) {
            this.item = item;
            this.count = count;
            this.col = col;
            this.row = row;
        }

        public boolean fitsGridBeside(List<StarterStack> others) {
            return isInsideGrid(col, row) && others.stream().noneMatch(o -> o.col == col && o.row == row);
        }
    }

    public final double baseMaxMassKg;
    public final double baseMaxVolumeM3;
    public double maxMassKg;
    public double maxVolumeM3;
    public final List<CargoItem> items = new ArrayList<>();
    public CargoItem selectedItem = null;
    public int scrollRow = 0;

    public ShipInventory() {
        this(500.0, 250.0, true);
    }

    public ShipInventory(double maxMassKg, double maxVolumeM3, boolean populateStarterCargo) {
        this.baseMaxMassKg = maxMassKg;
        this.baseMaxVolumeM3 = maxVolumeM3;
        this.maxMassKg = maxMassKg;
        this.maxVolumeM3 = maxVolumeM3;
        if (populateStarterCargo) addStarterCargo();
    }

    public void setCapacityBonus(double bonusMassKg, double bonusVolumeM3) {
        this.maxMassKg = baseMaxMassKg + bonusMassKg;
        this.maxVolumeM3 = baseMaxVolumeM3 + bonusVolumeM3;
    }

    private void addStarterCargo() {
        for (StarterStack stack : ItemCatalog.get().starterCargo) {
            items.add(new CargoItem(stack.item, stack.count, stack.col, stack.row));
        }
    }

    public boolean canFit(double addMassKg, double addVolumeM3) {
        return getUsedMassKg() + addMassKg <= maxMassKg + 1e-6
            && getUsedVolumeM3() + addVolumeM3 <= maxVolumeM3 + 1e-6;
    }

    /** True if this many of the item would go in, for weight, space and a slot. */
    public boolean canAccept(ItemSpec spec, int count) {
        return count > 0 && canFit(count * spec.unitMassKg, count * spec.unitVolumeM3)
            && (stackOf(spec) != null || findFirstEmptySlot() != null);
    }

    public boolean addOrStack(ItemSpec spec, int count) {
        if (!canAccept(spec, count)) return false;
        CargoItem stack = stackOf(spec);
        if (stack != null) {
            stack.count += count;
            return true;
        }
        int[] empty = findFirstEmptySlot();
        items.add(new CargoItem(spec, count, empty[0], empty[1]));
        return true;
    }

    /** Adds every one of these items, or none of them if they do not all fit together. */
    public boolean addOrStackAll(Map<ItemSpec, Integer> additions) {
        double mass = 0.0;
        double volume = 0.0;
        int newStacks = 0;
        for (Map.Entry<ItemSpec, Integer> addition : additions.entrySet()) {
            mass += addition.getValue() * addition.getKey().unitMassKg;
            volume += addition.getValue() * addition.getKey().unitVolumeM3;
            if (stackOf(addition.getKey()) == null) newStacks++;
        }
        if (!canFit(mass, volume) || newStacks > countEmptySlots()) return false;
        additions.forEach(this::addOrStack);
        return true;
    }

    private int countEmptySlots() {
        int empty = 0;
        for (int slot = 0; slot < COLS * ROWS; slot++) {
            if (getItemAt(slot % COLS, slot / COLS) == null) empty++;
        }
        return empty;
    }

    /**
     * Returns units taken from a stack, even if the stack has since been used up and left
     * the inventory. Room is not checked, because the units were here already.
     */
    public void putBack(CargoItem stack, int units) {
        if (units <= 0) return;
        CargoItem home = items.contains(stack) ? stack : null;
        if (home == null && stack.stackable) home = stackOf(stack.spec);
        if (home != null) {
            home.count += units;
            return;
        }
        restore(stack, units);
    }

    /** Puts a used-up stack back, in its old slot if that is still free. */
    private void restore(CargoItem stack, int units) {
        stack.count = Math.max(0, stack.count) + units;
        int[] empty = findFirstEmptySlot();
        if (getItemAt(stack.gridCol, stack.gridRow) != null && empty != null) {
            stack.gridCol = empty[0];
            stack.gridRow = empty[1];
        }
        items.add(stack);
    }

    /** The stack more of this item would join, or null if it needs a slot of its own. */
    private CargoItem stackOf(ItemSpec spec) {
        for (CargoItem item : items) {
            if (item.stackable && item.id.equals(spec.id)) return item;
        }
        return null;
    }

    public void removeUnits(CargoItem item, int count) {
        if (item == null || count <= 0) return;
        item.count -= count;
        if (item.count <= 0) {
            items.remove(item);
            if (selectedItem == item) selectedItem = null;
        }
    }

    public CargoItem getItemAt(int col, int row) {
        for (CargoItem item : items) {
            if (item.gridCol == col && item.gridRow == row) return item;
        }
        return null;
    }

    public int[] findFirstEmptySlot() {
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                if (getItemAt(c, r) == null) return new int[]{c, r};
            }
        }
        return null;
    }

    public CargoItem detachSplit(CargoItem source, int takeCount) {
        if (!canSplit(source)) return null;
        int amount = Math.max(1, Math.min(source.count - 1, takeCount));
        source.count -= amount;
        return new CargoItem(source.spec, amount, source.gridCol, source.gridRow);
    }

    private static boolean canSplit(CargoItem source) {
        return source != null && source.stackable && source.count > 1;
    }

    public void dropSplitItem(CargoItem split, CargoItem source, int targetCol, int targetRow) {
        if (!isInsideGrid(targetCol, targetRow)) {
            putBack(source, split.count);
            return;
        }
        CargoItem occupant = getItemAt(targetCol, targetRow);
        if (occupant == null) {
            split.gridCol = targetCol;
            split.gridRow = targetRow;
            items.add(split);
            selectedItem = split;
            return;
        }
        if (canStackWith(occupant, split)) {
            occupant.count += split.count;
            selectedItem = occupant;
            return;
        }
        putBack(source, split.count);
    }

    public void moveItemTo(CargoItem item, int targetCol, int targetRow) {
        if (!isInsideGrid(targetCol, targetRow)) return;
        if (item.gridCol == targetCol && item.gridRow == targetRow) return;

        CargoItem occupant = getItemAt(targetCol, targetRow);
        if (occupant == null) {
            item.gridCol = targetCol;
            item.gridRow = targetRow;
            return;
        }
        if (occupant != item && canStackWith(occupant, item)) {
            occupant.count += item.count;
            items.remove(item);
            if (selectedItem == item) selectedItem = occupant;
            return;
        }
        swapSlots(item, occupant);
    }

    private static boolean canStackWith(CargoItem a, CargoItem b) {
        return a.stackable && a.id.equals(b.id);
    }

    private static void swapSlots(CargoItem a, CargoItem b) {
        int oldCol = a.gridCol;
        int oldRow = a.gridRow;
        a.gridCol = b.gridCol;
        a.gridRow = b.gridRow;
        b.gridCol = oldCol;
        b.gridRow = oldRow;
    }

    private static boolean isInsideGrid(int col, int row) {
        return col >= 0 && col < COLS && row >= 0 && row < ROWS;
    }

    public double getUsedMassKg() {
        double sum = 0.0;
        for (CargoItem item : items) sum += item.getTotalMassKg();
        return sum;
    }

    public double getUsedVolumeM3() {
        double sum = 0.0;
        for (CargoItem item : items) sum += item.getTotalVolumeM3();
        return sum;
    }
}
