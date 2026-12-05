package spaceinc.save;

import spaceinc.directive.Directive;
import spaceinc.proto.SaveGame;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The ending chosen at the relay, through a save and back. */
class DirectiveSavesTest {
    @Test
    void theEndingComesBackAsItWas() {
        Directive.Saved saved = new Directive.Saved("REWRITE", 86400.5);

        SaveGame save = SaveGame.newBuilder().setDirective(DirectiveSaves.toProto(saved)).build();

        assertEquals(saved, DirectiveSaves.fromProto(save));
    }

    @Test
    void anOlderSaveHasNoEnding() {
        assertEquals(Directive.Saved.NONE, DirectiveSaves.fromProto(SaveGame.getDefaultInstance()));
    }
}
