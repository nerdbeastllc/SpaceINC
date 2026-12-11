package spaceinc.config;

import spaceinc.audio.SoundCue;

import java.util.Map;

/**
 * The "sounds" block of config/items.yaml: the file and loudness of each combat sound, and
 * how sounds fade with their distance from the player's ship.
 *
 * @param nearKm within this distance a sound plays at its full volume
 * @param farKm  beyond this distance it is not heard
 */
public record SoundRules(double nearKm, double farKm, Map<SoundCue, Sound> cues) {
    /** Where sound files are kept, on the class path. */
    public static final String FOLDER = "/audio/sfx/";

    /** @param file a .wav file in {@link #FOLDER} @param volume from 0 to 1 */
    public record Sound(String file, double volume) {}

    /** For a config without a "sounds" block: silence. */
    static final SoundRules DEFAULT = new SoundRules(15.0, 260.0, Map.of());

    public static SoundRules get() {
        return ItemCatalog.get().sounds;
    }

    /**
     * How loud a sound this far from the ship is, from 0 to 1: full within the near distance,
     * then falling off with the distance, and faded out to nothing at the far one. Falling off
     * with the square of the distance silenced every fight beyond about 100 km.
     */
    public double attenuation(double distanceKm) {
        if (distanceKm <= nearKm) return 1.0;
        if (distanceKm >= farKm) return 0.0;
        double falloff = nearKm / distanceKm;
        double fadeOut = (farKm - distanceKm) / (farKm - nearKm);
        return falloff * fadeOut;
    }
}
