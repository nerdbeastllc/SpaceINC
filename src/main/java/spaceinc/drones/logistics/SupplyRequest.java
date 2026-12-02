package spaceinc.drones.logistics;

/**
 * A factory's need for one item: how much it wants in its hangar, how much is there,
 * and how much logistics drones are already bringing.
 *
 * @param openSince game time the factory first fell short of the item, for first-come ordering
 */
public record SupplyRequest(String siteId, String itemId, int target, int stock, int inbound, double openSince) {

    /** Units nobody is bringing yet. */
    public int shortfall() {
        return Math.max(0, target - stock - inbound);
    }

    /** True while the hangar holds less than the factory wants, even if drones are on the way. */
    boolean isOpen() {
        return stock < target;
    }
}
