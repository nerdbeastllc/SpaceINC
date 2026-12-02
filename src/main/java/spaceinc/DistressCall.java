package spaceinc;

/**
 * A raid on the player's structures in a system the player is not in. The player has a few
 * minutes of play to get there; after that the fight happens without them.
 */
final class DistressCall {
    final String systemId;
    /** The key of the faction raiding. */
    final String faction;
    /** Points the raid is bought with. */
    final double budget;
    /** Seconds of play left to arrive. */
    double secondsLeft;

    DistressCall(String systemId, String faction, double budget, double secondsLeft) {
        this.systemId = systemId;
        this.faction = faction;
        this.budget = budget;
        this.secondsLeft = secondsLeft;
    }

    /** "DISTRESS: VEGA STRUCTURES UNDER ATTACK 2:41". */
    String text(GameState s) {
        long seconds = (long) Math.ceil(Math.max(0.0, secondsLeft));
        return String.format("DISTRESS: %s STRUCTURES UNDER ATTACK %d:%02d", systemName(s, systemId), seconds / 60, seconds % 60);
    }

    /** A system's name without " SYSTEM". */
    static String systemName(GameState s, String systemId) {
        GalaxyMap.SystemNode node = s.galaxyMap.findById(systemId);
        return node == null ? systemId : node.name.replaceFirst(" SYSTEM$", "");
    }
}
