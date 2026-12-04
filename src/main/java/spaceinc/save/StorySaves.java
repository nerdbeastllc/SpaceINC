package spaceinc.save;

import spaceinc.proto.CommsEntryState;
import spaceinc.proto.InductionState;
import spaceinc.proto.StoryState;
import spaceinc.story.CommsMessage;
import spaceinc.story.Induction;
import spaceinc.story.Story;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** Turns the story, comms and reputation, to and from a save. */
public final class StorySaves {
    /** The tour kept in the save's own induction field, as older saves have it. */
    static final String INDUCTION = "induction";

    private StorySaves() {}

    public static StoryState toProto(Story.Saved story) {
        StoryState.Builder proto = StoryState.newBuilder()
            .addAllSaid(new TreeSet<>(story.said()))
            .putAllStanding(new TreeMap<>(story.standing()))
            .addAllMet(new TreeSet<>(story.met()))
            .addAllVisited(new TreeSet<>(story.visited()))
            .addAllFound(new TreeSet<>(story.found()));
        story.tours().forEach((id, tour) -> {
            if (INDUCTION.equals(id)) proto.setInduction(induction(tour));
            else proto.putTours(id, induction(tour));
        });
        for (CommsMessage m : story.log()) {
            proto.addCommsLog(CommsEntryState.newBuilder()
                .setSpeaker(m.speaker()).setText(m.text()).setResource(m.resource()).setAt(m.at()));
        }
        return proto.build();
    }

    public static Story.Saved fromProto(StoryState proto) {
        List<CommsMessage> log = new ArrayList<>();
        for (CommsEntryState e : proto.getCommsLogList()) {
            log.add(new CommsMessage(e.getSpeaker(), e.getText(), e.getResource(), e.getAt()));
        }
        Story.Places places = new Story.Places(Set.copyOf(proto.getVisitedList()), Set.copyOf(proto.getFoundList()));
        return new Story.Saved(log, Set.copyOf(proto.getSaidList()), proto.getStandingMap(),
            Set.copyOf(proto.getMetList()), places, tours(proto));
    }

    private static Map<String, Induction.Saved> tours(StoryState proto) {
        Map<String, Induction.Saved> tours = new LinkedHashMap<>();
        tours.put(INDUCTION, induction(proto.getInduction()));
        proto.getToursMap().forEach((id, tour) -> tours.put(id, induction(tour)));
        return tours;
    }

    private static InductionState induction(Induction.Saved tour) {
        return InductionState.newBuilder()
            .setStatus(tour.status().name()).setStep(tour.step()).setReserveUsed(tour.reserveUsed()).build();
    }

    /** The saved tour; an old save, or a status this game does not know, has none. */
    static Induction.Saved induction(InductionState proto) {
        Induction.Status status;
        try {
            status = Induction.Status.valueOf(proto.getStatus());
        } catch (IllegalArgumentException e) {
            return Induction.Saved.NONE;
        }
        return new Induction.Saved(status, proto.getStep(), proto.getReserveUsed());
    }
}
