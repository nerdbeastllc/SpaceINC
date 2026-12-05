package spaceinc.choir;

import spaceinc.audio.SoundCue;
import spaceinc.config.ChoirRules;
import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;

import org.joml.Vector3f;

import java.util.Comparator;

/**
 * Harvesting gently: staying near a grazing herd or a leviathan that is up leaves choir resin in the
 * ship's hold now and then, at no cost. And the sensors hear the Choir singing.
 */
public final class ChoirHarvest {
    private ChoirHarvest() {}

    static void update(GameState s, Choir choir, float dt) {
        ChoirRules.Harvest near = nearHarvest(s, choir);
        if (near == null) {
            choir.nearSeconds = 0.0;
        } else {
            choir.nearSeconds += dt;
            if (choir.nearSeconds >= near.shedSeconds()) {
                choir.nearSeconds = 0.0;
                choir.gentleResin += near.shedResin();
                shed(s, near.shedResin());
            }
        }
        sing(s, choir, dt);
    }

    /** The harvest of what the ship is staying near, a leviathan that is up before a grazing herd; or null. */
    static ChoirRules.Harvest nearHarvest(GameState s, Choir choir) {
        ChoirRules.Harvest big = choir.rules.leviathans().harvest();
        Leviathan l = choir.leviathan;
        if (l != null && l.phase() == Leviathan.Phase.UP && within(s, l.body.position, big.near())) return big;
        ChoirRules.Harvest small = choir.rules.drifters().harvest();
        Herd h = choir.herd;
        if (h != null && h.mood() == Herd.Mood.GRAZING && within(s, h.centre, small.near())) return small;
        return null;
    }

    private static boolean within(GameState s, Vector3f at, double km) {
        return s.ship.position.distance(at) <= km;
    }

    private static void shed(GameState s, int units) {
        s.setStatus("CHOIR RESIN SHED" + give(s, units));
        StoryEvents.raise(s, StoryEvent.CHOIR_RESIN_SHED, null);
    }

    /**
     * Puts resin in the ship's hold.
     *
     * @return what to add to a message: ": +N CHOIR RESIN", or that there was no room
     */
    public static String give(GameState s, int units) {
        if (units <= 0) return "";
        ShipInventory.ItemSpec spec = ItemCatalog.get().items.get(ChoirRules.get().resin());
        return s.ship.inventory.addOrStack(spec, units) ? ": +" + units + " " + spec.name : ": NO ROOM FOR " + spec.name;
    }

    /** Every so often the nearest creature here is heard on the sensors. */
    private static void sing(GameState s, Choir choir, float dt) {
        choir.singIn -= dt;
        if (choir.singIn > 0) return;
        choir.singIn = choir.rules.singEverySeconds();
        choir.here(s).stream()
            .min(Comparator.comparingDouble(c -> c.position().distance(s.ship.position)))
            .ifPresent(c -> s.combat.fx.cue(SoundCue.CHOIR, c.position()));
    }
}
