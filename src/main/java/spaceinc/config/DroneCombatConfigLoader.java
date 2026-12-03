package spaceinc.config;

import spaceinc.combat.Hitpoints;
import spaceinc.drones.DroneType;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Reads the "droneCombat" block of config/items.yaml and rejects mistakes at startup.
 */
final class DroneCombatConfigLoader {
    private DroneCombatConfigLoader() {}

    /** @param weaponIds the weapon mods there are, one of which combat drones carry */
    static DroneCombatRules read(YamlSection def, Set<String> weaponIds) {
        return new DroneCombatRules(readDurability(def), readRanges(def), readGun(def, weaponIds),
            readRepair(def.block("repair")), readWarp(def.block("warp")));
    }

    private static DroneCombatRules.Durability readDurability(YamlSection def) {
        Map<DroneType.Model, Hitpoints.Capacity> capacity = new EnumMap<>(DroneType.Model.class);
        YamlSection hulls = def.block("hulls");
        for (DroneType.Model model : DroneType.Model.values()) {
            float[] pair = hulls.numbers(model.name(), 2);
            if (pair[0] < 0f || pair[1] <= 0f) {
                throw hulls.error(model.name(), "must be [shield, hull] with no negative shield and some hull");
            }
            capacity.put(model, new Hitpoints.Capacity(pair[0], pair[1]));
        }
        int tier = def.wholeNumber("destroyedFromTier", 1);
        if (tier > HostileConfigLoader.TIERS + 1) {
            throw def.error("destroyedFromTier", "must be at most " + (HostileConfigLoader.TIERS + 1));
        }
        return new DroneCombatRules.Durability(Map.copyOf(capacity), def.positiveNumber("shieldRegen"), tier);
    }

    private static DroneCombatRules.Ranges readRanges(YamlSection def) {
        return new DroneCombatRules.Ranges(def.positiveNumber("evadeDistance"), def.positiveNumber("safeSeconds"),
            def.positiveNumber("recoverDistance"), def.positiveNumber("guardRadius"));
    }

    private static DroneCombatRules.Gun readGun(YamlSection def, Set<String> weaponIds) {
        String weapon = def.text("weapon").toUpperCase(Locale.ROOT);
        if (!weaponIds.contains(weapon)) throw def.error("weapon", "is " + weapon + ", which is not a weapon mod");
        return new DroneCombatRules.Gun(weapon, share(def, "accuracy"), share(def, "damageShare"));
    }

    private static DroneCombatRules.Repair readRepair(YamlSection def) {
        return new DroneCombatRules.Repair(def.positiveNumber("reach"), def.positiveNumber("droneHull"),
            def.positiveNumber("structureHull"));
    }

    private static DroneCombatRules.Warp readWarp(YamlSection def) {
        double from = def.positiveNumber("fromKm");
        double drop = def.positiveNumber("dropKm");
        if (drop > from) throw def.error("dropKm", "must not be farther than fromKm");
        return new DroneCombatRules.Warp(def.positiveNumber("speed"), from, drop);
    }

    private static double share(YamlSection def, String key) {
        double value = def.positiveNumber(key);
        if (value > 1.0) throw def.error(key, "must be above 0 and at most 1");
        return value;
    }
}
