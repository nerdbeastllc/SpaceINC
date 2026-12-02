package spaceinc.items;

/**
 * A refinery modification definition loaded from config/items.yaml. It is placed in a
 * Modifier node wired to a refinery and changes how that refinery works.
 */
public record RefineryModSpec(ShipInventory.ItemSpec item, Effect effect, double multiplier, String summary) {

    /** What a refinery modification changes; the multiplier applies to that one thing. */
    public enum Effect {
        /** Multiplies how fast a refining cycle runs. */
        SPEED,
        /** Multiplies the units of each element a cycle yields. */
        YIELD,
        /** Multiplies the credits a cycle costs. */
        COST
    }

    /** The multiplier this mod gives to the one thing it changes, and 1 to everything else. */
    public double multiplierFor(Effect changed) {
        return effect == changed ? multiplier : 1.0;
    }
}
