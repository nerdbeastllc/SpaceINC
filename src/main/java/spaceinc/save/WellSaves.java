package spaceinc.save;

import spaceinc.proto.GlassFieldState;
import spaceinc.proto.SaveGame;
import spaceinc.proto.WellsState;
import spaceinc.wells.GlassField;
import spaceinc.wells.Wells;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Turns the wells known, the glass fields and the choir harm tally to and from a save. */
public final class WellSaves {
    private WellSaves() {}

    public static WellsState toProto(Wells.Saved wells) {
        WellsState.Builder b = WellsState.newBuilder().addAllKnown(wells.known()).setChoirHarm(wells.choirHarm());
        wells.fields().forEach((system, field) ->
            b.putGlass(system, GlassFieldState.newBuilder().setUnits(field.units()).setGrown(field.grown()).build()));
        return b.build();
    }

    /** A save made before wells has none known, no harm, and full fields. */
    public static Wells.Saved fromProto(SaveGame save) {
        if (!save.hasWells()) return Wells.Saved.NONE;
        WellsState w = save.getWells();
        Map<String, GlassField.Saved> fields = new LinkedHashMap<>();
        w.getGlassMap().forEach((system, field) -> fields.put(system, new GlassField.Saved(field.getUnits(), field.getGrown())));
        return new Wells.Saved(List.copyOf(w.getKnownList()), w.getChoirHarm(), Map.copyOf(fields));
    }
}
