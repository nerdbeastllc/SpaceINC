package spaceinc;

/**
 * The two ways to reach another system: flying through a jump gate, which costs nothing
 * beyond getting there, or the ship's jump drive, which empties the xenon tank.
 */
final class JumpController {
    private JumpController() {}

    /** Distance from the ship to the surface of the selected jump gate, in km. */
    static float gateGap(GameState s) {
        return s.ship.position.distance(s.selectedTarget.getPosition()) - s.selectedTarget.radius;
    }

    static boolean isAtSelectedGate(GameState s) {
        return gateGap(s) <= ItemCatalog.get().survival.gateRange();
    }

    /** Uses the gate the player has selected, if the ship is at it. */
    static void useSelectedGate(GameState s) {
        if (!isAtSelectedGate(s)) {
            s.setStatus(String.format("TOO FAR FROM THE GATE: %.0f KM. FLY TO IT OR USE THE XENON DRIVE", gateGap(s)));
            return;
        }
        s.jumpToSystem(s.galaxyMap.findById(s.selectedTarget.jumpTargetSystemId));
    }

    /** Why the drive cannot jump to a system now, or null when it can. */
    static String driveRefusal(GameState s, GalaxyMap.SystemNode destination) {
        if (destination.id.equals(s.currentSystemId)) return "ALREADY IN THE " + destination.name.replaceFirst(" SYSTEM$", "") + " SYSTEM";
        if (!s.ship.tanks.isFull(ShipTanks.Tank.XENON)) return "THE JUMP DRIVE NEEDS A FULL XENON TANK";
        return null;
    }

    /**
     * Jumps with the drive. A jump to a system without gates or stations, with no spare
     * xenon to get back, has to be asked for twice.
     *
     * @return true if the ship jumped
     */
    static boolean useDrive(GameState s, GalaxyMap.SystemNode destination) {
        String refusal = driveRefusal(s, destination);
        if (refusal != null) {
            s.setStatus(refusal);
            return false;
        }
        if (isOneWay(s, destination) && !destination.id.equals(s.unconfirmedJumpId)) {
            s.unconfirmedJumpId = destination.id;
            s.setStatus("NO SPARE XENON TO LEAVE " + destination.name + ". CLICK AGAIN TO JUMP");
            return false;
        }
        s.ship.tanks.setLevel(ShipTanks.Tank.XENON, 0.0);
        s.jumpToSystem(destination);
        return true;
    }

    private static boolean isOneWay(GameState s, GalaxyMap.SystemNode destination) {
        return !destination.isCoreFederation
            && ShipTanks.spareUnits(ShipTanks.Tank.XENON, s.ship.inventory) == 0;
    }
}
