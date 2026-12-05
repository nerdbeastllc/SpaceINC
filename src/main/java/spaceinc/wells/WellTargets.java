package spaceinc.wells;

import spaceinc.config.WellRules;
import spaceinc.drones.Drone;
import spaceinc.drones.DroneController;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.items.MineralRegistry;
import spaceinc.render.RayPick;
import spaceinc.structures.PlayerStructure;
import spaceinc.world.StarSystemConfig;

import org.joml.Vector3f;

import java.util.List;

/** The well here and its well-glass field as targets: picked, shown on the card, and mined by drones. */
final class WellTargets {
    /** The ore well-glass is, for mining drones. */
    static final String GLASS_ORE = "WELL_GLASS";
    /** The field's size, for picking and for drones to mine at. */
    static final float FIELD_RADIUS = 6f;

    private WellTargets() {}

    /** The middle of a well's glass field: a little way round from the well, toward the star. */
    static Vector3f fieldCentre(WellRules rules, WellRules.Well well) {
        Vector3f at = well.position();
        Vector3f in = new Vector3f(at).negate().normalize().mul((float) rules.glass().offset());
        return at.add(in);
    }

    static float wellRadius() {
        return StarSystemConfig.jumpGateStyle().radius();
    }

    /** The nearest of the well here and its field that the ray passes through, or null. */
    static TargetInfo pick(GameState s, Wells wells, Vector3f rayOrigin, Vector3f rayDir) {
        WellRules.Well well = wells.here(s);
        if (well == null) return null;
        float field = RayPick.distanceAlong(fieldCentre(wells.rules, well), FIELD_RADIUS * 1.5f, rayOrigin, rayDir);
        boolean gateHere = PlayerGates.isLinkedHere(s, well.system());
        float lens = gateHere ? Float.MAX_VALUE : RayPick.distanceAlong(well.position(), wellRadius(), rayOrigin, rayDir);
        if (field == Float.MAX_VALUE && lens == Float.MAX_VALUE) return null;
        return field <= lens ? fieldTarget(s, wells, well) : wellTarget(s, well);
    }

    /** "LIVING WELL", "EMPTY WELL · COMPANY GATE TO RIGEL EXPANSE", and so on. */
    static TargetInfo wellTarget(GameState s, WellRules.Well well) {
        String name = s.galaxyMap.findById(well.system()).name + " WELL";
        String category = switch (well.kind()) {
            case CORE -> "CORE WELL";
            case EMPTY -> "EMPTY WELL";
            case LIVING -> "LIVING WELL · THE CHOIR USES IT";
        };
        PlayerStructure gate = PlayerGates.gateAt(s, well.system());
        if (gate != null) category += " · GATE TO " + s.galaxyMap.findById(gate.gateTo).name;
        Vector3f at = well.position();
        TargetInfo info = new TargetInfo(name, category, List.of(), "UNCLAIMED", wellRadius(), () -> at);
        info.well = well;
        return info;
    }

    /** The well-glass field: mined while any is left. */
    static TargetInfo fieldTarget(GameState s, Wells wells, WellRules.Well well) {
        GlassField field = wells.field(well.system());
        Vector3f at = fieldCentre(wells.rules, well);
        String category = "WELL-GLASS · " + field.units() + " / " + field.most() + " UNITS";
        TargetInfo info = new TargetInfo(fieldName(s, well), category, deposits(wells.rules, field), "UNCLAIMED", FIELD_RADIUS, () -> at);
        if (!info.deposits.isEmpty()) info.takeUnit = field::take;
        return info;
    }

    static String fieldName(GameState s, WellRules.Well well) {
        return "WELL-GLASS FIELD · " + s.galaxyMap.findById(well.system()).name;
    }

    private static List<MineralRegistry.OreDeposit> deposits(WellRules rules, GlassField field) {
        if (field.units() <= 0) return List.of();
        return List.of(new MineralRegistry.OreDeposit(MineralRegistry.requireOre(GLASS_ORE), 100, rules.glass().purity()));
    }

    /**
     * Links a drone mining a glass field back to it, as after a jump or a load.
     *
     * @return true if the drone was mining a glass field
     */
    static boolean relink(GameState s, Wells wells, Drone d) {
        WellRules.Well well = wells.rules.in(d.systemId);
        if (well == null || d.targetName == null || !d.targetName.equals(fieldName(s, well))) return false;
        GlassField field = wells.field(well.system());
        if (field.units() <= 0) {
            DroneController.stopMining(d);
            return true;
        }
        Vector3f at = fieldCentre(wells.rules, well);
        d.targetRadius = FIELD_RADIUS;
        d.targetDeposits = deposits(wells.rules, field);
        d.targetPosSupplier = () -> new Vector3f(at);
        d.takeTargetUnit = field::take;
        d.lastTargetPos.set(at);
        return true;
    }
}
