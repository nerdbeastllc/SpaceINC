package spaceinc;

import org.joml.Vector3f;
import spaceinc.proto.CombatState;
import spaceinc.proto.HostileState;
import spaceinc.proto.PlayerWreckState;
import spaceinc.proto.ThreatState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Turns the hostiles, the threat clock and the player's wrecks to and from a save.
 */
final class HostileSaves {
    private HostileSaves() {}

    static CombatState.Builder addTo(CombatState.Builder combat, CombatWorld world) {
        combat.setNextHostileId(world.hostiles.nextId()).setThreat(toProto(world.threat));
        for (Hostile h : world.hostiles.all()) combat.addHostiles(toProto(h));
        for (PlayerWreck w : world.playerWrecks.all()) combat.addPlayerWrecks(toProto(w));
        return combat;
    }

    /** Puts back what was saved. The system must already be loaded, since hostiles fight by its tier. */
    static void restore(GameState s, CombatState saved) {
        fromProto(saved.getThreat(), s.combat.threat);
        // A game saved before there were hostiles starts the clock as though just arrived.
        if (!saved.hasThreat()) s.combat.threat.arrive(s);
        List<PlayerWreck> wrecks = new ArrayList<>();
        for (PlayerWreckState w : saved.getPlayerWrecksList()) wrecks.add(fromProto(w));
        s.combat.playerWrecks.restore(wrecks);
        HostileRules.AiProfile profile = HostileRules.get().profile(HostileSpawner.tier(s));
        List<Hostile> hostiles = new ArrayList<>();
        for (HostileState h : saved.getHostilesList()) {
            Hostile hostile = fromProto(h, profile);
            if (hostile != null) hostiles.add(hostile);
        }
        s.combat.hostiles.restore(hostiles, saved.getNextHostileId());
    }

    static ThreatState toProto(ThreatDirector threat) {
        return ThreatState.newBuilder()
            .setFirstContactDone(threat.firstContactDone)
            .setNextSightingAt(threat.nextSightingAt)
            .setNextEncounterAt(threat.nextEncounterAt)
            .putAllGraceUntil(threat.graceUntil)
            .build();
    }

    static void fromProto(ThreatState saved, ThreatDirector into) {
        into.firstContactDone = saved.getFirstContactDone();
        into.nextSightingAt = saved.getNextSightingAt();
        into.nextEncounterAt = saved.getNextEncounterAt();
        into.graceUntil.clear();
        into.graceUntil.putAll(saved.getGraceUntilMap());
    }

    static HostileState toProto(Hostile h) {
        HostileState.Builder b = HostileState.newBuilder()
            .setId(h.id).setHull(h.hull.key()).setMode(h.mode.name())
            .setX(h.position.x).setY(h.position.y).setZ(h.position.z)
            .setShieldDamage((float) h.hitpoints.shieldDamage()).setHullDamage((float) h.hitpoints.hullDamage())
            .setAge(h.age).setProvoked(h.isProvoked());
        for (Map.Entry<MineralRegistry.OreType, Integer> e : h.loot.entrySet()) b.putLoot(e.getKey().key, e.getValue());
        return b.build();
    }

    /** @return the hostile, or null if its hull is no longer in the config */
    static Hostile fromProto(HostileState saved, HostileRules.AiProfile profile) {
        HostileRules.HullSpec hull = HostileRules.get().hulls().get(saved.getHull());
        if (hull == null) return null;
        Hostile.Mode mode = Hostile.Mode.SIGHTING.name().equals(saved.getMode()) ? Hostile.Mode.SIGHTING : Hostile.Mode.RAID;
        Hostile h = new Hostile(new Hostile.Spec(saved.getId(), hull, profile, mode),
            new Vector3f(saved.getX(), saved.getY(), saved.getZ()));
        h.hitpoints.restore(saved.getShieldDamage(), saved.getHullDamage());
        h.age = saved.getAge();
        h.provokedBefore = saved.getProvoked();
        saved.getLootMap().forEach((key, count) -> {
            MineralRegistry.OreType ore = MineralRegistry.findOre(key);
            if (ore != null) h.loot.put(ore, count);
        });
        return h;
    }

    static PlayerWreckState toProto(PlayerWreck w) {
        return PlayerWreckState.newBuilder()
            .setSystemId(w.systemId)
            .setX(w.position.x).setY(w.position.y).setZ(w.position.z)
            .setCargo(SaveManager.buildInventoryProto(w.cargo))
            .setExpiresAt(w.expiresAt)
            .build();
    }

    static PlayerWreck fromProto(PlayerWreckState saved) {
        return new PlayerWreck(saved.getSystemId(), new Vector3f(saved.getX(), saved.getY(), saved.getZ()),
            SaveManager.parseItems(saved.getCargo()), saved.getExpiresAt());
    }
}
