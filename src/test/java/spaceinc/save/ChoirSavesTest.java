package spaceinc.save;

import spaceinc.choir.Choir;
import spaceinc.proto.SaveGame;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Herds that fled and leviathans that dived, through a save and back. */
class ChoirSavesTest {
    @Test
    void theChoirComesBackAsItWas() {
        Choir.Saved saved = new Choir.Saved(Map.of("RIGEL", 7200.5), Map.of("BETELGEUSE", 14400.0));

        SaveGame save = SaveGame.newBuilder().setChoir(ChoirSaves.toProto(saved)).build();

        assertEquals(saved, ChoirSaves.fromProto(save));
    }

    @Test
    void anOlderSaveHasNoHerdFledAndNoLeviathanDown() {
        assertEquals(Choir.Saved.NONE, ChoirSaves.fromProto(SaveGame.getDefaultInstance()));
    }
}
