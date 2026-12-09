package spaceinc.save;

import spaceinc.combat.CombatWorld;
import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileSpawner;
import spaceinc.combat.hostiles.Outposts;
import spaceinc.combat.threat.DistressCall;
import spaceinc.combat.threat.PendingRaid;
import spaceinc.combat.threat.ThreatDirector;
import spaceinc.combat.threat.TributeDemand;
import spaceinc.config.HostileRules;
import spaceinc.game.GameState;
import spaceinc.items.MineralRegistry;
import spaceinc.ship.PlayerWreck;

import org.joml.Vector3f;
import spaceinc.proto.CombatState;
import spaceinc.proto.DistressState;
import spaceinc.proto.HostileState;
import spaceinc.proto.OutpostState;
import spaceinc.proto.PlayerWreckState;
import spaceinc.proto.PendingRaidState;
import spaceinc.proto.ThreatState;
import spaceinc.proto.TributeDemandState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Turns the hostiles, the threat clock and the player's wrecks to and from a save.
 */
public final class HostileSaves {
    private HostileSaves() {}

    static CombatState.Builder addTo(CombatState.Builder combat, CombatWorld world) {
        combat.setNextHostileId(world.hostiles.nextId()).setThreat(toProto(world));
        for (Hostile h : world.hostiles.all()) combat.addHostiles(toProto(h));
        for (PlayerWreck w : world.playerWrecks.all()) combat.addPlayerWrecks(toProto(w));
        return combat;
    }

    /** Puts back what was saved. The system must already be loaded, since hostiles fight by its tier. */
    public static void restore(GameState s, CombatState saved) {
        fromProto(saved.getThreat(), s.combat);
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

    static ThreatState toProto(CombatWorld world) {
        ThreatDirector threat = world.threat;
        ThreatState.Builder b = ThreatState.newBuilder()
            .setFirstContactDone(threat.firstContactDone)
            .setNextSightingAt(threat.nextSightingAt)
            .setNextEncounterAt(threat.nextEncounterAt)
            .putAllGraceUntil(threat.graceUntil)
            .putAllSystemHeat(world.heat.all())
            .putAllPatrolContractUntil(world.patrol.contractUntil);
        threat.pending.forEach((id, raid) -> b.putPendingRaids(id, PendingRaidState.newBuilder()
            .setSecondsLeft(raid.secondsLeft).setBudget(raid.budget).setAngle(raid.angle).setFaction(raid.faction).build()));
        return addFrontier(b, world).build();
    }

    /** Tribute, quiet systems and outposts. */
    static ThreatState.Builder addFrontier(ThreatState.Builder b, CombatWorld world) {
        b.putAllTributeUntil(world.threat.tributeUntil)
            .putAllHeatQuietUntil(world.heat.quietUntil())
            .putAllOutpostRebuildAt(world.outposts.rebuildAt())
            .setNextDistressAt(world.threat.nextDistressAt)
            .setAdaptiveEscapes(world.threat.escapes)
            .putAllLastVisitAt(world.threat.visits.all());
        AllySaves.addEscorts(b, world);
        DistressCall call = world.threat.distress;
        if (call != null) b.setDistress(DistressState.newBuilder().setSystemId(call.systemId)
            .setFaction(call.faction).setBudget(call.budget).setSecondsLeft(call.secondsLeft).build());
        world.threat.demands.forEach((id, d) -> b.putTributeDemands(id, TributeDemandState.newBuilder()
            .setFaction(d.faction).setAmount(d.amount).setSecondsLeft(d.secondsLeft).build()));
        world.outposts.standingToSave().forEach((id, o) -> b.putOutposts(id, OutpostState.newBuilder()
            .setShieldDamage(o.shieldDamage()).setHullDamage(o.hullDamage()).setWarlordCalled(o.warlordCalled()).build()));
        return b;
    }

    static void fromProto(ThreatState saved, CombatWorld into) {
        ThreatDirector threat = into.threat;
        threat.firstContactDone = saved.getFirstContactDone();
        threat.nextSightingAt = saved.getNextSightingAt();
        threat.nextEncounterAt = saved.getNextEncounterAt();
        threat.graceUntil.clear();
        threat.graceUntil.putAll(saved.getGraceUntilMap());
        threat.pending.clear();
        saved.getPendingRaidsMap().forEach((id, raid) -> threat.pending.put(id,
            new PendingRaid(raid.getSecondsLeft(), raid.getBudget(), raid.getAngle(), factionKey(raid.getFaction()))));
        into.heat.restore(saved.getSystemHeatMap());
        into.patrol.contractUntil.clear();
        into.patrol.contractUntil.putAll(saved.getPatrolContractUntilMap());
        AllySaves.restoreEscorts(saved, into);
        restoreFrontier(saved, into);
    }

    static void restoreFrontier(ThreatState saved, CombatWorld into) {
        ThreatDirector threat = into.threat;
        threat.tributeUntil.clear();
        threat.tributeUntil.putAll(saved.getTributeUntilMap());
        threat.demands.clear();
        saved.getTributeDemandsMap().forEach((id, d) -> threat.demands.put(id,
            new TributeDemand(factionKey(d.getFaction()), d.getAmount(), d.getSecondsLeft())));
        into.heat.restoreQuiet(saved.getHeatQuietUntilMap());
        Map<String, Outposts.Saved> outposts = new HashMap<>();
        saved.getOutpostsMap().forEach((id, o) ->
            outposts.put(id, new Outposts.Saved(o.getShieldDamage(), o.getHullDamage(), o.getWarlordCalled())));
        into.outposts.restore(outposts, saved.getOutpostRebuildAtMap());
        threat.nextDistressAt = saved.getNextDistressAt();
        threat.escapes = saved.getAdaptiveEscapes();
        threat.visits.restore(saved.getLastVisitAtMap());
        DistressState call = saved.getDistress();
        threat.distress = saved.hasDistress() ? new DistressCall(call.getSystemId(),
            factionKey(call.getFaction()), call.getBudget(), call.getSecondsLeft()) : null;
    }

    /** A saved faction key that is still in the config, else the first faction's. */
    static String factionKey(String saved) {
        return HostileRules.get().faction(saved).key();
    }

    static HostileState toProto(Hostile h) {
        HostileState.Builder b = HostileState.newBuilder()
            .setId(h.id).setHull(h.hull.key()).setMode(h.mode.name())
            .setX(h.position.x).setY(h.position.y).setZ(h.position.z)
            .setShieldDamage((float) h.hitpoints.shieldDamage()).setHullDamage((float) h.hitpoints.hullDamage())
            .setAge(h.age).setProvoked(h.isProvoked())
            .setFaction(h.faction.key()).setSquad(h.squad).setLaunched(h.launched);
        if (h.home != null) b.addHome(h.home.x).addHome(h.home.y).addHome(h.home.z);
        for (Map.Entry<MineralRegistry.OreType, Integer> e : h.loot.entrySet()) b.putLoot(e.getKey().key, e.getValue());
        b.putAllStolenGoods(h.goods.toSave());
        return b.build();
    }

    /** @return the hostile, or null if its hull is no longer in the config */
    static Hostile fromProto(HostileState saved, HostileRules.AiProfile profile) {
        HostileRules.HullSpec hull = HostileRules.get().hulls().get(saved.getHull());
        if (hull == null) return null;
        Hostile h = new Hostile(new Hostile.Spec(saved.getId(), hull, profile, mode(saved.getMode())),
            new Vector3f(saved.getX(), saved.getY(), saved.getZ()));
        h.faction = HostileRules.get().faction(saved.getFaction());
        h.squad = saved.getSquad();
        h.launched = saved.getLaunched();
        if (saved.getHomeCount() == 3) h.home = new Vector3f(saved.getHome(0), saved.getHome(1), saved.getHome(2));
        h.hitpoints.restore(saved.getShieldDamage(), saved.getHullDamage());
        h.age = saved.getAge();
        h.provokedBefore = saved.getProvoked();
        saved.getLootMap().forEach((key, count) -> {
            MineralRegistry.OreType ore = MineralRegistry.findOre(key);
            if (ore != null) h.loot.put(ore, count);
        });
        h.goods.restore(saved.getStolenGoodsMap());
        return h;
    }

    /** A saved mode, or RAID if it is not one there is now. */
    static Hostile.Mode mode(String saved) {
        for (Hostile.Mode mode : Hostile.Mode.values()) {
            if (mode.name().equals(saved)) return mode;
        }
        return Hostile.Mode.RAID;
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
