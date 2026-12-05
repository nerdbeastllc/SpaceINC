package spaceinc.game;

import spaceinc.combat.CombatTarget;
import spaceinc.drones.Drone;
import spaceinc.economy.MarketCatalog;
import spaceinc.items.MineralRegistry;
import spaceinc.items.ShipInventory;
import spaceinc.ship.Ship;
import spaceinc.structures.PlayerStructure;
import spaceinc.world.StarSystem;

import org.joml.Vector3f;

import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

public class TargetInfo {
    public final String name;
    public final String category;
    public final List<MineralRegistry.OreDeposit> deposits;
    public final String faction;
    public final float radius;
    public final String jumpTargetSystemId;
    public final StarSystem.MarketStation marketStation;
    public Drone drone;
    public PlayerStructure playerStructure;
    public boolean isPlayerShip;
    public ShipInventory.CargoItem cargoItem;
    /** An item a station sells, picked on its BUY terminal. */
    public MarketCatalog.MarketListing marketListing;
    /** Something weapons can lock onto, such as the training hulk. */
    public CombatTarget combatTarget;
    /** For a target that runs out, such as a wreck: takes one unit, or says there is none left. */
    public java.util.function.BooleanSupplier takeUnit;
    /** A point of interest, or the signal of one not yet identified. */
    public spaceinc.discovery.Site site;
    /** True for a planet or moon: it can be surveyed, and outposts built on it. */
    public boolean body;
    /** A ship on the company's side: a patrol cutter, an escort, a militia boat or a freighter. */
    public spaceinc.combat.allies.AlliedShip ally;
    /** A well: a jump gate can be built on it. */
    public spaceinc.config.WellRules.Well well;
    /** True for the Halcyon command relay at the Crab Pulsar. */
    public boolean relay;
    /** True for the eldest at WR-104, which can be looked at but not shot. */
    public boolean eldest;
    private final Supplier<Vector3f> positionSupplier;

    /** True for a combat wreck: a target with salvage that runs out, and not a site. */
    public boolean isWreck() {
        return takeUnit != null && site == null;
    }

    public TargetInfo(String name, String category, List<MineralRegistry.OreDeposit> deposits,
                      String faction, float radius, Supplier<Vector3f> positionSupplier) {
        this(name, category, deposits, faction, radius, null, null, positionSupplier);
    }

    public TargetInfo(String name, String category, List<MineralRegistry.OreDeposit> deposits,
                      String faction, float radius, String jumpTargetSystemId,
                      Supplier<Vector3f> positionSupplier) {
        this(name, category, deposits, faction, radius, jumpTargetSystemId, null, positionSupplier);
    }

    public TargetInfo(String name, String category, List<MineralRegistry.OreDeposit> deposits,
                      String faction, float radius, String jumpTargetSystemId,
                      StarSystem.MarketStation marketStation, Supplier<Vector3f> positionSupplier) {
        this.name = name;
        this.category = category;
        this.deposits = deposits;
        this.faction = faction;
        this.radius = radius;
        this.jumpTargetSystemId = jumpTargetSystemId;
        this.marketStation = marketStation;
        this.drone = null;
        this.isPlayerShip = false;
        this.positionSupplier = positionSupplier;
    }

    /** A drone's name as the player sees it, such as "MINING DRONE #2". */
    public static String droneName(Drone d) {
        return d.type.displayName + " #" + d.id;
    }

    public static TargetInfo forDrone(Drone d) {
        String name = droneName(d);
        String cat = "AUTONOMOUS " + d.type.key + " DRONE";
        TargetInfo info = new TargetInfo(name, cat, Collections.emptyList(), "PLAYER FLEET", 0.7f, null, null, () -> d.position);
        info.drone = d;
        return info;
    }

    public static TargetInfo forStructure(PlayerStructure ps) {
        String cat = ps.proto ? "PROTO STRUCTURE (UNDER CONSTRUCTION)" : ps.type.description;
        String name = ps.type.displayName;
        if (ps.settlement != null) {
            name = ps.settlement.name;
            cat = ps.settlement.level.name() + " ON " + ps.body + " · HOLDOUT COLONISTS";
        }
        TargetInfo info = new TargetInfo(name, cat, Collections.emptyList(), "PLAYER EMPIRE",
            ps.type.radius, null, null, () -> ps.position);
        info.playerStructure = ps;
        return info;
    }

    public static TargetInfo forCombatTarget(CombatTarget target) {
        TargetInfo info = new TargetInfo(target.name(), target.category(), Collections.emptyList(),
            target.faction(), target.radius(), null, null, target::position);
        info.combatTarget = target;
        return info;
    }

    /** An allied ship, named by its hull, with its role as its class and its owner as its faction. */
    public static TargetInfo forAlly(spaceinc.combat.allies.AlliedShip ally) {
        String faction = ally.owner == null ? "INDEPENDENT FREIGHT"
            : spaceinc.config.ReputationRules.get().factions().get(ally.owner).name();
        TargetInfo info = new TargetInfo(ally.name(), ally.role.label, Collections.emptyList(), faction, ally.radius(),
            null, null, () -> ally.position);
        info.ally = ally;
        return info;
    }

    public static TargetInfo forPlayerShip(Ship ship) {
        TargetInfo info = new TargetInfo("PLAYER CORVETTE", "PLAYER MINING / UTILITY VESSEL",
            Collections.emptyList(), "PLAYER FLEET", 2.2f, null, null, () -> ship.position);
        info.isPlayerShip = true;
        return info;
    }

    public static TargetInfo forCargoItem(ShipInventory.CargoItem item, Ship ship) {
        TargetInfo info = new TargetInfo(item.name + " (X" + item.count + ")", "CARGO // " + item.kind,
            Collections.emptyList(), "PLAYER CARGO", 0.5f, null, null, () -> ship.position);
        info.cargoItem = item;
        return info;
    }

    public static TargetInfo forMarketListing(MarketCatalog.MarketListing listing, StarSystem.MarketStation station) {
        TargetInfo info = new TargetInfo(listing.item.name, "FOR SALE // " + listing.item.kind,
            Collections.emptyList(), station.name, 0.5f, null, null, () -> station.position);
        info.marketListing = listing;
        return info;
    }

    /** True for an item rather than an object: cargo, or something a station sells. */
    public boolean isItem() {
        return cargoItem != null || marketListing != null;
    }

    /** True for anything out in space that the ship can fly to (not itself or an item). */
    public boolean isInSpace() {
        return !isPlayerShip && !isItem();
    }

    public Vector3f getPosition() {
        return positionSupplier.get();
    }
}
