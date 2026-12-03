package spaceinc.story;

/** Where comms lines are heard. The game runs silent without one, as it does in tests. */
public interface VoiceOut {
    /** Starts saying a recorded line, given as a class path resource, cutting off any line still playing. */
    void say(String resource);

    /** True while a line is being said. */
    boolean speaking();

    VoiceOut SILENT = new VoiceOut() {
        @Override public void say(String resource) { }
        @Override public boolean speaking() { return false; }
    };
}
