package spaceinc.config;

import spaceinc.story.StoryEvent;

import java.util.List;
import java.util.Map;

/**
 * The "comms" block of config/story.yaml: who speaks, and what they say when something happens.
 *
 * @param cardSeconds   least time a comms card stays up
 * @param logSize       messages kept in the comms log
 * @param waiting       most messages waiting for the card; later ones are dropped
 * @param rumourMinutes the shortest and longest wait between rumours
 */
public record CommsRules(double cardSeconds, int logSize, int waiting, int bigSaleCredits, double[] rumourMinutes,
                         Map<String, Speaker> speakers, Map<StoryEvent, List<Pool>> events) {
    /** Where voice lines are kept, on the class path: one folder per speaker. */
    public static final String VOICE_FOLDER = "/audio/voice/";

    /**
     * @param faction whose standing the speaker's lines belong to, or null
     * @param intro   said first, or null
     * @param burst   true if each of the speaker's lines starts with a data burst, as FOREMAN's do
     */
    public record Speaker(String key, String name, String title, String faction, float[] color, Line intro, boolean burst) {
        public Speaker(String key, String name, String title, String faction, float[] color, Line intro) {
            this(key, name, title, faction, color, intro, false);
        }
    }

    /** A line as spoken: the speaker's key, its recording's file name without ".mp3", and its words. */
    public record Line(String speaker, String file, String text) {
        /** The recording, on the class path. */
        public String resource() {
            return VOICE_FOLDER + speaker.toLowerCase(java.util.Locale.ROOT) + "/" + file + ".mp3";
        }
    }

    /**
     * One speaker's lines for an event.
     *
     * @param subject  the subject it is limited to, or null for any
     * @param once     said once a game
     * @param cooldown seconds it is quiet after it speaks
     */
    public record Pool(String speaker, String subject, boolean once, double cooldown, List<Line> lines) {
        /** A name for the pool that lasts between versions: its first line's file. */
        public String id() {
            return lines.get(0).file();
        }

        public boolean fits(String eventSubject) {
            return subject == null || subject.equals(eventSubject);
        }
    }

    public List<Pool> pools(StoryEvent event) {
        return events.getOrDefault(event, List.of());
    }

    public static CommsRules get() {
        return StoryRules.get().comms();
    }
}
