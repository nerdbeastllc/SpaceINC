package spaceinc.audio;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrackShuffleTest {
    private static final List<String> TRACKS = List.of("/a.mp3", "/b.mp3", "/c.mp3", "/d.mp3");

    @Test
    void eachPassPlaysEveryTrackOnce() {
        TrackShuffle order = new TrackShuffle(TRACKS, new Random(1));

        for (int pass = 0; pass < 20; pass++) {
            List<String> played = new ArrayList<>();
            for (int i = 0; i < TRACKS.size(); i++) played.add(order.next());
            assertEquals(new HashSet<>(TRACKS), new HashSet<>(played), "pass " + pass);
        }
    }

    @Test
    void noTrackPlaysTwiceInARow() {
        TrackShuffle order = new TrackShuffle(TRACKS, new Random(2));
        String previous = order.next();

        for (int i = 0; i < 400; i++) {
            String next = order.next();
            assertNotEquals(previous, next);
            previous = next;
        }
    }

    @Test
    void theOrderChangesFromOneGameToTheNext() {
        var firsts = new HashSet<String>();
        // Seeds far apart, as a new game's are: java.util.Random starts much alike from small ones.
        for (long seed = 1; seed <= 40; seed++) {
            firsts.add(new TrackShuffle(TRACKS, new Random(seed * 0x9E3779B97F4A7C15L)).next());
        }

        assertTrue(firsts.size() > 1, "always starts with " + firsts);
    }

    @Test
    void aSingleTrackJustRepeats() {
        TrackShuffle order = new TrackShuffle(List.of("/only.mp3"), new Random(3));

        assertEquals("/only.mp3", order.next());
        assertEquals("/only.mp3", order.next());
    }
}
