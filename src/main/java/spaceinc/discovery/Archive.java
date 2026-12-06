package spaceinc.discovery;

import spaceinc.config.DiscoveryRules;
import spaceinc.config.ItemCatalog;
import spaceinc.directive.Eldest;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * LEDGER's encrypted Halcyon memory: the entries decrypted so far, and the chains already rewarded.
 * A finished chain pays once; a blueprint with no room in the hold waits until there is room.
 */
public final class Archive {
    private final DiscoveryRules.Archive rules;
    private final Set<String> unlocked = new LinkedHashSet<>();
    private final Set<String> rewarded = new LinkedHashSet<>();
    /** Blueprints a chain paid that the hold had no room for yet. */
    private final List<String> owed = new ArrayList<>();

    /** What a save keeps of the Archive. */
    public record Saved(List<String> unlocked, List<String> rewarded, List<String> owed) {
        public static final Saved NONE = new Saved(List.of(), List.of(), List.of());
    }

    Archive(DiscoveryRules.Archive rules) {
        this.rules = rules;
    }

    public DiscoveryRules.Archive rules() {
        return rules;
    }

    public boolean isUnlocked(String entryId) {
        return unlocked.contains(entryId);
    }

    /** How many of a chain's entries are decrypted. */
    public int unlockedIn(DiscoveryRules.Chain chain) {
        return (int) chain.entries().stream().filter(e -> unlocked.contains(e.id())).count();
    }

    /**
     * How many entries finish a chain: every entry for all games, and one of those kept for an ending or
     * the eldest's decision, since only the one that came to pass can be decrypted.
     */
    public static int neededIn(DiscoveryRules.Chain chain) {
        long common = chain.entries().stream().filter(e -> e.only() == null).count();
        boolean variants = common < chain.entries().size();
        return (int) common + (variants ? 1 : 0);
    }

    public boolean isComplete(DiscoveryRules.Chain chain) {
        return unlockedIn(chain) >= neededIn(chain);
    }

    /**
     * The entries the Archive lists in a chain: those for every game, those decrypted, and those kept for
     * the ending chosen or the eldest's decision; until that is settled, every one that could be.
     */
    public List<DiscoveryRules.Entry> listed(GameState s, DiscoveryRules.Chain chain) {
        return chain.entries().stream().filter(e -> e.only() == null || isUnlocked(e.id()) || couldBe(s, e.only())).toList();
    }

    /** True if an ending or decision is the one that came to pass, or could still. */
    static boolean couldBe(GameState s, String only) {
        var directive = s.directive;
        if (Eldest.STIR.equals(only) || Eldest.CLOSED.equals(only)) {
            return !directive.eldest.hasDecided() || directive.eldest.wellsStir() == Eldest.STIR.equals(only);
        }
        return !directive.isSettled() || directive.ending().name().equals(only);
    }

    public int unlockedCount() {
        return unlocked.size();
    }

    Saved saved() {
        return new Saved(List.copyOf(unlocked), List.copyOf(rewarded), List.copyOf(owed));
    }

    void restore(Saved saved) {
        unlocked.clear();
        rewarded.clear();
        owed.clear();
        keepKnown(saved.unlocked(), unlocked, id -> rules.entry(id) != null);
        keepKnown(saved.rewarded(), rewarded, id -> rules.chain(id) != null);
        keepKnown(saved.owed(), owed, id -> ItemCatalog.get().items.containsKey(id));
    }

    private static void keepKnown(List<String> from, Collection<String> to, java.util.function.Predicate<String> known) {
        for (String id : from) {
            if (known.test(id)) to.add(id);
        }
    }

    /**
     * Decrypts an entry, and pays its chain's reward if that was the last one. FREE PLAY has no Archive.
     *
     * @return true if the entry was new
     */
    public boolean unlock(GameState s, String entryId) {
        if (!s.mode.hasStory()) return false;
        DiscoveryRules.Chain chain = rules.chainOf(entryId);
        if (chain == null || !unlocked.add(entryId)) return false;
        StoryEvents.raise(s, StoryEvent.ARCHIVE_UNLOCKED, chain.id());
        if (isComplete(chain) && rewarded.add(chain.id())) reward(s, chain);
        return true;
    }

    private void reward(GameState s, DiscoveryRules.Chain chain) {
        DiscoveryRules.Reward r = chain.reward();
        s.credits += r.credits();
        if (r.faction() != null) StoryEvents.standing(s, r.faction(), r.standing());
        if (r.blueprint() != null) owed.add(r.blueprint());
        deliver(s);
        StoryEvents.raise(s, StoryEvent.CHAIN_COMPLETE, chain.id());
        s.setStatus(String.format("ARCHIVE CHAIN COMPLETE: %s · +%,d CR", chain.name(), r.credits()));
    }

    /** Puts owed blueprints in the hold, as room allows. */
    void deliver(GameState s) {
        for (String id : List.copyOf(owed)) {
            ShipInventory.ItemSpec spec = ItemCatalog.get().items.get(id);
            if (s.ship.inventory.addOrStack(spec, 1)) owed.remove(id);
        }
    }

    public List<String> owed() {
        return List.copyOf(owed);
    }
}
