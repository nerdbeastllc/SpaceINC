package spaceinc.save;

import spaceinc.proto.InductionState;
import spaceinc.story.Induction;
import spaceinc.story.Story;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** LEDGER's tours, and the fabrication yards found, in a save. */
class StorySavesInductionTest {
    @Test
    void everyTourAndTheYardsFoundRoundTrip() {
        Map<String, Induction.Saved> tours = Map.of(
            "induction", new Induction.Saved(Induction.Status.DONE, 38, true),
            "combat_training", new Induction.Saved(Induction.Status.RUNNING, 7, false));
        Story.Places places = new Story.Places(Set.of("SOL"), Set.of("SOL_FACTORY"));
        Story.Saved story = new Story.Saved(List.of(), Set.of(), Map.of(), Set.of(), places, tours);

        Story.Saved loaded = StorySaves.fromProto(StorySaves.toProto(story));

        assertEquals(tours, loaded.tours());
        assertEquals(places, loaded.places());
    }

    @Test
    void theInductionKeepsTheFieldOlderSavesUse() {
        Induction.Saved induction = new Induction.Saved(Induction.Status.HOMEWORK, 38, true);
        Story.Saved story = new Story.Saved(List.of(), Set.of(), Map.of(), Set.of(), Story.Places.NONE,
            Map.of(StorySaves.INDUCTION, induction));

        assertEquals(induction, StorySaves.induction(StorySaves.toProto(story).getInduction()));
    }

    @Test
    void anOldSaveHasNoTour() {
        assertEquals(Induction.Saved.NONE, StorySaves.induction(InductionState.getDefaultInstance()));
    }

    @Test
    void aStatusThisGameDoesNotKnowIsNoTour() {
        InductionState later = InductionState.newBuilder().setStatus("PAUSED").setStep(3).build();

        assertEquals(Induction.Saved.NONE, StorySaves.induction(later));
    }
}
