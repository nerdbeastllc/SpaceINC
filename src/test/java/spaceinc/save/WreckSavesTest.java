package spaceinc.save;

import spaceinc.combat.Wreck;
import spaceinc.combat.WreckField;
import spaceinc.game.PlayClock;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import spaceinc.proto.CombatState;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WreckSavesTest {
    @Test
    void wrecksAndThePlayClockGoIntoTheSaveAndBack() {
        WreckField wrecks = new WreckField();
        PlayClock clock = new PlayClock();
        clock.restore(250.0);
        Wreck wreck = wrecks.leave(new Wreck.Site("VEGA", new Vector3f(1f, 2f, 3f), "DRONE HULK"), 12, 250.0);
        wreck.takeUnit();

        CombatState saved = WreckSaves.toProto(wrecks, clock).build();
        SaveManager.LoadedState loaded = new SaveManager.LoadedState();
        WreckSaves.read(saved, loaded);

        assertEquals(250.0, saved.getPlaySeconds());
        assertEquals(2, loaded.nextWreckId);
        Wreck back = loaded.wrecks.get(0);
        assertEquals(wreck.name, back.name);
        assertEquals("VEGA", back.systemId);
        assertEquals(new Vector3f(1f, 2f, 3f), back.position);
        assertEquals(11, back.salvage());
        assertEquals(wreck.expiresAt, back.expiresAt);
    }

    @Test
    void anOlderSaveHasNoWrecks() {
        SaveManager.LoadedState loaded = new SaveManager.LoadedState();

        WreckSaves.read(CombatState.getDefaultInstance(), loaded);

        assertEquals(0, loaded.wrecks.size());
        assertEquals(1, loaded.nextWreckId);
    }
}
