package spaceinc.audio;

import spaceinc.testsupport.PersistenceIsolatedClasses;
import spaceinc.testsupport.TestSandbox;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.IntSupplier;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The music is only ever played here at no volume. Tests that need somewhere to play it
 * are skipped on a computer without sound.
 */
@Timeout(60)
class MusicPlayerTest {
    /** Resources for copies of the game, inside the sandbox. */
    private static final Path OTHER_FILES = Path.of("music-test-files");
    /** Frames in each made-up track, of about a fortieth of a second each. */
    private static final int FRAMES = 6;
    private static final int STEREO = 0x00;
    private static final int MONO = 0xC0;

    @BeforeEach
    @AfterEach
    void removeOtherFiles() {
        TestSandbox.delete(OTHER_FILES);
    }

    /** Counts the pieces of sound written, always asking for silence. */
    private static final class Silence implements IntSupplier {
        private final CountDownLatch heard;

        Silence(int pieces) {
            heard = new CountDownLatch(pieces);
        }

        @Override
        public int getAsInt() {
            heard.countDown();
            return 0;
        }

        boolean await() throws InterruptedException {
            return heard.await(20, TimeUnit.SECONDS);
        }

        long outstanding() {
            return heard.getCount();
        }
    }

    private static void needSound() {
        AudioFormat format = new AudioFormat(44100f, 16, 2, true, false);
        try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
            line.open(format);
        } catch (Exception e) {
            Assumptions.abort("No audio output: " + e.getMessage());
        }
    }

    private static Thread threadOf(Object player) throws ReflectiveOperationException {
        Field field = player.getClass().getDeclaredField("thread");
        field.setAccessible(true);
        return (Thread) field.get(player);
    }

    @ParameterizedTest
    @CsvSource({"0, 0", "10, 0.01", "50, 0.25", "100, 1"})
    void loudnessFollowsTheSquareOfTheSetting(int percent, float gain) {
        assertEquals(gain, MusicPlayer.gain(percent), 1e-6f);
    }

    @Test
    void samplesAreScaledAndWrittenLowByteFirst() throws ReflectiveOperationException {
        Method scaled = MusicPlayer.class.getDeclaredMethod("scaledPcm", short[].class, int.class, float.class);
        scaled.setAccessible(true);
        short[] samples = {1000, -1000, Short.MIN_VALUE, 12345};

        byte[] pcm = (byte[]) scaled.invoke(null, samples, 3, 0.5f);

        // 500, -500 and -16384; the fourth sample is past the end of the sound.
        assertArrayEquals(new byte[] {(byte) 0xF4, 0x01, 0x0C, (byte) 0xFE, 0x00, (byte) 0xC0}, pcm);
    }

    @Test
    void withoutTracksNoThreadIsStarted() throws ReflectiveOperationException {
        Silence volume = new Silence(1);
        MusicPlayer player = new MusicPlayer(List.of(), volume);

        player.start();

        assertEquals(Thread.State.NEW, threadOf(player).getState());
        player.close();
        assertEquals(1, volume.outstanding());
    }

    @Test
    void theMusicThreadNeverKeepsTheGameOpen() throws ReflectiveOperationException {
        try (MusicPlayer player = new MusicPlayer(List.of(), () -> 0)) {
            assertTrue(threadOf(player).isDaemon());
        }
    }

    @Test
    void whenNoTrackCanBePlayedItGivesUp() throws Exception {
        Silence volume = new Silence(1);
        // One that is not there and one that is not music.
        MusicPlayer player = new MusicPlayer(List.of("/audio/missing.mp3", "/legal/AI-CONTENT.txt"), volume);

        player.start();
        threadOf(player).join(20_000);

        assertFalse(threadOf(player).isAlive());
        assertEquals(1, volume.outstanding());
        player.close();
    }

    @Test
    void closingStopsTheMusicPartWayThroughATrack() throws Exception {
        needSound();
        Silence volume = new Silence(3);
        MusicPlayer player = new MusicPlayer(Soundtrack.tracks(), volume);
        player.start();
        assertTrue(volume.await(), "no sound was written");

        player.close();

        assertFalse(threadOf(player).isAlive());
    }

    @Test
    void closingWhileInterruptedKeepsTheInterrupt() throws Exception {
        MusicPlayer player = new MusicPlayer(List.of("/audio/missing.mp3"), () -> 0);
        player.start();
        Thread.currentThread().interrupt();

        player.close();

        assertTrue(Thread.interrupted());
        threadOf(player).join(20_000);
        assertFalse(threadOf(player).isAlive());
    }

    /** A made-up MP3 of silence: each frame is a header followed by nothing but zeros. */
    private static byte[] silentTrack(int channels) {
        int length = 417;
        byte[] track = new byte[length * FRAMES];
        for (int start = 0; start < track.length; start += length) {
            track[start] = (byte) 0xFF;
            track[start + 1] = (byte) 0xFB;
            track[start + 2] = (byte) 0x90;
            track[start + 3] = (byte) channels;
        }
        return track;
    }

    /** A frame that claims to hold far more sound than it has room for. */
    private static byte[] damagedTrack() {
        byte[] track = silentTrack(STEREO);
        for (int i = 4; i < 417; i++) track[i] = (byte) 0xFF;
        return track;
    }

    /** Plays made-up tracks until this many pieces of sound have been written, then closes. */
    private static boolean plays(int pieces, List<String> tracks) throws Exception {
        needSound();
        Silence volume = new Silence(pieces);
        try (PersistenceIsolatedClasses game = new PersistenceIsolatedClasses(OTHER_FILES);
             AutoCloseable player = (AutoCloseable) game.create(MusicPlayer.class,
                 List.of(List.class, IntSupplier.class), tracks, volume)) {
            Method start = player.getClass().getDeclaredMethod("start");
            start.setAccessible(true);
            start.invoke(player);
            return volume.await();
        }
    }

    private static void writeTrack(String name, byte[] content) throws IOException {
        Files.createDirectories(OTHER_FILES);
        Files.write(OTHER_FILES.resolve(name), content);
    }

    @Test
    void theTracksAreRepeatedOverAndOver() throws Exception {
        writeTrack("stereo.mp3", silentTrack(STEREO));
        writeTrack("mono.mp3", silentTrack(MONO));

        assertTrue(plays(FRAMES * 6, List.of("/stereo.mp3", "/mono.mp3")));
    }

    @Test
    void aTrackThatCannotBePlayedIsSkipped() throws Exception {
        writeTrack("damaged.mp3", damagedTrack());
        writeTrack("good.mp3", silentTrack(STEREO));

        assertTrue(plays(FRAMES * 3, List.of("/missing.mp3", "/damaged.mp3", "/good.mp3")));
    }
}
