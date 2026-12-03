package spaceinc.audio;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * The order the soundtrack plays in: every track once in a random order, then every track
 * again in a new one, never the same track twice in a row.
 */
final class TrackShuffle {
    private final List<String> tracks;
    private final Random random;
    private final List<String> left = new ArrayList<>();
    private String last;

    TrackShuffle(List<String> tracks, Random random) {
        this.tracks = List.copyOf(tracks);
        this.random = random;
    }

    /** The track to play next. The list must not be empty. */
    String next() {
        if (left.isEmpty()) deal();
        last = left.remove(left.size() - 1);
        return last;
    }

    /** A fresh pass, whose first track is not the one just played. */
    private void deal() {
        left.addAll(tracks);
        Collections.shuffle(left, random);
        int first = left.size() - 1;
        if (first > 0 && left.get(first).equals(last)) Collections.swap(left, first, random.nextInt(first));
    }
}
