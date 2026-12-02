package spaceinc.combat.hostiles;

import spaceinc.combat.CombatTarget;
import spaceinc.combat.Hitpoints;
import spaceinc.combat.weapons.WeaponMount;
import spaceinc.combat.weapons.WeaponSpec;
import spaceinc.config.FrontierRules;
import spaceinc.config.HostileRules;
import spaceinc.config.ItemCatalog;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A faction's armed base in a lawless system: shielded, gunned, and guarded by a warlord
 * that comes out when the ship draws near. The system's raids are launched from it.
 */
public final class Outpost implements CombatTarget {
    static final float SIGNATURE = 10f;
    static final float RADIUS = 6f;
    private static final Vector3f STILL = new Vector3f();

    final String systemId;
    public final HostileRules.Faction faction;
    private final Vector3f position;
    private final Hitpoints hitpoints = new Hitpoints();
    final List<WeaponMount> mounts = new ArrayList<>();
    /** Set once its warlord has come out. */
    public boolean warlordCalled;

    Outpost(String systemId, HostileRules.Faction faction, Vector3f at) {
        this.systemId = systemId;
        this.faction = faction;
        this.position = new Vector3f(at);
        for (String gun : FrontierRules.get().outpost().guns()) {
            WeaponSpec weapon = ItemCatalog.get().weapons.get(gun);
            if (weapon != null) mounts.add(new WeaponMount(weapon, weapon.cooldown()));
        }
    }

    @Override public String name() { return (faction.prefix().isEmpty() ? faction.name() : faction.prefix()) + " OUTPOST"; }
    @Override public Vector3f position() { return position; }
    @Override public Vector3f velocity() { return STILL; }
    @Override public float signature() { return SIGNATURE; }
    @Override public float radius() { return RADIUS; }
    @Override public Hitpoints hitpoints() { return hitpoints; }
    @Override public Hitpoints.Capacity capacity() { return FrontierRules.get().outpost().capacity(); }
    @Override public String category() { return "OUTPOST // ARMED, GUARDED BY A WARLORD"; }
    @Override public String faction() { return faction.name(); }
    @Override public boolean isHostile() { return true; }

    /** The furthest its guns reach. */
    double reach() {
        return mounts.stream().mapToDouble(m -> m.weapon.range()).max().orElse(0.0);
    }
}
