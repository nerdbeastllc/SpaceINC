package spaceinc.combat;

import spaceinc.game.TargetInfo;
import spaceinc.items.MineralRegistry;

import org.joml.Vector3f;

import java.util.List;

/**
 * What is left of something destroyed: salvage for mining drones to strip, until it is
 * stripped bare or drifts away.
 */
public final class Wreck {
    public static final String NAME_PREFIX = "WRECK-";
    public static final float RADIUS = 1.4f;
    /** How pure the salvage is, as a deposit's purity. */
    static final int PURITY = 60;

    public final int id;
    public final String systemId;
    public final String name;
    public final Vector3f position;
    private int salvage;
    /** Play time, in seconds, at which it drifts away. */
    public final double expiresAt;

    /** Where the wreck lies and what it was. */
    public record Site(String systemId, Vector3f position, String what) {}

    public Wreck(int id, Site site, int salvage, double expiresAt) {
        this.id = id;
        this.systemId = site.systemId();
        this.name = NAME_PREFIX + id + " " + site.what();
        this.position = new Vector3f(site.position());
        this.salvage = Math.max(0, salvage);
        this.expiresAt = expiresAt;
    }

    public int salvage() {
        return salvage;
    }

    /** What the wreck was, without its number. */
    public String what() {
        return name.substring(name.indexOf(' ') + 1);
    }

    /** Takes one unit of salvage. @return false once there is none left */
    public boolean takeUnit() {
        if (salvage <= 0) return false;
        salvage--;
        return true;
    }

    boolean isGone(double playSeconds) {
        return salvage <= 0 || playSeconds >= expiresAt;
    }

    List<MineralRegistry.OreDeposit> deposits() {
        return List.of(new MineralRegistry.OreDeposit(MineralRegistry.requireOre("SALVAGE"), 100, PURITY));
    }

    /** The wreck as something to select, with its salvage for mining drones. */
    public TargetInfo toTarget() {
        TargetInfo info = new TargetInfo(name, "SALVAGEABLE WRECK", deposits(), "DERELICT", RADIUS, () -> position);
        info.takeUnit = this::takeUnit;
        return info;
    }
}
