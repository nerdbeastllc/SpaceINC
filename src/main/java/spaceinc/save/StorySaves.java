package spaceinc.save;

import spaceinc.proto.CommsEntryState;
import spaceinc.proto.StoryState;
import spaceinc.story.CommsMessage;
import spaceinc.story.Story;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** Turns the story, comms and reputation, to and from a save. */
public final class StorySaves {
    private StorySaves() {}

    public static StoryState toProto(Story.Saved story) {
        StoryState.Builder proto = StoryState.newBuilder()
            .addAllSaid(new TreeSet<>(story.said()))
            .putAllStanding(new TreeMap<>(story.standing()))
            .addAllMet(new TreeSet<>(story.met()))
            .addAllVisited(new TreeSet<>(story.visited()));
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
        return new Story.Saved(log, Set.copyOf(proto.getSaidList()), proto.getStandingMap(),
            Set.copyOf(proto.getMetList()), Set.copyOf(proto.getVisitedList()));
    }
}
