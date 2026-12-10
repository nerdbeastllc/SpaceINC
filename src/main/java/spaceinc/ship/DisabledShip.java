package spaceinc.ship;

import spaceinc.combat.Hitpoints;
import spaceinc.config.HostileRules;
import spaceinc.game.GameState;
import spaceinc.game.Peril;
import spaceinc.items.ShipInventory;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The ship with no hull left. The game stops until the player accepts a tow: it costs a
 * share of the credits, the cargo the crew will not take stays in a wreck where the ship
 * fell, and the hull is patched up to a quarter.
 */
public final class DisabledShip {
    private DisabledShip() {}

    public static boolean isDisabled(GameState s) {
        return s.ship.hitpoints.isDestroyed(s.ship.capacity());
    }

    public static void disable(GameState s) {
        SurvivalController.enter(s, Peril.DISABLED);
        StoryEvents.raise(s, StoryEvent.SHIP_DISABLED);
        s.combat.lock.clear();
        s.ship.autopilot.disengage();
    }

    /** A share of the credits; before rank 2, no more than the newcomer cap. */
    public static int towFee(GameState s) {
        return NewcomerFees.capTow(s, (int) Math.round(s.credits * HostileRules.get().disabled().creditsShare()));
    }

    public static void tow(GameState s) {
        HostileRules.Disabled rules = HostileRules.get().disabled();
        int fee = towFee(s);
        s.credits -= fee;
        double now = s.playClock.seconds();
        leaveWreck(s, now + rules.wreckMinutes() * 60.0);
        s.combat.threat.grantGrace(s.currentSystemId, now);
        s.combat.hostiles.clear();
        String place = SurvivalController.towToStation(s);
        Hitpoints.Capacity max = s.ship.capacity();
        s.ship.hitpoints.restore(0.0, max.hull() * (1.0 - rules.hullAfterTow()));
        s.peril = Peril.NONE;
        s.setStatus("TOWED TO " + place + " FOR " + fee + " CR. YOUR CARGO WAITS IN YOUR WRECK");
    }

    /** Takes the forfeit cargo out of the hold into a wreck where the ship is. */
    private static void leaveWreck(GameState s, double expiresAt) {
        s.putDownDraggedCargo();
        s.splitDialogTarget = null;
        s.splitDialogInventory = null;
        List<ShipInventory.CargoItem> forfeit = new ArrayList<>();
        for (ShipInventory.CargoItem item : s.ship.inventory.items) {
            if (SurvivalController.isForfeit(item)) forfeit.add(item);
        }
        s.ship.inventory.items.removeAll(forfeit);
        s.ship.inventory.selectedItem = null;
        if (forfeit.isEmpty()) return;
        s.combat.playerWrecks.add(new PlayerWreck(s.currentSystemId, new Vector3f(s.ship.position), forfeit, expiresAt));
    }
}
