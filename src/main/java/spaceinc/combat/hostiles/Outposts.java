package spaceinc.combat.hostiles;

import spaceinc.combat.Wreck;
import spaceinc.config.CombatRules;
import spaceinc.config.DirectiveRules;
import spaceinc.directive.PostGame;
import spaceinc.config.FrontierRules;
import spaceinc.config.HostileRules;
import spaceinc.game.Difficulty;
import spaceinc.game.GameState;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.structures.Settlements;
import spaceinc.world.BodyClearance;

import org.joml.Vector3f;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The faction outposts, one in each system of the outpost tier and above, always in the
 * same place for a system. Destroying one pays a bounty wherever it is, leaves a wreck
 * and a blueprint, and keeps the system quiet for hours, until the faction rebuilds it; it is never
 * rebuilt while a settlement of the company stands in the system, nor once a campaign has destroyed it.
 */
public final class Outposts {
    /** What a standing outpost had taken, kept from a save until the player comes back to it. */
    public record Saved(double shieldDamage, double hullDamage, boolean warlordCalled) {}

    private final Map<String, Outpost> standing = new HashMap<>();
    private final Map<String, Saved> saved = new HashMap<>();
    /** Play time at which each destroyed outpost is rebuilt, by system id. */
    private final Map<String, Double> rebuildAt = new HashMap<>();
    /** When an outpost destroyed by a campaign is rebuilt: never. */
    private static final double NEVER = Double.POSITIVE_INFINITY;
    /** When an outpost gone dark with FOREMAN is rebuilt: never, but it still stands as a wreck its faction held. */
    private static final double DARK = Double.MAX_VALUE;

    /** The current system's outpost, or null if it has none or it is destroyed. */
    public Outpost here(GameState s) {
        if (HostileSpawner.tier(s) < FrontierRules.get().outpost().fromTier()) return null;
        if (rebuildAt.getOrDefault(s.currentSystemId, 0.0) > s.playClock.seconds()) return null;
        if (rebuildAt.containsKey(s.currentSystemId) && Settlements.holds(s, s.currentSystemId)) return null;
        if (isTaken(s)) return null;
        return standing.computeIfAbsent(s.currentSystemId, id -> build(s, id));
    }

    /**
     * The faction whose outpost stands, or stood until an ending took it, in the current system; null
     * if the system has no outpost or it was destroyed.
     */
    public String heldBy(GameState s) {
        if (HostileSpawner.tier(s) < FrontierRules.get().outpost().fromTier()) return null;
        Double rebuild = rebuildAt.get(s.currentSystemId);
        if (rebuild != null && rebuild != DARK) return null;
        return owner(s, s.currentSystemId).key();
    }

    /** Where the outpost here stood, if it went dark when FOREMAN was shut down; else null. */
    public Vector3f darkHere(GameState s) {
        String owner = heldBy(s);
        if (owner == null || PostGame.takenOutpost(s, owner) != DirectiveRules.Ending.SHUT_DOWN) return null;
        return place(s, s.currentSystemId);
    }

    /**
     * True if the ending has taken this system's outpost from its faction: shut down, it goes dark and
     * leaves a great wreck; taken over or rewritten, it is no longer a raiders' base.
     */
    private boolean isTaken(GameState s) {
        DirectiveRules.Ending taken = PostGame.takenOutpost(s, owner(s, s.currentSystemId).key());
        if (taken == null) return false;
        standing.remove(s.currentSystemId);
        if (taken == DirectiveRules.Ending.SHUT_DOWN) goDark(s);
        return true;
    }

    private void goDark(GameState s) {
        String systemId = s.currentSystemId;
        FrontierRules.Outpost rules = FrontierRules.get().outpost();
        Wreck.Site site = new Wreck.Site(systemId, place(s, systemId), "DARK OUTPOST");
        s.combat.wrecks.leave(site, rules.loot().salvage() * Math.max(1, PostGame.darkSalvage(s)), s.playClock.seconds());
        forget(systemId, DARK);
        s.setStatus("THE OUTPOST HERE HAS GONE DARK · A GREAT WRECK TO SALVAGE");
    }

    private Outpost build(GameState s, String systemId) {
        Outpost outpost = new Outpost(systemId, owner(s, systemId), place(s, systemId));
        Saved was = saved.remove(systemId);
        if (was != null) {
            outpost.hitpoints().restore(was.shieldDamage(), was.hullDamage());
            outpost.warlordCalled = was.warlordCalled();
        }
        return outpost;
    }

    /** The faction that holds a system: the one the config names, else one of those flying its tier, the same each time. */
    static HostileRules.Faction owner(GameState s, String systemId) {
        String fixed = FrontierRules.get().outpost().owners().get(systemId);
        if (fixed != null) return HostileRules.get().faction(fixed);
        List<HostileRules.Faction> here = HostileRules.get().factionsIn(HostileSpawner.tier(s));
        if (here.isEmpty()) return HostileRules.get().firstFaction();
        return here.get(Math.floorMod(systemId.hashCode(), here.size()));
    }

    /** Where a system's outpost stands: its distance from the star, at a bearing set by the system. */
    static Vector3f place(GameState s, String systemId) {
        double angle = Math.floorMod(systemId.hashCode() * 31L + 7L, 360L) * Math.PI / 180.0;
        double km = FrontierRules.get().outpost().distanceKm();
        Vector3f at = new Vector3f((float) (Math.cos(angle) * km), 0f, (float) (Math.sin(angle) * km)).add(s.starSystem.starPos);
        BodyClearance.pushOut(s.starSystem, at, Outpost.RADIUS);
        return at;
    }

    /** Recharges the outpost here, fires its guns, calls its warlord, and settles its fall. */
    public void update(GameState s, double dt) {
        Outpost outpost = here(s);
        if (outpost == null) return;
        if (outpost.isDestroyed()) {
            fall(s, outpost);
            return;
        }
        double regen = outpost.capacity().shield() * FrontierRules.get().tactics().shieldRegen();
        outpost.hitpoints().regenerate(dt, regen, CombatRules.get().shieldRegenDelay());
        if (s.settings.difficulty() == Difficulty.PEACEFUL) return;
        OutpostGuns.fire(s, outpost, dt);
        OutpostGuns.callWarlord(s, outpost);
    }

    private void fall(GameState s, Outpost outpost) {
        FrontierRules.Outpost rules = FrontierRules.get().outpost();
        double now = s.playClock.seconds();
        standing.remove(outpost.systemId);
        List<Double> hours = rules.respawnHours();
        double wait = hours.get(0) + s.combat.random.nextDouble() * (hours.get(1) - hours.get(0));
        rebuildAt.put(outpost.systemId, now + wait * 3600.0);
        s.combat.fx.explosion(outpost.position(), 4f);
        Wreck.Site site = new Wreck.Site(outpost.systemId, outpost.position(), "OUTPOST");
        Wreck wreck = s.combat.wrecks.leave(site, rules.loot().salvage(), now);
        if (s.combat.lock.isOn(outpost)) s.combat.lock.clear();
        if (s.selectedTarget != null && s.selectedTarget.combatTarget == outpost) s.selectedTarget = wreck.toTarget();
        s.credits += rules.loot().bounty();
        s.combat.heat.quiet(s, outpost.systemId, now + rules.quietHours() * 3600.0);
        String blueprint = KillDrops.blueprint(s.combat.random);
        String found = blueprint == null ? "" : KillDrops.give(s, List.of(blueprint));
        s.setStatus(outpost.name() + " DESTROYED +" + rules.loot().bounty() + " CR BOUNTY" + found);
        StoryEvents.raise(s, StoryEvent.OUTPOST_DESTROYED, outpost.faction.key());
    }

    /** What to save: the damage of every standing outpost, by system id. */
    public Map<String, Saved> standingToSave() {
        Map<String, Saved> all = new HashMap<>(saved);
        standing.forEach((id, o) -> all.put(id, new Saved(o.hitpoints().shieldDamage(), o.hitpoints().hullDamage(), o.warlordCalled)));
        return all;
    }

    /** A destroyed outpost that is never rebuilt, as a campaign leaves it. */
    public void neverRebuild(String systemId) {
        forget(systemId, NEVER);
    }

    private void forget(String systemId, double rebuild) {
        rebuildAt.put(systemId, rebuild);
        standing.remove(systemId);
        saved.remove(systemId);
    }

    public Map<String, Double> rebuildAt() {
        return Collections.unmodifiableMap(rebuildAt);
    }

    /** Puts back the outposts of a loaded game. */
    public void restore(Map<String, Saved> damage, Map<String, Double> rebuilds) {
        standing.clear();
        saved.clear();
        saved.putAll(damage);
        rebuildAt.clear();
        rebuildAt.putAll(rebuilds);
    }
}
