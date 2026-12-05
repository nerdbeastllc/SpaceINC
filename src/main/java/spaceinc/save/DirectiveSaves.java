package spaceinc.save;

import spaceinc.directive.Directive;
import spaceinc.directive.Eldest;
import spaceinc.proto.DirectiveState;
import spaceinc.proto.SaveGame;

import java.util.Map;

/** Turns the ending chosen at the relay, the Void works and the eldest, to and from a save. */
public final class DirectiveSaves {
    private DirectiveSaves() {}

    public static DirectiveState toProto(Directive.Saved directive) {
        Eldest.Saved eldest = directive.eldest();
        return DirectiveState.newBuilder().setEnding(directive.ending()).setChosenAt(directive.chosenAt())
            .putAllWorksCollected(directive.worksCollected()).setEldestListened(eldest.listened())
            .setEldestDecided(eldest.decided()).setWellsStir(eldest.stir()).build();
    }

    /** A save made before the Directive has no ending chosen. */
    public static Directive.Saved fromProto(SaveGame save) {
        if (!save.hasDirective()) return Directive.Saved.NONE;
        DirectiveState d = save.getDirective();
        Eldest.Saved eldest = new Eldest.Saved(d.getEldestListened(), d.getEldestDecided(), d.getWellsStir());
        return new Directive.Saved(d.getEnding(), d.getChosenAt(), Map.copyOf(d.getWorksCollectedMap()), eldest);
    }
}
