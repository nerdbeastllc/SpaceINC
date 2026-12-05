package spaceinc.save;

import spaceinc.choir.Choir;
import spaceinc.proto.ChoirState;
import spaceinc.proto.SaveGame;

import java.util.Map;

/** Turns the herds that fled and the leviathans that dived, and until when, to and from a save. */
public final class ChoirSaves {
    private ChoirSaves() {}

    public static ChoirState toProto(Choir.Saved choir) {
        return ChoirState.newBuilder().putAllFledUntil(choir.fledUntil()).putAllDivedUntil(choir.divedUntil()).build();
    }

    /** A save made before the Choir has no herd fled and no leviathan down. */
    public static Choir.Saved fromProto(SaveGame save) {
        if (!save.hasChoir()) return Choir.Saved.NONE;
        ChoirState c = save.getChoir();
        return new Choir.Saved(Map.copyOf(c.getFledUntilMap()), Map.copyOf(c.getDivedUntilMap()));
    }
}
