package spaceinc.config;

/**
 * Two small tours for tests, read as config/tours/*.yaml would be: an induction of two steps,
 * FLIGHT and MAP, where MAP is only for a player with 500 CR, and a LATER tour offered after
 * it to a player with 1000 CR who has found a fabrication yard, or who has placed a proto
 * structure. Both leave the homework BUILD SOMETHING, done when a structure is complete.
 */
public final class TestTours {
    private TestTours() {}

    public static InductionRules induction() {
        return InductionConfigLoaderTest.read(InductionConfigLoaderTest.INDUCTION);
    }

    public static InductionRules later() {
        return InductionConfigLoaderTest.read(InductionConfigLoaderTest.LATER);
    }
}
