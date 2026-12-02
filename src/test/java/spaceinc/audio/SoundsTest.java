package spaceinc.audio;

import spaceinc.config.EconomyYaml;
import spaceinc.config.ItemCatalog;
import spaceinc.config.SoundConfigLoader;
import spaceinc.config.SoundRules;
import spaceinc.render.fx.CombatFx;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SoundsTest {
    private static final SoundRules RULES = new SoundRules(10.0, 100.0, Map.of(
        SoundCue.LASER, new SoundRules.Sound("laser.wav", 0.5),
        SoundCue.EXPLOSION, new SoundRules.Sound("explosion.wav", 1.0)));
    private static final String SOUNDS = """
        sounds:
          nearKm: 15
          farKm: 260
          cues:
            LASER: { file: laser.wav, volume: 0.6 }
        """;
    private static final Vector3f SHIP = new Vector3f();

    private static SoundRules read(String text) {
        return SoundConfigLoader.read(EconomyYaml.section(text).block("sounds"));
    }

    private static CombatFx.Cue cue(SoundCue sound, float km) {
        return new CombatFx.Cue(sound, new Vector3f(km, 0f, 0f));
    }

    @ParameterizedTest
    @CsvSource({ "0, 1.0", "10, 1.0", "20, 0.2222222", "55, 0.0165289", "100, 0.0", "500, 0.0" })
    void soundsFadeWithDistance(double km, double level) {
        assertEquals(level, RULES.attenuation(km), 1e-6);
    }

    @Test
    void aSoundIsHeardAtItsVolumeLessItsDistance() {
        List<CombatSounds.Heard> heard = CombatSounds.heard(List.of(cue(SoundCue.LASER, 0f), cue(SoundCue.EXPLOSION, 20f)), SHIP, RULES);

        assertEquals(List.of(new CombatSounds.Heard(SoundCue.LASER, 0.5f),
            new CombatSounds.Heard(SoundCue.EXPLOSION, (float) RULES.attenuation(20.0))), heard);
    }

    @Test
    void farSoundsAndSoundsWithoutAFileAreNotHeard() {
        List<CombatFx.Cue> cues = List.of(cue(SoundCue.LASER, 99f), cue(SoundCue.ALARM, 0f));

        assertEquals(List.of(), CombatSounds.heard(cues, SHIP, RULES));
    }

    @Test
    void onlyAFewOfOneKindStartInAFrame() {
        List<CombatFx.Cue> cues = new ArrayList<>(Collections.nCopies(10, cue(SoundCue.LASER, 0f)));
        cues.add(cue(SoundCue.EXPLOSION, 0f));

        List<CombatSounds.Heard> heard = CombatSounds.heard(cues, SHIP, RULES);

        assertEquals(CombatSounds.MOST_OF_A_KIND + 1, heard.size());
    }

    @Test
    void theFxRecordsSoundsUntilTheyAreTaken() {
        CombatFx fx = new CombatFx(new java.util.Random(1));
        fx.cue(SoundCue.ALARM, SHIP);

        assertEquals(List.of(new CombatFx.Cue(SoundCue.ALARM, SHIP)), fx.takeCues());
        assertEquals(List.of(), fx.takeCues());
    }

    @Test
    void weaponsSoundLikeTheirKind() {
        assertEquals(SoundCue.MISSILE, SoundCue.ofWeapon(ItemCatalog.get().weapons.get("MOD_MISSILE_POD")));
        assertEquals(SoundCue.RAILGUN, SoundCue.ofWeapon(ItemCatalog.get().weapons.get("MOD_RAILGUN")));
    }

    @Test
    void readsTheSoundsBlock() {
        SoundRules rules = read(SOUNDS);

        assertEquals(List.of(15.0, 260.0, Map.of(SoundCue.LASER, new SoundRules.Sound("laser.wav", 0.6))),
            List.of(rules.nearKm(), rules.farKm(), rules.cues()));
    }

    @ParameterizedTest
    @CsvSource({
        "'farKm: 260', 'farKm: 10'",
        "'LASER:', 'LASERS:'",
        "'laser.wav', 'laser.mp3'",
        "'laser.wav', 'nowhere.wav'",
        "'volume: 0.6', 'volume: 1.5'",
    })
    void mistakesAreRejected(String good, String bad) {
        assertThrows(IllegalStateException.class, () -> read(SOUNDS.replace(good, bad)));
    }

    @Test
    void everyPlaceholderSoundLoads() {
        SoundRules rules = SoundRules.get();
        SoundBank bank = SoundBank.load(rules);

        assertEquals(SoundCue.values().length, rules.cues().size());
        for (SoundCue cue : SoundCue.values()) assertNotNull(bank.get(cue), cue.name());
    }

    @Test
    void stereoIsMixedDownToMono() {
        assertArrayEquals(new short[] {150, -50}, SoundBank.mono(new short[] {100, 200, -100, 0}, 2));
    }

    @Test
    void soundsAreResampledToTheMixingRate() {
        short[] samples = new short[11025];

        assertEquals(22050, SoundBank.resample(samples, 11025f).length);
        assertEquals(11025, SoundBank.resample(samples, SoundBank.RATE).length);
    }

    @Test
    void theMixerAddsVoicesAndDropsThoseThatEnd() {
        SoundMixer mixer = new SoundMixer(new SoundBank(Map.of(SoundCue.LASER, new short[] {1000, 1000})), () -> 100);
        assertTrue(mixer.play(SoundCue.LASER, 1.0f));
        assertTrue(mixer.play(SoundCue.LASER, 0.5f));
        assertFalse(mixer.play(SoundCue.EXPLOSION, 1.0f));

        byte[] pcm = mixer.mix(4, 0.5f);

        assertEquals(750, (short) ((pcm[0] & 0xff) | (pcm[1] << 8)));
        assertEquals(0, (short) ((pcm[4] & 0xff) | (pcm[5] << 8)));
        assertEquals(0, mixer.playing());
    }

    @Test
    void theMixerPlaysOnlySoManyAtOnce() {
        SoundMixer mixer = new SoundMixer(new SoundBank(Map.of(SoundCue.LASER, new short[] {1})), () -> 100);
        for (int i = 0; i < SoundMixer.MAX_VOICES; i++) mixer.play(SoundCue.LASER, 1.0f);

        assertFalse(mixer.play(SoundCue.LASER, 1.0f));
    }
}
