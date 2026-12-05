package spaceinc.save;

import spaceinc.directive.Directive;
import spaceinc.proto.DirectiveState;
import spaceinc.proto.SaveGame;

/** Turns the ending chosen at the relay, and when, to and from a save. */
public final class DirectiveSaves {
    private DirectiveSaves() {}

    public static DirectiveState toProto(Directive.Saved directive) {
        return DirectiveState.newBuilder().setEnding(directive.ending()).setChosenAt(directive.chosenAt()).build();
    }

    /** A save made before the Directive has no ending chosen. */
    public static Directive.Saved fromProto(SaveGame save) {
        if (!save.hasDirective()) return Directive.Saved.NONE;
        DirectiveState d = save.getDirective();
        return new Directive.Saved(d.getEnding(), d.getChosenAt());
    }
}
